package com.shopora.controller;

import com.shopora.service.ChatAssistantService;
import com.shopora.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ChatAssistantService chatService;

    public ProductController(ProductService productService, ChatAssistantService chatService) {
        this.productService = productService;
        this.chatService = chatService;
    }

    @GetMapping
    public Map<String, Object> listProducts() {
        List<Map<String, Object>> items = productService.getAllProducts();
        return Map.of("items", items, "count", items.size());
    }

    @GetMapping("/search")
    public Map<String, Object> searchProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String subcategory,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) String style,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) Integer minPrice,
            @RequestParam(required = false) Integer maxPrice
    ) {
        List<Map<String, Object>> items = chatService.searchProducts(
                q, category, subcategory != null ? subcategory : productType,
                style, color, size, minPrice, maxPrice
        );
        return Map.of("items", items, "count", items.size());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createProduct(@RequestBody Map<String, Object> body) {
        Map<String, Object> item = productService.createProduct(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "item", item));
    }

    @PutMapping("/{id}")
    public Map<String, Object> updateProduct(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Map<String, Object> item = productService.updateProduct(id, body);
        return Map.of("success", true, "item", item);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return Map.of("success", true, "id", id);
    }
}
