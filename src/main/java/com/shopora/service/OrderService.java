package com.shopora.service;

import com.shopora.entity.Order;
import com.shopora.entity.OrderItem;
import com.shopora.entity.User;
import com.shopora.entity.Product;
import com.shopora.repository.UserRepository;
import com.shopora.repository.ProductRepository;
import org.springframework.transaction.annotation.Transactional;
import com.shopora.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    private final UserRepository users;
    private final ProductRepository products;
    private final ProductService productService;

    public OrderService(OrderRepository orderRepository, UserRepository users, ProductRepository products, ProductService productService) {
        this.orderRepository = orderRepository;
        this.users = users;
        this.products = products;
        this.productService = productService;
    }

    public List<Map<String, Object>> getCustomerOrders(String email) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customer(email).getId())
                .stream().map(this::toDto).toList();
    }

    private User customer(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
    }

    public List<Map<String, Object>> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public Map<String, Object> createOrder(Map<String, Object> body, String email) {
        User user = customer(email);
        Order order = new Order();
        order.setId("SHP-" + UUID.randomUUID());
        order.setCustomerId(user.getId());
        order.setCustomerName(user.getName());
        order.setCustomerEmail(user.getEmail());
        order.setCustomerPhone(user.getPhone());
        if (!(body.get("deliveryAddress") instanceof Map<?, ?> addr)) throw invalid("Enter a delivery address.");
        order.setDeliveryFullName(required(addr, "fullName", 120));
        order.setDeliveryMobile(required(addr, "mobile", 40));
        order.setDeliveryAddress(required(addr, "address", 500));
        order.setDeliveryCity(required(addr, "city", 100));
        order.setDeliveryState(required(addr, "state", 100));
        order.setDeliveryPincode(required(addr, "pincode", 20));
        if (!order.getDeliveryMobile().matches("[+0-9][0-9 ()-]{6,24}")
                || !order.getDeliveryPincode().matches("[0-9]{6}")) {
            throw invalid("Enter a valid delivery phone number and six-digit PIN code.");
        }

        if (!"Cash on Delivery".equals(body.get("paymentMethod"))) throw invalid("Select Cash on Delivery.");
        order.setPaymentMethod("Cash on Delivery");
        order.setPaymentStatus("Pending COD");

        if (!(body.get("items") instanceof List<?> items) || items.isEmpty() || items.size() > 100) {
            throw invalid("Enter between 1 and 100 cart lines.");
        }
        Map<String, Product> stock = new TreeMap<>();
        for (Object line : items) {
            if (!(line instanceof Map<?, ?> item)) throw invalid("Invalid cart item.");
            stock.put(required(item, "id", 64), null);
        }
        stock.replaceAll((id, unused) -> products.lockById(id)
                .filter(product -> product.getPrice() > 0)
                .orElseThrow(() -> invalid("A cart product is no longer available.")));

        long subtotal = 0;
        for (Object line : items) {
            Map<?, ?> request = (Map<?, ?>) line;
            Product product = stock.get(required(request, "id", 64));
            if (!(request.get("quantity") instanceof Integer quantity) || quantity < 1 || quantity > 99) {
                throw invalid("Enter a quantity from 1 to 99.");
            }
            if (product.getStock() < quantity) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock for " + product.getName());
            }
            product.setStock(product.getStock() - quantity);
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setBrand(product.getBrand());
            item.setPrice(product.getPrice());
            item.setQuantity(quantity);
            String size = required(request, "size", 40);
            var availableSizes = productService.toDto(product).get("sizes");
            if (availableSizes instanceof List<?> sizes && !sizes.isEmpty() && !sizes.contains(size)) {
                throw invalid("Select an available size for " + product.getName() + ".");
            }
            item.setSize(size);
            item.setColor(product.getColor());
            item.setImage(product.getImage());
            order.getItems().add(item);
            subtotal += (long) product.getPrice() * quantity;
        }
        if (subtotal < 0 || subtotal > Integer.MAX_VALUE - 99) throw invalid("Order total exceeds the limit.");
        order.setSubtotal((int) subtotal);
        order.setDeliveryCharge(subtotal >= 3000 ? 0 : 99);
        order.setDiscount(subtotal > 5000 ? 500 : 0);
        order.setTotal((int) subtotal + order.getDeliveryCharge() - order.getDiscount());
        orderRepository.save(order);
        return toDto(order);
    }

    private String required(Map<?, ?> body, String key, int max) {
        if (!(body.get(key) instanceof String value) || value.isBlank() || value.strip().length() > max) {
            throw invalid("Invalid " + key + ".");
        }
        return value.strip();
    }

    private ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    @Transactional
    public Map<String, Object> updateOrderStatus(String orderId, Map<String, Object> body) {
        Order order = orderRepository.lockById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (body.get("status") != null) {
            String status = String.valueOf(body.get("status"));
            if (!Set.of("Order Placed", "Packed", "Shipped", "Out for Delivery", "Delivered", "Cancelled", "Processing").contains(status)) {
                throw invalid("Invalid order status.");
            }
            if ("Cancelled".equals(order.getStatus()) && !"Cancelled".equals(status)) {
                throw invalid("A cancelled order cannot be reopened.");
            }
            if ("Cancelled".equals(status) && !"Cancelled".equals(order.getStatus()) && order.getCustomerId() != null) {
                if ("Paid".equals(order.getPaymentStatus()) || "Delivered".equals(order.getStatus())) {
                    throw invalid("A paid or delivered order cannot be cancelled here.");
                }
                var quantities = new TreeMap<String, Integer>();
                for (var item : order.getItems()) {
                    quantities.merge(item.getProductId(), item.getQuantity(), Integer::sum);
                }
                quantities.forEach((id, quantity) -> products.lockById(id)
                        .ifPresent(product -> product.setStock(Math.addExact(product.getStock(), quantity))));
            }
            order.setStatus(status);
        }
        if (Boolean.TRUE.equals(body.get("recordPayment"))) {
            if (!"Delivered".equals(order.getStatus()) || !"Cash on Delivery".equals(order.getPaymentMethod())) {
                throw invalid("Payment can be recorded for delivered Cash on Delivery orders.");
            }
            order.setPaymentStatus("Paid");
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

}
