package com.shopora.repository;

import com.shopora.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, String> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select o from Order o where o.id = :id")
    java.util.Optional<Order> lockById(@org.springframework.data.repository.query.Param("id") String id);

    interface PaymentOrder {
        String getId();
        String getCustomerEmail();
    }

    java.util.Optional<PaymentOrder> findByRazorpayOrderId(String razorpayOrderId);
    boolean existsByCustomerIdAndPaymentMethodAndPaymentStatus(String customerId, String paymentMethod, String paymentStatus);

    List<Order> findByCustomerIdOrderByCreatedAtDesc(String customerId);
    List<Order> findAllByOrderByCreatedAtDesc();
}
