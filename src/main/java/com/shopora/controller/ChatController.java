package com.shopora.controller;

import com.shopora.service.ChatAssistantService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatAssistantService chatService;

    public ChatController(ChatAssistantService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/message")
    @SuppressWarnings("unchecked")
    public Map<String, Object> message(@RequestBody Map<String, Object> body) {
        String msg = body.get("message") != null ? String.valueOf(body.get("message")) : "";
        Map<String, Object> prefs = body.get("preferences") instanceof Map<?, ?> m
                ? (Map<String, Object>) m
                : new HashMap<>();
        return chatService.handleMessage(msg, prefs);
    }

    @GetMapping("/recommendations")
    public Map<String, Object> recommendations(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) String style,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) Integer minBudget,
            @RequestParam(required = false) Integer maxBudget,
            @RequestParam(required = false, defaultValue = "false") boolean trending
    ) {
        Map<String, Object> prefs = new HashMap<>();
        if (category != null) prefs.put("category", category);
        if (productType != null) prefs.put("productType", productType);
        if (style != null) prefs.put("style", style);
        if (color != null) prefs.put("color", color);
        if (size != null) prefs.put("size", size);
        if (minBudget != null) prefs.put("minBudget", minBudget);
        if (maxBudget != null) prefs.put("maxBudget", maxBudget);
        if (trending) prefs.put("trending", true);
        return chatService.getRecommendations(prefs);
    }
}
