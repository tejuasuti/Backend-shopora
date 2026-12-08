package com.shopora.config;

import com.shopora.entity.Order;
import com.shopora.entity.OrderItem;
import com.shopora.entity.Product;
import com.shopora.entity.User;
import com.shopora.repository.OrderRepository;
import com.shopora.repository.ProductRepository;
import com.shopora.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    public CommandLineRunner seedDatabase(
            UserRepository userRepo,
            ProductRepository productRepo,
            OrderRepository orderRepo,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (userRepo.count() == 0) {
                String defaultHash = passwordEncoder.encode("Shopora@123");

                User u1 = new User();
                u1.setId("user-1");
                u1.setName("Alex Morgan");
                u1.setEmail("alex.morgan@email.com");
                u1.setPhone("+91 98765 43210");
                u1.setPasswordHash(defaultHash);
                userRepo.save(u1);

                User u2 = new User();
                u2.setId("user-2");
                u2.setName("Demo Member");
                u2.setEmail("demo@shopora.com");
                u2.setPhone("+91 98765 11111");
                u2.setPasswordHash(defaultHash);
                userRepo.save(u2);
            }

            if (productRepo.count() == 0) {
                saveProd(productRepo, "linen-overshirt", "The Linen Overshirt", "AUREL", "Men", "Shirts", "Casual", null, 2499, 3999, 4.8, 42,
                        "https://images.unsplash.com/photo-1654463313125-20ac01f54613?crop=entropy&cs=srgb&fm=jpg&q=85&w=900",
                        "Sand", "[\"S\",\"M\",\"L\",\"XL\"]", 35,
                        "Crafted from breathable pure European linen with relaxed collar and horn-tone buttons.");
                saveProd(productRepo, "men-cotton-everyday-shirt", "Classic Cotton Poplin Shirt", "FORM", "Men", "Shirts", "Casual", null, 899, 1499, 4.6, 64,
                        "https://images.unsplash.com/photo-1602810318383-e386cc2a3ccf?auto=compress&cs=tinysrgb&w=900",
                        "White", "[\"S\",\"M\",\"L\",\"XL\"]", 48,
                        "Crisp breathable 100% cotton poplin shirt tailored for everyday comfort.");
                saveProd(productRepo, "men-formal-oxford-shirt", "Slim Formal Oxford Shirt", "AUREL", "Men", "Shirts", "Formal", null, 949, 1699, 4.7, 51,
                        "https://images.unsplash.com/photo-1620012253295-c15cc3e65df4?auto=compress&cs=tinysrgb&w=900",
                        "Sky Blue", "[\"S\",\"M\",\"L\",\"XL\",\"XXL\"]", 32,
                        "Wrinkle-resistant tailored Oxford formal shirt with structured spread collar.");
                saveProd(productRepo, "men-essential-tee", "Essential Crewneck T-Shirt", "FORM", "Men", "T-Shirts", "Casual", null, 449, 799, 4.5, 112,
                        "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=compress&cs=tinysrgb&w=900",
                        "White", "[\"S\",\"M\",\"L\",\"XL\",\"XXL\"]", 85,
                        "Soft combed organic cotton crewneck tee with reinforced rib collar.");
                saveProd(productRepo, "city-denim", "City Denim Set", "FORM", "Men", "Jackets", "Casual", null, 2199, 3299, 4.6, 29,
                        "https://images.unsplash.com/photo-1610686499951-6092ab581bdc?crop=entropy&cs=srgb&fm=jpg&q=85&w=900",
                        "Charcoal", "[\"S\",\"M\",\"L\",\"XL\",\"XXL\"]", 28,
                        "Heavyweight washed cotton denim jacket with twin chest pockets.");
                saveProd(productRepo, "weekend-shirt", "Weekend Shirt", "FORM", "Men", "Shirts", "Casual", null, 1799, 2799, 4.4, 18,
                        "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=compress&cs=tinysrgb&w=900",
                        "Terracotta", "[\"S\",\"M\",\"L\",\"XL\"]", 40,
                        "Textured casual cotton twill shirt with garment-dyed finish.");
                saveProd(productRepo, "tailored-blazer-men", "Italian Wool Blend Blazer", "AUREL", "Men", "Formal", "Formal", null, 5499, 8999, 4.9, 36,
                        "https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=compress&cs=tinysrgb&w=900",
                        "Navy", "[\"38\",\"40\",\"42\",\"44\"]", 15,
                        "Sharp deconstructed blazer crafted from wool blend with notched lapels.");
                saveProd(productRepo, "black-formal-pants-men", "Tailored Black Formal Pants", "STUDIO", "Men", "Pants", "Formal", null, 1699, 2599, 4.7, 45,
                        "https://images.unsplash.com/photo-1594938298603-c8148c4dae35?auto=compress&cs=tinysrgb&w=900",
                        "Black", "[\"30\",\"32\",\"34\",\"36\",\"38\"]", 30,
                        "Sleek straight-tapered black formal trousers in stretch suiting fabric.");
                saveProd(productRepo, "pleated-trouser-men", "Pleated Relaxed Trousers", "STUDIO", "Men", "Pants", "Formal", null, 2299, 3499, 4.7, 24,
                        "https://images.unsplash.com/photo-1479064555552-3ef4979f8908?auto=compress&cs=tinysrgb&w=900",
                        "Olive", "[\"30\",\"32\",\"34\",\"36\"]", 25,
                        "Contemporary double-pleated trousers with clean front taper.");
                saveProd(productRepo, "men-slim-jeans", "Selvedge Slim Fit Jeans", "FORM", "Men", "Jeans", "Casual", null, 1899, 2999, 4.6, 58,
                        "https://images.unsplash.com/photo-1542272604-787c3835535d?auto=compress&cs=tinysrgb&w=900",
                        "Indigo", "[\"30\",\"32\",\"34\",\"36\"]", 40,
                        "Mid-rise slim fit indigo denim crafted with subtle stretch.");
                saveProd(productRepo, "knit-polo-men", "Merino Knit Polo", "AUREL", "Men", "T-Shirts", "Casual", null, 1999, 2999, 4.5, 31,
                        "https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?auto=compress&cs=tinysrgb&w=900",
                        "Taupe", "[\"S\",\"M\",\"L\",\"XL\"]", 20,
                        "Ultra-fine gauge knit polo shirt with ribbed trims and open collar.");

                saveProd(productRepo, "olive-midi", "Olive Column Dress", "NOMA", "Women", "Dresses", "Party Wear", null, 3299, 4999, 4.7, 54,
                        "https://images.pexels.com/photos/9489282/pexels-photo-9489282.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1000&w=800",
                        "Olive", "[\"S\",\"M\",\"L\"]", 22,
                        "Sleek column silhouette with clean square neckline and subtle back slit.");
                saveProd(productRepo, "women-birthday-dress", "Blush Pleated Birthday Dress", "MUSE", "Women", "Dresses", "Party Wear", null, 1899, 2999, 4.8, 73,
                        "https://images.unsplash.com/photo-1566174053879-31528523f8ae?auto=compress&cs=tinysrgb&w=900",
                        "Blush Pink", "[\"XS\",\"S\",\"M\",\"L\"]", 26,
                        "Softly pleated midi party dress with cinched waist and flattering A-line movement.");
                saveProd(productRepo, "women-printed-kurti", "Block Print Cotton Kurti", "NOMA", "Women", "Kurtis", "Traditional", null, 899, 1499, 4.6, 94,
                        "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?auto=compress&cs=tinysrgb&w=900",
                        "Indigo", "[\"S\",\"M\",\"L\",\"XL\",\"XXL\"]", 50,
                        "Hand-inspired artisanal block-print straight kurti in breathable pure cotton.");
                saveProd(productRepo, "women-festive-saree", "Chanderi Silk Festive Saree", "NOMA", "Women", "Sarees", "Traditional", null, 3499, 5499, 4.9, 41,
                        "https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=compress&cs=tinysrgb&w=900",
                        "Crimson", "[\"Free Size\"]", 14,
                        "Luminous Chanderi silk-blend saree featuring woven zari border.");
                saveProd(productRepo, "women-ribbed-top", "Ribbed Everyday T-Shirt", "MUSE", "Women", "T-Shirts", "Casual", null, 499, 899, 4.5, 87,
                        "https://images.unsplash.com/photo-1503342217505-b0a15ec3261c?auto=compress&cs=tinysrgb&w=900",
                        "Ivory", "[\"XS\",\"S\",\"M\",\"L\"]", 60,
                        "Fitted ribbed cotton-modal everyday tee with gentle stretch.");
                saveProd(productRepo, "soft-knit", "Soft Knit Co-ord", "MUSE", "Women", "Dresses", "Casual", null, 2899, 4499, 4.9, 68,
                        "https://images.unsplash.com/photo-1581078369537-0834934ab127?crop=entropy&cs=srgb&fm=jpg&q=85&w=900",
                        "Ivory", "[\"S\",\"M\",\"L\",\"XL\"]", 30,
                        "Two-piece cozy knit pairing featuring a slouchy mock-neck jumper.");
                saveProd(productRepo, "green-edit", "The Green Edit Silk Maxi", "NOMA", "Women", "Dresses", "Party Wear", null, 3899, 5999, 4.8, 47,
                        "https://images.pexels.com/photos/29816398/pexels-photo-29816398.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1000&w=800",
                        "Forest", "[\"S\",\"M\",\"L\"]", 18,
                        "Flowing fluid maxi dress with gathered waist detail in rich jewel forest tone.");
                saveProd(productRepo, "floral-wrap-dress", "Botanical Floral Wrap Dress", "MUSE", "Women", "Dresses", "Casual", null, 2699, 4199, 4.7, 38,
                        "https://images.unsplash.com/photo-1572804013309-59a88b7e92f1?auto=compress&cs=tinysrgb&w=900",
                        "Rose", "[\"XS\",\"S\",\"M\",\"L\"]", 24,
                        "Romantic wrap dress in hand-drawn botanical print.");
                saveProd(productRepo, "satin-slip-dress", "Champagne Satin Slip Dress", "NOMA", "Women", "Dresses", "Party Wear", null, 3499, 5299, 4.8, 29,
                        "https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=compress&cs=tinysrgb&w=900",
                        "Champagne", "[\"S\",\"M\",\"L\"]", 16,
                        "Bias-cut satin slip dress with delicate spaghetti straps.");
                saveProd(productRepo, "linen-trench-women", "Oversized Linen Trench", "AUREL", "Women", "Dresses", "Formal", null, 4299, 6499, 4.9, 21,
                        "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=compress&cs=tinysrgb&w=900",
                        "Camel", "[\"S\",\"M\",\"L\"]", 12,
                        "Dramatic lightweight trench coat crafted from heavy unlined linen.");

                saveProd(productRepo, "forest-runner", "Forest Runner Sneakers", "FORM", "Footwear", "Footwear", "Sportswear", "[\"Men\",\"Women\"]", 2799, 3999, 4.7, 53,
                        "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=compress&cs=tinysrgb&w=900",
                        "Forest", "[\"6\",\"7\",\"8\",\"9\",\"10\",\"11\"]", 35,
                        "Engineered mesh running sneaker with sculpted shock-absorbent midsole.");
                saveProd(productRepo, "leather-loafers", "Classic Penny Loafers", "OBJECTS", "Footwear", "Footwear", "Formal", "[\"Men\"]", 3899, 5999, 4.8, 34,
                        "https://images.unsplash.com/photo-1614252235316-8c857d38b5f4?auto=compress&cs=tinysrgb&w=900",
                        "Cognac", "[\"7\",\"8\",\"9\",\"10\",\"11\"]", 20,
                        "Hand-stitched full grain Italian leather penny loafers.");
                saveProd(productRepo, "strappy-heels", "Minimalist Block Heels", "MUSE", "Footwear", "Footwear", "Party Wear", "[\"Women\"]", 3199, 4799, 4.6, 27,
                        "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?auto=compress&cs=tinysrgb&w=900",
                        "Alabaster", "[\"5\",\"6\",\"7\",\"8\",\"9\"]", 25,
                        "Square-toe women's sandals with cushioned architectural block heel.");
                saveProd(productRepo, "women-court-sneakers", "Women's Everyday Court Shoes", "MUSE", "Footwear", "Footwear", "Casual", "[\"Women\"]", 1799, 2699, 4.7, 65,
                        "https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=compress&cs=tinysrgb&w=900",
                        "White", "[\"5\",\"6\",\"7\",\"8\",\"9\"]", 38,
                        "Clean low-profile women's everyday court sneakers.");
                saveProd(productRepo, "chelsea-boots", "Heritage Chelsea Boots", "FORM", "Footwear", "Footwear", "Formal", "[\"Men\",\"Women\"]", 4499, 6999, 4.9, 41,
                        "https://images.unsplash.com/photo-1638247025967-b4e38f787b76?auto=compress&cs=tinysrgb&w=900",
                        "Black", "[\"7\",\"8\",\"9\",\"10\",\"11\"]", 18,
                        "Supple waxed leather Chelsea boots with lugged commuter outsole.");
                saveProd(productRepo, "canvas-low-top", "Vintage Canvas Low-Top", "OBJECTS", "Footwear", "Footwear", "Casual", "[\"Men\",\"Women\"]", 1899, 2699, 4.5, 62,
                        "https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=compress&cs=tinysrgb&w=900",
                        "Off-White", "[\"6\",\"7\",\"8\",\"9\",\"10\"]", 45,
                        "Durable cotton canvas sneakers with cushioned ortholite footbed.");
                saveProd(productRepo, "sport-slides", "Cushioned Pool Slides", "FORM", "Footwear", "Footwear", "Sportswear", "[\"Men\",\"Women\"]", 449, 799, 4.4, 98,
                        "https://images.unsplash.com/photo-1603487742131-4160ec999306?auto=compress&cs=tinysrgb&w=900",
                        "Black", "[\"6\",\"7\",\"8\",\"9\",\"10\"]", 75,
                        "Lightweight contoured EVA sport slides for everyday comfort.");

                saveProd(productRepo, "everyday-set", "Everyday Ease Set", "MUSE", "Kids", "Casual", "Casual", null, 1299, 1899, 4.6, 19,
                        "https://images.unsplash.com/photo-1519457431-44ccd64a579b?auto=compress&cs=tinysrgb&w=900",
                        "Cream", "[\"2-3Y\",\"4-5Y\",\"6-7Y\",\"8-9Y\"]", 30,
                        "Ultra-soft waffle knit organic cotton sweatshirt and joggers.");
                saveProd(productRepo, "kids-organic-tee", "Kids Organic Play T-Shirt", "MUSE", "Kids", "T-Shirts", "Casual", null, 399, 699, 4.6, 47,
                        "https://images.unsplash.com/photo-1518831959646-742c3a14ebf7?auto=compress&cs=tinysrgb&w=900",
                        "Sage", "[\"2-3Y\",\"4-5Y\",\"6-7Y\",\"8-9Y\"]", 60,
                        "Gentle breathable cotton T-shirt crafted for active everyday play.");
                saveProd(productRepo, "kids-denim-jacket", "Junior Denim Trucker Jacket", "FORM", "Kids", "Jackets", "Casual", null, 1699, 2499, 4.8, 23,
                        "https://images.unsplash.com/photo-1503919545889-aef636e10ad4?auto=compress&cs=tinysrgb&w=900",
                        "Washed Blue", "[\"3-4Y\",\"5-6Y\",\"7-8Y\",\"9-10Y\"]", 25,
                        "Durable pure cotton denim jacket with brass snap buttons.");
                saveProd(productRepo, "kids-party-dress", "Girls Embroidered Party Dress", "MUSE", "Kids", "Dresses", "Party Wear", null, 1899, 2999, 4.9, 31,
                        "https://images.unsplash.com/photo-1622290291468-a28f7a7dc6a8?auto=compress&cs=tinysrgb&w=900",
                        "Blush Pink", "[\"2-3Y\",\"4-5Y\",\"6-7Y\",\"8-9Y\"]", 22,
                        "Tiered tulle frock with delicate floral embroidery on bodice.");
                saveProd(productRepo, "kids-linen-shirt", "Boys Resort Collar Linen Shirt", "AUREL", "Kids", "Shirts", "Casual", null, 1199, 1799, 4.5, 14,
                        "https://images.unsplash.com/photo-1519238263530-99bdd11df2ea?auto=compress&cs=tinysrgb&w=900",
                        "Sage", "[\"3-4Y\",\"5-6Y\",\"7-8Y\",\"9-10Y\"]", 28,
                        "Breathable linen-cotton blend shirt with camp collar.");

                saveProd(productRepo, "daily-tote", "Daily Carry Tote", "OBJECTS", "Accessories", "Bags", "Casual", null, 1599, 2499, 4.5, 37,
                        "https://images.pexels.com/photos/13131123/pexels-photo-13131123.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1200&w=1000",
                        "Forest", "[\"One size\"]", 40,
                        "Structured heavy canvas tote with genuine leather handles.");
                saveProd(productRepo, "minimal-leather-watch", "Chronometer 40mm Minimal Watch", "OBJECTS", "Accessories", "Watches", "Formal", null, 4999, 7999, 4.9, 58,
                        "https://images.unsplash.com/photo-1524805444758-089113d48a6d?auto=compress&cs=tinysrgb&w=900",
                        "Silver / Tan", "[\"One size\"]", 15,
                        "Surgical grade 316L stainless steel case with sapphire crystal glass.");
                saveProd(productRepo, "sunglasses-aviator", "Handmade Acetate Sunglasses", "FORM", "Accessories", "Other", "Casual", null, 2899, 4299, 4.7, 44,
                        "https://images.unsplash.com/photo-1511499767150-a48a237f0083?auto=compress&cs=tinysrgb&w=900",
                        "Tortoise", "[\"One size\"]", 25,
                        "Custom Italian acetate frame fitted with polarized UV400 lenses.");
            }

            if (orderRepo.count() == 0) {
                Order o1 = new Order();
                o1.setId("SHP-240821");
                o1.setCustomerName("Alex Morgan");
                o1.setCustomerEmail("alex.morgan@email.com");
                o1.setCustomerPhone("+91 98765 43210");
                o1.setDeliveryFullName("Alex Morgan");
                o1.setDeliveryMobile("+91 98765 43210");
                o1.setDeliveryAddress("Flat 402, Green Glen Residency, Outer Ring Road");
                o1.setDeliveryCity("Bengaluru");
                o1.setDeliveryState("Karnataka");
                o1.setDeliveryPincode("560103");
                o1.setSubtotal(4098);
                o1.setDeliveryCharge(0);
                o1.setDiscount(0);
                o1.setTotal(4098);
                o1.setPaymentMethod("UPI");
                o1.setPaymentStatus("Paid");
                o1.setStatus("Delivered");

                OrderItem i1 = new OrderItem();
                i1.setOrder(o1);
                i1.setProductId("linen-overshirt");
                i1.setProductName("The Linen Overshirt");
                i1.setBrand("AUREL");
                i1.setPrice(2499);
                i1.setQuantity(1);
                i1.setSize("L");
                i1.setColor("Sand");
                i1.setImage("https://images.unsplash.com/photo-1654463313125-20ac01f54613?crop=entropy&cs=srgb&fm=jpg&q=85&w=900");
                o1.getItems().add(i1);

                OrderItem i2 = new OrderItem();
                i2.setOrder(o1);
                i2.setProductId("daily-tote");
                i2.setProductName("Daily Carry Tote");
                i2.setBrand("OBJECTS");
                i2.setPrice(1599);
                i2.setQuantity(1);
                i2.setSize("One size");
                i2.setColor("Forest");
                i2.setImage("https://images.pexels.com/photos/13131123/pexels-photo-13131123.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1200&w=1000");
                o1.getItems().add(i2);
                orderRepo.save(o1);

                Order o2 = new Order();
                o2.setId("SHP-241105");
                o2.setCustomerName("Alex Morgan");
                o2.setCustomerEmail("alex.morgan@email.com");
                o2.setCustomerPhone("+91 98765 43210");
                o2.setDeliveryFullName("Alex Morgan");
                o2.setDeliveryMobile("+91 98765 43210");
                o2.setDeliveryAddress("Flat 402, Green Glen Residency, Outer Ring Road");
                o2.setDeliveryCity("Bengaluru");
                o2.setDeliveryState("Karnataka");
                o2.setDeliveryPincode("560103");
                o2.setSubtotal(3299);
                o2.setDeliveryCharge(0);
                o2.setDiscount(0);
                o2.setTotal(3299);
                o2.setPaymentMethod("Credit Card");
                o2.setPaymentStatus("Paid");
                o2.setStatus("Shipped");

                OrderItem i3 = new OrderItem();
                i3.setOrder(o2);
                i3.setProductId("olive-midi");
                i3.setProductName("Olive Column Dress");
                i3.setBrand("NOMA");
                i3.setPrice(3299);
                i3.setQuantity(1);
                i3.setSize("M");
                i3.setColor("Olive");
                i3.setImage("https://images.pexels.com/photos/9489282/pexels-photo-9489282.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1000&w=800");
                o2.getItems().add(i3);
                orderRepo.save(o2);
            }
        };
    }

    private void saveProd(
            ProductRepository repo,
            String id,
            String name,
            String brand,
            String category,
            String subcategory,
            String style,
            String audienceJson,
            int price,
            int originalPrice,
            double rating,
            int reviews,
            String image,
            String color,
            String sizesJson,
            int stock,
            String description
    ) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setBrand(brand);
        p.setCategory(category);
        p.setSubcategory(subcategory);
        p.setStyle(style);
        p.setAudienceJson(audienceJson);
        p.setPrice(price);
        p.setOriginalPrice(originalPrice);
        p.setRating(rating);
        p.setReviews(reviews);
        p.setImage(image);
        p.setColor(color);
        p.setSizesJson(sizesJson);
        p.setStock(stock);
        p.setDescription(description);
        repo.save(p);
    }
}
