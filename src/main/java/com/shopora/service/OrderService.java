package com.shopora.service;

import com.shopora.entity.Order;
import com.shopora.entity.OrderItem;
import com.shopora.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public List<Map<String, Object>> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> createOrder(Map<String, Object> body) {
        Order order = new Order();
        String id = body.get("id") != null
                ? String.valueOf(body.get("id"))
                : "SHP-" + String.valueOf(System.currentTimeMillis()).substring(7);
        order.setId(id);

        Map<String, Object> customer = body.get("customer") instanceof Map<?, ?> m
                ? (Map<String, Object>) m : Map.of();
        Map<String, Object> addr = body.get("deliveryAddress") instanceof Map<?, ?> m
                ? (Map<String, Object>) m : Map.of();

        order.setCustomerName(String.valueOf(customer.getOrDefault("name", addr.getOrDefault("fullName", "Valued Customer"))));
        order.setCustomerEmail(String.valueOf(customer.getOrDefault("email", body.getOrDefault("customer_email", "customer@shopora.com"))));
        order.setCustomerPhone(String.valueOf(customer.getOrDefault("phone", addr.getOrDefault("mobile", ""))));

        order.setDeliveryFullName(String.valueOf(addr.getOrDefault("fullName", order.getCustomerName())));
        order.setDeliveryMobile(String.valueOf(addr.getOrDefault("mobile", order.getCustomerPhone())));
        order.setDeliveryAddress(String.valueOf(addr.getOrDefault("address", "")));
        order.setDeliveryCity(String.valueOf(addr.getOrDefault("city", "")));
        order.setDeliveryState(String.valueOf(addr.getOrDefault("state", "")));
        order.setDeliveryPincode(String.valueOf(addr.getOrDefault("pincode", "")));

        order.setSubtotal(toInt(body.get("subtotal"), 0));
        order.setDeliveryCharge(toInt(body.getOrDefault("deliveryCharge", body.get("delivery_charge")), 0));
        order.setDiscount(toInt(body.get("discount"), 0));
        order.setTotal(toInt(body.get("total"), 0));

        String paymentMethod = String.valueOf(body.getOrDefault("paymentMethod", body.getOrDefault("payment_method", "Cash on Delivery")));
        order.setPaymentMethod(paymentMethod);
        order.setPaymentStatus(String.valueOf(body.getOrDefault("paymentStatus", paymentMethod.toLowerCase().contains("cash") ? "Pending COD" : "Paid")));
        order.setStatus(String.valueOf(body.getOrDefault("status", "Order Placed")));

        if (body.get("items") instanceof List<?> rawItems) {
            for (Object obj : rawItems) {
                if (obj instanceof Map<?, ?> itemMap) {
                    OrderItem item = new OrderItem();
                    item.setOrder(order);
                    item.setProductId(itemMap.get("id") != null ? String.valueOf(itemMap.get("id")) : null);
                    item.setProductName(String.valueOf(itemMap.get("name") != null ? itemMap.get("name") : "Item"));
                    item.setBrand(itemMap.get("brand") != null ? String.valueOf(itemMap.get("brand")) : "SHOPORA");
                    item.setPrice(toInt(itemMap.get("price"), 0));
                    item.setQuantity(toInt(itemMap.get("quantity"), 1));
                    item.setSize(itemMap.get("size") != null ? String.valueOf(itemMap.get("size")) : "M");
                    item.setColor(itemMap.get("color") != null ? String.valueOf(itemMap.get("color")) : "Standard");
                    item.setImage(itemMap.get("image") != null ? String.valueOf(itemMap.get("image")) : null);
                    order.getItems().add(item);
                }
            }
        }

        orderRepository.save(order);
        return toDto(order);
    }

    public Map<String, Object> updateOrderStatus(String orderId, Map<String, Object> body) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (body.get("status") != null) {
            order.setStatus(String.valueOf(body.get("status")));
        }
        if (body.get("paymentStatus") != null) {
            order.setPaymentStatus(String.valueOf(body.get("paymentStatus")));
        }
        orderRepository.save(order);
        return toDto(order);
    }

    private Map<String, Object> toDto(Order o) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", o.getId());
        map.put("customer", Map.of(
                "name", o.getCustomerName(),
                "email", o.getCustomerEmail() != null ? o.getCustomerEmail() : "",
                "phone", o.getCustomerPhone() != null ? o.getCustomerPhone() : ""
        ));
        map.put("deliveryAddress", Map.of(
                "fullName", o.getDeliveryFullName(),
                "mobile", o.getDeliveryMobile(),
                "address", o.getDeliveryAddress(),
                "city", o.getDeliveryCity(),
                "state", o.getDeliveryState(),
                "pincode", o.getDeliveryPincode()
        ));
        map.put("items", o.getItems().stream().map(i -> Map.of(
                "id", i.getProductId() != null ? i.getProductId() : "",
                "name", i.getProductName(),
                "brand", i.getBrand() != null ? i.getBrand() : "",
                "price", i.getPrice(),
                "quantity", i.getQuantity(),
                "size", i.getSize() != null ? i.getSize() : "M",
                "color", i.getColor() != null ? i.getColor() : "Standard",
                "image", i.getImage() != null ? i.getImage() : ""
        )).toList());
        map.put("subtotal", o.getSubtotal());
        map.put("deliveryCharge", o.getDeliveryCharge());
        map.put("discount", o.getDiscount());
        map.put("total", o.getTotal());
        map.put("paymentMethod", o.getPaymentMethod());
        map.put("paymentStatus", o.getPaymentStatus());
        map.put("status", o.getStatus());
        map.put("createdAt", o.getCreatedAt().toString());
        return map;
    }

    private int toInt(Object v, int fallback) {
        if (v instanceof Number n) return n.intValue();
        if (v != null) {
            try { return Integer.parseInt(String.valueOf(v)); }
            catch (NumberFormatException ignored) {}
        }
        return fallback;
    }
}
