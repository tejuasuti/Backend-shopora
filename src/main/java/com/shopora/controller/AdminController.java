package com.shopora.controller;

import com.shopora.dto.AuthDtos.ContactUpdate;
import com.shopora.dto.AuthDtos.UserSummary;
import com.shopora.service.AuthService;
import com.shopora.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.shopora.entity.User;
import com.shopora.repository.UserRepository;
import com.shopora.service.OrderService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UserRepository users;
    private final OrderService orders;

    private final AuthService auth;
    private final ProductService products;

    public AdminController(UserRepository users, OrderService orders, AuthService auth, ProductService products) {
        this.users = users;
        this.orders = orders;
        this.auth = auth;
        this.products = products;
    }

    @GetMapping("/orders")
    public Map<String, Object> orders() {
        var items = orders.getAllOrders();
        return Map.of("items", items, "count", items.size());
    }

    public record CategoryRename(String from, String to) {}

    @PatchMapping("/categories")
    public Map<String, Object> renameCategory(@RequestBody CategoryRename rename) {
        return Map.of("items", products.renameCategory(rename.from(), rename.to()));
    }

    @PatchMapping("/customers/{id}")
    public Map<String, Object> updateCustomer(@PathVariable String id, @Valid @RequestBody ContactUpdate request) {
        String email = users.findById(id).filter(user -> user.getRole() == User.Role.ROLE_CUSTOMER)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found.")).getEmail();
        return Map.of("user", auth.updateContact(email, request, true));
    }

    @GetMapping("/customers")
    public Map<String, Object> customers() {
        var items = users.findAllByRoleOrderByNameAsc(User.Role.ROLE_CUSTOMER).stream()
                .map(user -> new UserSummary(user.getId(), user.getName(), user.getEmail(),
                        user.getPhone(), user.getRole().name())).toList();
        return Map.of("items", items, "count", items.size());
    }
}
