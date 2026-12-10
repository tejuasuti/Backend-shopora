package com.shopora.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopora.entity.Product;
import com.shopora.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Map<String, Object>> getAllProducts() {
        return productRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    public Map<String, Object> createProduct(Map<String, Object> body) {
        Product p = new Product();
        validateProduct(body, true);
        String id = "prod-" + UUID.randomUUID();
        p.setId(id);
        p.setName(String.valueOf(body.getOrDefault("name", "Untitled Piece")));
        p.setBrand(String.valueOf(body.getOrDefault("brand", "SHOPORA EDIT")));
        p.setCategory(String.valueOf(body.getOrDefault("category", "Women")).strip());
        p.setSubcategory(body.get("subcategory") != null ? String.valueOf(body.get("subcategory")) : null);
        p.setStyle(body.get("style") != null ? String.valueOf(body.get("style")) : "Casual");
        int price = toInt(body.get("price"), 1999);
        int original = toInt(body.get("original"), Math.round(price * 1.5f));
        p.setPrice(price);
        p.setOriginalPrice(original);
        p.setRating(body.get("rating") instanceof Number n ? n.doubleValue() : 4.8);
        p.setReviews(toInt(body.get("reviews"), 1));
        p.setImage(String.valueOf(body.getOrDefault("image", "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=compress&cs=tinysrgb&w=900")));
        p.setColor(String.valueOf(body.getOrDefault("color", "Standard")));
        p.setStock(toInt(body.get("stock"), 20));
        p.setDescription(String.valueOf(body.getOrDefault("description", "Premium curated piece from the Shopora collection.")));
        p.setSizesJson(toJson(body.get("sizes") instanceof List<?> ? body.get("sizes") : List.of("S", "M", "L", "XL")));
        if (body.get("audience") instanceof List<?>) {
            p.setAudienceJson(toJson(body.get("audience")));
        }

        productRepository.save(p);
        return toDto(p);
    }

    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> updateProduct(String id, Map<String, Object> body) {
        validateProduct(body, false);
        Product p = productRepository.lockById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        if (body.containsKey("name")) p.setName(String.valueOf(body.get("name")));
        if (body.containsKey("brand")) p.setBrand(String.valueOf(body.get("brand")));
        if (body.containsKey("category")) p.setCategory(String.valueOf(body.get("category")).strip());
        if (body.containsKey("subcategory")) p.setSubcategory(String.valueOf(body.get("subcategory")));
        if (body.containsKey("style")) p.setStyle(String.valueOf(body.get("style")));
        if (body.containsKey("price")) p.setPrice(toInt(body.get("price"), p.getPrice()));
        if (body.containsKey("original")) p.setOriginalPrice(toInt(body.get("original"), p.getOriginalPrice()));
        if (body.containsKey("stock")) p.setStock(toInt(body.get("stock"), p.getStock()));
        if (body.containsKey("color")) p.setColor(String.valueOf(body.get("color")));
        if (body.containsKey("description")) p.setDescription(String.valueOf(body.get("description")));
        if (body.containsKey("image")) p.setImage(String.valueOf(body.get("image")));
        if (body.get("sizes") instanceof List<?>) p.setSizesJson(toJson(body.get("sizes")));

        productRepository.save(p);
        return toDto(p);
    }

    @org.springframework.transaction.annotation.Transactional
    public List<Map<String, Object>> renameCategory(String source, String target) {
        if (source == null || source.isBlank() || !validCategory(target)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid category name.");
        }
        if (productRepository.renameCategory(source.strip(), target.strip()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found.");
        }
        return getAllProducts();
    }

    private boolean validCategory(Object value) {
        return value instanceof String category && !category.isBlank() && category.strip().length() <= 80
                && category.strip().matches("[\\p{L}\\p{N}][\\p{L}\\p{N} '&-]*");
    }

    private void validateProduct(Map<String, Object> body, boolean creating) {
        if (creating || body.containsKey("name")) {
            if (!(body.get("name") instanceof String name) || name.isBlank() || name.length() > 160) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a product name.");
            }
        }
        if (body.containsKey("category") && !validCategory(body.get("category"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid category name.");
        }
        for (String field : List.of("price", "original", "stock")) {
            if ((creating && field.equals("price") || body.containsKey(field))
                    && (!(body.get(field) instanceof Integer value) || value < (field.equals("stock") ? 0 : 1)
                        || value > 10_000_000)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid product " + field + ".");
            }
        }
        if (body.containsKey("image") && (!(body.get("image") instanceof String image)
                || !image.matches("(?:https?://[^\\s]+|/uploads/[A-Za-z0-9._-]+)"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter an HTTP(S) image URL or upload an image.");
        }
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteProduct(String id) {
        Product product = productRepository.lockById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        productRepository.delete(product);
    }

    public Map<String, Object> toDto(Product p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.getId());
        map.put("name", p.getName());
        map.put("brand", p.getBrand());
        map.put("category", p.getCategory());
        map.put("subcategory", p.getSubcategory());
        map.put("style", p.getStyle());
        map.put("audience", parseList(p.getAudienceJson()));
        map.put("price", p.getPrice());
        map.put("original", p.getOriginalPrice());
        map.put("rating", p.getRating());
        map.put("reviews", p.getReviews());
        map.put("image", p.getImage());
        map.put("color", p.getColor());
        map.put("sizes", parseList(p.getSizesJson()));
        map.put("stock", p.getStock());
        map.put("description", p.getDescription());
        return map;
    }

    private List<String> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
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
