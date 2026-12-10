package com.shopora.security;

import com.shopora.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    public static final String SESSION_COOKIE = "shopora_session";
    private final JwtService jwtService;
    private final UserRepository users;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        var cookies = request.getCookies();
        if (cookies != null) {
            for (var cookie : cookies) {
                if (!SESSION_COOKIE.equals(cookie.getName())) continue;
                Map<String, Object> claims = jwtService.validateAndExtractClaims(cookie.getValue());
                if (claims != null && claims.get("sub") instanceof String id
                        && claims.get("ver") instanceof Number version) {
                    users.findById(id).filter(user -> user.getSessionVersion() == version.longValue())
                            .ifPresent(user -> SecurityContextHolder.getContext().setAuthentication(
                                    new UsernamePasswordAuthenticationToken(user.getEmail(), null,
                                            List.of(new SimpleGrantedAuthority(user.getRole().name())))));
                }
                break;
            }
        }
        filterChain.doFilter(request, response);
    }
}
