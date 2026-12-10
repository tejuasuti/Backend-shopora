package com.shopora.repository;

import com.shopora.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmailIgnoreCase(String email);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> lockByEmail(@org.springframework.data.repository.query.Param("email") String email);

    java.util.List<User> findAllByRoleOrderByNameAsc(User.Role role);
    boolean existsByEmailIgnoreCase(String email);
}
