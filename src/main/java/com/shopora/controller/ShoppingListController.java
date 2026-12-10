package com.shopora.controller;

import com.shopora.service.ShoppingListService;
import com.shopora.service.ShoppingListService.Change;
import com.shopora.service.ShoppingListService.ShoppingList;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customer/shopping-list")
public class ShoppingListController {
    private final ShoppingListService shoppingLists;

    public ShoppingListController(ShoppingListService shoppingLists) {
        this.shoppingLists = shoppingLists;
    }

    @GetMapping
    public ShoppingList get(Authentication authentication) {
        return shoppingLists.read(authentication.getName());
    }

    @PatchMapping
    public ShoppingList update(Authentication authentication, @Valid @RequestBody Change change) {
        return shoppingLists.update(authentication.getName(), change);
    }
}
