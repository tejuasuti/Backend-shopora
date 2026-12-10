package com.shopora.repository;

import com.shopora.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, String> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Product p where p.id = :id")
    java.util.Optional<Product> lockById(@org.springframework.data.repository.query.Param("id") String id);

    List<Product> findAllByOrderByCreatedAtDesc();
    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("update Product p set p.category = :target where lower(p.category) = lower(:source)")
    int renameCategory(@org.springframework.data.repository.query.Param("source") String source,
                       @org.springframework.data.repository.query.Param("target") String target);

    List<Product> findByCategoryIgnoreCase(String category);
}
