package com.shopora.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ChatAssistantService {

    private final ProductService productService;

    private static final List<String> KNOWN_COLORS = List.of(
            "black", "white", "off-white", "ivory", "cream", "sand", "camel", "taupe",
            "blue", "sky blue", "navy", "indigo", "washed blue", "olive", "forest", "sage",
            "green", "red", "crimson", "maroon", "rose", "pink", "blush", "terracotta",
            "champagne", "cognac", "alabaster", "charcoal", "tortoise", "silver", "tan", "gold"
    );

    private static final Map<String, List<String>> PRODUCT_TYPE_MAP = new LinkedHashMap<>();
    static {
        PRODUCT_TYPE_MAP.put("T-Shirts", List.of("t-shirt", "t-shirts", "tshirt", "tshirts", "tee", "tees", "polo"));
        PRODUCT_TYPE_MAP.put("Shirts", List.of("shirt", "shirts", "overshirt", "poplin", "oxford"));
        PRODUCT_TYPE_MAP.put("Pants", List.of("pant", "pants", "trouser", "trousers", "chino", "chinos"));
        PRODUCT_TYPE_MAP.put("Jeans", List.of("jean", "jeans", "denim"));
        PRODUCT_TYPE_MAP.put("Dresses", List.of("dress", "dresses", "gown", "frock", "maxi", "midi", "slip", "birthday", "co-ord"));
        PRODUCT_TYPE_MAP.put("Sarees", List.of("saree", "sarees", "sari"));
        PRODUCT_TYPE_MAP.put("Kurtis", List.of("kurti", "kurtis", "kurta"));
        PRODUCT_TYPE_MAP.put("Footwear", List.of("footwear", "shoe", "shoes", "sneaker", "sneakers", "heel", "heels", "boot", "boots", "loafer", "loafers", "slide", "slides", "sandal", "sandals", "runner"));
        PRODUCT_TYPE_MAP.put("Watches", List.of("watch", "watches", "chronometer"));
        PRODUCT_TYPE_MAP.put("Bags", List.of("bag", "bags", "tote", "handbag", "sling"));
        PRODUCT_TYPE_MAP.put("Jackets", List.of("jacket", "jackets", "blazer", "trench"));
    }

    private static final Map<String, List<String>> STYLE_PATTERNS = new LinkedHashMap<>();
    static {
        STYLE_PATTERNS.put("Casual", List.of("casual", "everyday", "daily", "weekend", "relaxed"));
        STYLE_PATTERNS.put("Formal", List.of("formal", "office", "tailored", "work", "business", "blazer"));
        STYLE_PATTERNS.put("Traditional", List.of("traditional", "ethnic", "festive", "kurti", "saree"));
        STYLE_PATTERNS.put("Party Wear", List.of("party", "birthday", "evening", "occasion", "celebration", "heels", "slip"));
        STYLE_PATTERNS.put("Sportswear", List.of("sport", "sports", "sportswear", "running", "runner", "gym", "workout", "slides"));
    }

    public ChatAssistantService(ProductService productService) {
        this.productService = productService;
    }

    public List<Map<String, Object>> searchProducts(
            String query,
            String category,
            String productType,
            String style,
            String color,
            String size,
            Integer minBudget,
            Integer maxBudget
    ) {
        Map<String, Object> prefs = new HashMap<>();
        if (category != null) prefs.put("category", category);
        if (productType != null) prefs.put("productType", productType);
        if (style != null) prefs.put("style", style);
        if (color != null) prefs.put("color", color);
        if (size != null) prefs.put("size", size);
        if (minBudget != null) prefs.put("minBudget", minBudget);
        if (maxBudget != null) prefs.put("maxBudget", maxBudget);

        return filterCatalog(productService.getAllProducts(), prefs, query);
    }

    public Map<String, Object> getRecommendations(Map<String, Object> prefs) {
        List<Map<String, Object>> catalog = productService.getAllProducts();
        List<Map<String, Object>> matches = filterCatalog(catalog, prefs, null);
        if (!matches.isEmpty()) {
            return Map.of(
                    "exactMatch", true,
                    "items", matches.stream().limit(6).toList(),
                    "count", matches.size(),
                    "preferences", prefs
            );
        }

        List<Map<String, Object>> fallbacks = getNearbyFallbacks(catalog, prefs);
        return Map.of(
                "exactMatch", false,
                "fallbackReason", prefs.containsKey("maxBudget") ? "nearby_budget" : "alternative_category",
                "items", fallbacks,
                "count", 0,
                "preferences", prefs
        );
    }

    public Map<String, Object> handleMessage(String message, Map<String, Object> incomingPrefs) {
        List<Map<String, Object>> catalog = productService.getAllProducts();
        Map<String, Object> mergedPrefs = extractPreferences(message, incomingPrefs);

        List<Map<String, Object>> matches = filterCatalog(catalog, mergedPrefs, null);
        if (matches.isEmpty() && message != null && !message.isBlank() && mergedPrefs.isEmpty()) {
            matches = filterCatalog(catalog, Map.of(), message);
        }

        boolean exactMatch = !matches.isEmpty();
        List<Map<String, Object>> recommended = exactMatch
                ? matches.stream().limit(5).toList()
                : getNearbyFallbacks(catalog, mergedPrefs);

        String reply = exactMatch
                ? "I found " + matches.size() + " matching piece" + (matches.size() == 1 ? "" : "s") + " in the SHOPORA collection:"
                : "No exact match was found for every filter, so here are our closest curated options:";

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("reply", reply);
        res.put("exactMatch", exactMatch);
        res.put("preferences", mergedPrefs);
        res.put("recommendations", recommended);
        return res;
    }

    private Map<String, Object> extractPreferences(String text, Map<String, Object> prev) {
        Map<String, Object> next = prev != null ? new HashMap<>(prev) : new HashMap<>();
        if (text == null || text.isBlank()) return next;
        String q = text.toLowerCase();

        if (q.matches(".*\\b(reset|start over|clear filters)\\b.*")) {
            return new HashMap<>();
        }
        if (q.matches(".*\\b(women'?s?|woman|girls?|ladies)\\b.*")) {
            next.put("category", "Women");
        } else if (q.matches(".*\\b(men'?s?|man|boys?)\\b.*")) {
            next.put("category", "Men");
        } else if (q.matches(".*\\b(kids?|child.*|junior)\\b.*")) {
            next.put("category", "Kids");
        } else if (q.matches(".*\\baccessor(y|ies)\\b.*")) {
            next.put("category", "Accessories");
        }

        for (Map.Entry<String, List<String>> entry : PRODUCT_TYPE_MAP.entrySet()) {
            if (entry.getValue().stream().anyMatch(pat -> Pattern.compile("\\b" + Pattern.quote(pat) + "\\b").matcher(q).find())) {
                next.put("productType", entry.getKey());
                break;
            }
        }

        for (Map.Entry<String, List<String>> entry : STYLE_PATTERNS.entrySet()) {
            if (entry.getValue().stream().anyMatch(pat -> Pattern.compile("\\b" + Pattern.quote(pat) + "\\b").matcher(q).find())) {
                next.put("style", entry.getKey());
                break;
            }
        }

        String cleanNums = q.replace(",", "");
        Matcher underMatcher = Pattern.compile("(?:under|below|less than|within|upto|up to|max|budget)\\s*(?:of|is)?\\s*(?:rs\\.?|inr|₹)?\\s*(\\d{2,6})").matcher(cleanNums);
        if (underMatcher.find()) {
            next.put("minBudget", 0);
            next.put("maxBudget", Integer.parseInt(underMatcher.group(1)));
        }
        Matcher bareNumMatcher = Pattern.compile("^(?:rs\\.?|inr|₹)?\\s*(\\d{2,6})$").matcher(cleanNums.trim());
        if (!underMatcher.find(0) && bareNumMatcher.find()) {
            next.put("minBudget", 0);
            next.put("maxBudget", Integer.parseInt(bareNumMatcher.group(1)));
        }

        for (String color : KNOWN_COLORS) {
            if (Pattern.compile("\\b" + Pattern.quote(color) + "\\b").matcher(q).find()) {
                next.put("color", color);
                break;
            }
        }

        if (q.matches(".*\\b(trending|best|popular|top rated)\\b.*")) {
            next.put("trending", true);
        }

        return next;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> filterCatalog(List<Map<String, Object>> catalog, Map<String, Object> prefs, String query) {
        String category = str(prefs.get("category"));
        String productType = str(prefs.get("productType"));
        String style = str(prefs.get("style"));
        String color = str(prefs.get("color"));
        String size = str(prefs.get("size"));
        Integer minBudget = intVal(prefs.get("minBudget"));
        Integer maxBudget = intVal(prefs.get("maxBudget"));
        boolean trending = Boolean.TRUE.equals(prefs.get("trending"));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> p : catalog) {
            String pCat = str(p.get("category")).toLowerCase();
            String pSub = str(p.get("subcategory")).toLowerCase();
            String pStyle = str(p.get("style")).toLowerCase();
            String pName = str(p.get("name")).toLowerCase();
            String pDesc = str(p.get("description")).toLowerCase();
            String pColor = str(p.get("color")).toLowerCase();
            int price = ((Number) p.getOrDefault("price", 0)).intValue();

            if (!productType.isEmpty() && !"Other".equalsIgnoreCase(productType)) {
                String target = productType.toLowerCase();
                if ("footwear".equals(target)) {
                    if (!"footwear".equals(pCat) && !"footwear".equals(pSub)) continue;
                } else if (!pSub.isEmpty()) {
                    if (!pSub.equals(target) && !("dresses".equals(target) && pName.contains("dress"))) continue;
                }
            }

            if (!category.isEmpty()) {
                String targetCat = category.toLowerCase();
                List<String> audience = p.get("audience") instanceof List<?> l
                        ? l.stream().map(x -> String.valueOf(x).toLowerCase()).toList()
                        : List.of();
                boolean match = pCat.equals(targetCat) || audience.contains(targetCat);
                if (!match) continue;
            }

            if (minBudget != null && price < minBudget) continue;
            if (maxBudget != null && maxBudget > 0 && price > maxBudget) continue;
            if (!style.isEmpty() && !pStyle.equals(style.toLowerCase()) && !pName.contains(style.toLowerCase())) continue;
            if (!color.isEmpty() && !pColor.contains(color.toLowerCase()) && !pName.contains(color.toLowerCase())) continue;

            if (!size.isEmpty()) {
                List<String> sizes = p.get("sizes") instanceof List<?> l
                        ? l.stream().map(x -> String.valueOf(x).toUpperCase()).toList()
                        : List.of();
                String targetSize = size.toUpperCase();
                if (!sizes.contains(targetSize) && !sizes.contains("ONE SIZE") && !sizes.contains("FREE SIZE")) continue;
            }

            if (query != null && !query.isBlank()) {
                String qLower = query.toLowerCase();
                String hay = (pName + " " + str(p.get("brand")) + " " + pCat + " " + pSub + " " + pStyle + " " + pColor + " " + pDesc).toLowerCase();
                if (!hay.contains(qLower)) continue;
            }

            result.add(p);
        }

        if (trending) {
            result.sort((a, b) -> Double.compare(
                    ((Number) b.getOrDefault("rating", 0)).doubleValue(),
                    ((Number) a.getOrDefault("rating", 0)).doubleValue()
            ));
        }

        return result;
    }

    private List<Map<String, Object>> getNearbyFallbacks(List<Map<String, Object>> catalog, Map<String, Object> prefs) {
        if (prefs.get("maxBudget") != null) {
            Map<String, Object> relaxed = new HashMap<>(prefs);
            int max = intVal(prefs.get("maxBudget"));
            relaxed.put("maxBudget", (int) Math.round(max * 1.6));
            relaxed.remove("style");
            relaxed.remove("color");
            List<Map<String, Object>> near = filterCatalog(catalog, relaxed, null);
            if (!near.isEmpty()) return near.stream().limit(4).toList();
        }
        return catalog.stream()
                .sorted((a, b) -> Double.compare(
                        ((Number) b.getOrDefault("rating", 0)).doubleValue(),
                        ((Number) a.getOrDefault("rating", 0)).doubleValue()
                ))
                .limit(4)
                .toList();
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private Integer intVal(Object o) {
        if (o instanceof Number n) return n.intValue();
        if (o != null) {
            try { return Integer.parseInt(String.valueOf(o)); }
            catch (NumberFormatException ignored) {}
        }
        return null;
    }
}
