package com.shopora.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopora.entity.OrderItem;
import com.shopora.entity.Product;
import com.shopora.entity.User;
import com.shopora.repository.ProductRepository;
import com.shopora.repository.UserRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ShoppingListService {
    public enum Action { ADD, DECREASE, REMOVE, SAVE, UNSAVE }
    public record Change(@NotNull Action action, @NotBlank @Size(max = 80) String productId,
                         @Size(max = 40) String size, Integer quantity) {}
    public record CartLine(String productId, String size, int quantity) {}
    public record ShoppingList(List<Map<String, Object>> cart, List<Map<String, Object>> wishlist) {}

    private final UserRepository users;
    private final ProductRepository products;
    private final ProductService productService;
    private final ObjectMapper mapper;

    public ShoppingListService(UserRepository users, ProductRepository products,
                               ProductService productService, ObjectMapper mapper) {
        this.users = users;
        this.products = products;
        this.productService = productService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public ShoppingList read(String email) {
        User user = users.findByEmailIgnoreCase(email).orElseThrow(this::signedOut);
        return view(cart(user), wishlist(user));
    }

    @Transactional
    public ShoppingList update(String email, Change change) {
        User user = users.lockByEmail(email).orElseThrow(this::signedOut);
        List<CartLine> cart = cart(user);
        List<String> wishlist = wishlist(user);
        switch (change.action()) {
            case SAVE -> {
                requireProduct(change.productId());
                if (!wishlist.contains(change.productId())) {
                    if (wishlist.size() >= 100) throw badRequest("Your wishlist is full.");
                    wishlist.add(change.productId());
                }
                user.setWishlistJson(write(wishlist));
            }
            case UNSAVE -> {
                wishlist.remove(change.productId());
                user.setWishlistJson(write(wishlist));
            }
            case ADD, DECREASE, REMOVE -> {
                updateCart(cart, change);
                user.setCartJson(write(cart));
            }
        }
        return view(cart, wishlist);
    }

    void removePurchased(User user, List<OrderItem> purchased) {
        if (user.getCartJson() == null) return;
        List<CartLine> remaining = new ArrayList<>();
        for (CartLine line : cart(user)) {
            int bought = purchased.stream().filter(item -> line.productId().equals(item.getProductId())
                    && line.size().equals(item.getSize())).mapToInt(OrderItem::getQuantity).sum();
            if (line.quantity() > bought) {
                remaining.add(new CartLine(line.productId(), line.size(), line.quantity() - bought));
            }
        }
        user.setCartJson(write(remaining));
    }

    private void updateCart(List<CartLine> cart, Change change) {
        if (change.size() == null || change.size().isBlank()) throw badRequest("Select a size.");
        CartLine previous = cart.stream().filter(line -> line.productId().equals(change.productId())
                && line.size().equals(change.size())).findFirst().orElse(null);
        int current = previous == null ? 0 : previous.quantity();
        if (change.action() == Action.ADD) {
            Product product = requireProduct(change.productId());
            int added = change.quantity() == null ? 1 : change.quantity();
            Object available = productService.toDto(product).get("sizes");
            if (available instanceof List<?> sizes && !sizes.isEmpty() && !sizes.contains(change.size())) {
                throw badRequest("Select an available size.");
            }
            int previousQuantity = cart.stream().filter(line -> line.productId().equals(product.getId()))
                    .mapToInt(CartLine::quantity).sum();
            if (added < 1 || added > 99 || added + current > 99 || added + previousQuantity > product.getStock()) {
                throw badRequest("The selected quantity is unavailable.");
            }
            if (previous == null && cart.size() >= 100) throw badRequest("Your bag is full.");
            CartLine updated = new CartLine(change.productId(), change.size(), current + added);
            if (previous == null) cart.add(updated);
            else cart.set(cart.indexOf(previous), updated);
        } else if (previous != null && change.action() == Action.DECREASE && current > 1) {
            cart.set(cart.indexOf(previous), new CartLine(change.productId(), change.size(), current - 1));
        } else if (change.action() == Action.REMOVE) {
            cart.remove(previous);
        }
    }

    private ShoppingList view(List<CartLine> cart, List<String> wishlist) {
        var ids = new java.util.LinkedHashSet<>(wishlist);
        for (CartLine line : cart) ids.add(line.productId());
        var catalog = products.findAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<Map<String, Object>> bag = new ArrayList<>();
        for (CartLine line : cart) {
            Product product = catalog.get(line.productId());
            if (product == null) continue;
            Map<String, Object> item = new LinkedHashMap<>(productService.toDto(product));
            item.put("size", line.size());
            item.put("quantity", line.quantity());
            bag.add(item);
        }
        var saved = wishlist.stream().filter(catalog::containsKey)
                .map(id -> productService.toDto(catalog.get(id))).toList();
        return new ShoppingList(bag, saved);
    }

    private Product requireProduct(String id) {
        return products.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "This product is no longer available."));
    }

    private List<CartLine> cart(User user) { return read(user.getCartJson(), new TypeReference<>() {}); }
    private List<String> wishlist(User user) { return read(user.getWishlistJson(), new TypeReference<>() {}); }

    private <T> List<T> read(String json, TypeReference<List<T>> type) {
        if (json == null) return new ArrayList<>();
        try { return mapper.readValue(json, type); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Invalid stored shopping list", ex); }
    }

    private String write(Object list) {
        try { return mapper.writeValueAsString(list); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Unable to store shopping list", ex); }
    }

    private ResponseStatusException signedOut() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue.");
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
