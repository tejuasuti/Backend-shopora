package com.shopora.controller;

import com.shopora.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Map<String, Object> listOrders() {
        List<Map<String, Object>> items = orderService.getAllOrders();
        return Map.of("items", items, "count", items.size());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> body) {
        Map<String, Object> order = orderService.createOrder(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "order", order));
    }

    @PatchMapping("/{id}/status")
    public Map<String, Object> updateOrderStatus(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Map<String, Object> order = orderService.updateOrderStatus(id, body);
        return Map.of("success", true, "order", order);
    }
}
