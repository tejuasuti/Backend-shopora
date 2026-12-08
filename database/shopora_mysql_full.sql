-- =====================================================================
-- SHOPORA Complete MySQL 8 Deployment Script (Schema + Seed Data)
-- Run: mysql -u root -p < shopora_mysql_full.sql
-- =====================================================================

-- SHOPORA MySQL 8 Production Schema
CREATE DATABASE IF NOT EXISTS shopora
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE shopora;

CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(190) NOT NULL UNIQUE,
    phone VARCHAR(40),
    password_hash VARCHAR(255) NOT NULL,
    otp_hash VARCHAR(255),
    otp_expires_at BIGINT,
    otp_used BOOLEAN NOT NULL DEFAULT FALSE,
    otp_attempts INT NOT NULL DEFAULT 0,
    last_otp_sent_at BIGINT,
    reset_token_hash VARCHAR(128),
    reset_token_expires_at BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS products (
    id VARCHAR(80) PRIMARY KEY,
    name VARCHAR(180) NOT NULL,
    brand VARCHAR(100) NOT NULL,
    category VARCHAR(80) NOT NULL,
    subcategory VARCHAR(80),
    style VARCHAR(80),
    audience_json VARCHAR(255),
    price INT NOT NULL,
    original_price INT NOT NULL,
    rating DOUBLE DEFAULT 4.7,
    reviews INT DEFAULT 1,
    image LONGTEXT NOT NULL,
    color VARCHAR(80),
    sizes_json VARCHAR(500),
    stock INT NOT NULL DEFAULT 20,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_products_category (category),
    INDEX idx_products_price (price),
    INDEX idx_products_subcategory (subcategory)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS orders (
    id VARCHAR(64) PRIMARY KEY,
    customer_name VARCHAR(120) NOT NULL,
    customer_email VARCHAR(190),
    customer_phone VARCHAR(40),
    delivery_full_name VARCHAR(120) NOT NULL,
    delivery_mobile VARCHAR(40) NOT NULL,
    delivery_address VARCHAR(500) NOT NULL,
    delivery_city VARCHAR(100) NOT NULL,
    delivery_state VARCHAR(100) NOT NULL,
    delivery_pincode VARCHAR(20) NOT NULL,
    subtotal INT NOT NULL,
    delivery_charge INT NOT NULL DEFAULT 0,
    discount INT NOT NULL DEFAULT 0,
    total INT NOT NULL,
    payment_method VARCHAR(60) NOT NULL,
    payment_status VARCHAR(60) NOT NULL,
    status VARCHAR(60) NOT NULL DEFAULT 'Order Placed',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_orders_created_at (created_at),
    INDEX idx_orders_customer_email (customer_email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id VARCHAR(64) NOT NULL,
    product_id VARCHAR(80),
    product_name VARCHAR(180) NOT NULL,
    brand VARCHAR(100),
    price INT NOT NULL,
    quantity INT NOT NULL,
    size VARCHAR(40),
    color VARCHAR(60),
    image LONGTEXT,
    INDEX idx_order_items_order_id (order_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- SHOPORA MySQL Seed Data
USE shopora;

INSERT IGNORE INTO users (id, name, email, phone, password_hash) VALUES ('user-1', 'Alex Morgan', 'alex.morgan@email.com', '+91 98765 43210', '$2b$10$e.3I9zFom78Xg15c5i7NXekBB3PtGhPAphmfAOcgd7.WBawL9gKpe');
INSERT IGNORE INTO users (id, name, email, phone, password_hash) VALUES ('user-2', 'Demo Member', 'demo@shopora.com', '+91 98765 11111', '$2b$10$e.3I9zFom78Xg15c5i7NXekBB3PtGhPAphmfAOcgd7.WBawL9gKpe');

INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('linen-overshirt', 'The Linen Overshirt', 'AUREL', 'Men', 'Shirts', 'Casual', NULL, 2499, 3999, 4.8, 42, 'https://images.unsplash.com/photo-1654463313125-20ac01f54613?crop=entropy&cs=srgb&fm=jpg&q=85&w=900', 'Sand', '["S","M","L","XL"]', 35, 'Crafted from breathable pure European linen with relaxed collar and horn-tone buttons. Designed for casual layering in warm weather.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('men-cotton-everyday-shirt', 'Classic Cotton Poplin Shirt', 'FORM', 'Men', 'Shirts', 'Casual', NULL, 899, 1499, 4.6, 64, 'https://images.unsplash.com/photo-1602810318383-e386cc2a3ccf?auto=compress&cs=tinysrgb&w=900', 'White', '["S","M","L","XL"]', 48, 'Crisp breathable 100% cotton poplin shirt tailored for everyday comfort and effortless styling.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('men-formal-oxford-shirt', 'Slim Formal Oxford Shirt', 'AUREL', 'Men', 'Shirts', 'Formal', NULL, 949, 1699, 4.7, 51, 'https://images.unsplash.com/photo-1620012253295-c15cc3e65df4?auto=compress&cs=tinysrgb&w=900', 'Sky Blue', '["S","M","L","XL","XXL"]', 32, 'Wrinkle-resistant tailored Oxford formal shirt with structured spread collar and clean cuffs.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('men-essential-tee', 'Essential Crewneck T-Shirt', 'FORM', 'Men', 'T-Shirts', 'Casual', NULL, 449, 799, 4.5, 112, 'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=compress&cs=tinysrgb&w=900', 'White', '["S","M","L","XL","XXL"]', 85, 'Soft combed organic cotton crewneck tee with reinforced rib collar for daily wear.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('city-denim', 'City Denim Set', 'FORM', 'Men', 'Jackets', 'Casual', NULL, 2199, 3299, 4.6, 29, 'https://images.unsplash.com/photo-1610686499951-6092ab581bdc?crop=entropy&cs=srgb&fm=jpg&q=85&w=900', 'Charcoal', '["S","M","L","XL","XXL"]', 28, 'Heavyweight washed cotton denim jacket with twin chest pockets and matched modern straight cut.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('weekend-shirt', 'Weekend Shirt', 'FORM', 'Men', 'Shirts', 'Casual', NULL, 1799, 2799, 4.4, 18, 'https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=compress&cs=tinysrgb&w=900', 'Terracotta', '["S","M","L","XL"]', 40, 'Textured casual cotton twill shirt with garment-dyed finish. Soft hand-feel and easy regular fit.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('tailored-blazer-men', 'Italian Wool Blend Blazer', 'AUREL', 'Men', 'Formal', 'Formal', NULL, 5499, 8999, 4.9, 36, 'https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=compress&cs=tinysrgb&w=900', 'Navy', '["38","40","42","44"]', 15, 'Sharp deconstructed blazer crafted from wool blend with notched lapels and dual back vents for formal refinement.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('black-formal-pants-men', 'Tailored Black Formal Pants', 'STUDIO', 'Men', 'Pants', 'Formal', NULL, 1699, 2599, 4.7, 45, 'https://images.unsplash.com/photo-1594938298603-c8148c4dae35?auto=compress&cs=tinysrgb&w=900', 'Black', '["30","32","34","36","38"]', 30, 'Sleek straight-tapered black formal trousers in stretch suiting fabric for sharp all-day office comfort.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('pleated-trouser-men', 'Pleated Relaxed Trousers', 'STUDIO', 'Men', 'Pants', 'Formal', NULL, 2299, 3499, 4.7, 24, 'https://images.unsplash.com/photo-1479064555552-3ef4979f8908?auto=compress&cs=tinysrgb&w=900', 'Olive', '["30","32","34","36"]', 25, 'Contemporary double-pleated trousers with clean front taper and concealed hook closure.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('men-slim-jeans', 'Selvedge Slim Fit Jeans', 'FORM', 'Men', 'Jeans', 'Casual', NULL, 1899, 2999, 4.6, 58, 'https://images.unsplash.com/photo-1542272604-787c3835535d?auto=compress&cs=tinysrgb&w=900', 'Indigo', '["30","32","34","36"]', 40, 'Mid-rise slim fit indigo denim crafted with subtle stretch for effortless daily movement.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('knit-polo-men', 'Merino Knit Polo', 'AUREL', 'Men', 'T-Shirts', 'Casual', NULL, 1999, 2999, 4.5, 31, 'https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?auto=compress&cs=tinysrgb&w=900', 'Taupe', '["S","M","L","XL"]', 20, 'Ultra-fine gauge knit polo shirt with ribbed trims and open collar for smart-casual dressing.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('olive-midi', 'Olive Column Dress', 'NOMA', 'Women', 'Dresses', 'Party Wear', NULL, 3299, 4999, 4.7, 54, 'https://images.pexels.com/photos/9489282/pexels-photo-9489282.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1000&w=800', 'Olive', '["S","M","L"]', 22, 'Sleek column silhouette with clean square neckline and subtle back slit. Made from midweight drape fabric.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('women-birthday-dress', 'Blush Pleated Birthday Dress', 'MUSE', 'Women', 'Dresses', 'Party Wear', NULL, 1899, 2999, 4.8, 73, 'https://images.unsplash.com/photo-1566174053879-31528523f8ae?auto=compress&cs=tinysrgb&w=900', 'Blush Pink', '["XS","S","M","L"]', 26, 'Softly pleated midi party dress with cinched waist and flattering A-line movement for birthdays and celebrations.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('women-printed-kurti', 'Block Print Cotton Kurti', 'NOMA', 'Women', 'Kurtis', 'Traditional', NULL, 899, 1499, 4.6, 94, 'https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?auto=compress&cs=tinysrgb&w=900', 'Indigo', '["S","M","L","XL","XXL"]', 50, 'Hand-inspired artisanal block-print straight kurti in breathable pure cotton.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('women-festive-saree', 'Chanderi Silk Festive Saree', 'NOMA', 'Women', 'Sarees', 'Traditional', NULL, 3499, 5499, 4.9, 41, 'https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=compress&cs=tinysrgb&w=900', 'Crimson', '["Free Size"]', 14, 'Luminous Chanderi silk-blend saree featuring woven zari border and matching unstitched blouse piece.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('women-ribbed-top', 'Ribbed Everyday T-Shirt', 'MUSE', 'Women', 'T-Shirts', 'Casual', NULL, 499, 899, 4.5, 87, 'https://images.unsplash.com/photo-1503342217505-b0a15ec3261c?auto=compress&cs=tinysrgb&w=900', 'Ivory', '["XS","S","M","L"]', 60, 'Fitted ribbed cotton-modal everyday tee with gentle stretch and breathable softness.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('soft-knit', 'Soft Knit Co-ord', 'MUSE', 'Women', 'Dresses', 'Casual', NULL, 2899, 4499, 4.9, 68, 'https://images.unsplash.com/photo-1581078369537-0834934ab127?crop=entropy&cs=srgb&fm=jpg&q=85&w=900', 'Ivory', '["S","M","L","XL"]', 30, 'Two-piece cozy knit pairing featuring a slouchy mock-neck jumper and wide-leg knit bottoms.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('green-edit', 'The Green Edit Silk Maxi', 'NOMA', 'Women', 'Dresses', 'Party Wear', NULL, 3899, 5999, 4.8, 47, 'https://images.pexels.com/photos/29816398/pexels-photo-29816398.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1000&w=800', 'Forest', '["S","M","L"]', 18, 'Flowing fluid maxi dress with gathered waist detail and draped sleeves in rich jewel forest tone.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('floral-wrap-dress', 'Botanical Floral Wrap Dress', 'MUSE', 'Women', 'Dresses', 'Casual', NULL, 2699, 4199, 4.7, 38, 'https://images.unsplash.com/photo-1572804013309-59a88b7e92f1?auto=compress&cs=tinysrgb&w=900', 'Rose', '["XS","S","M","L"]', 24, 'Romantic wrap dress in hand-drawn botanical print with tie-side waist and flutter hemline.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('satin-slip-dress', 'Champagne Satin Slip Dress', 'NOMA', 'Women', 'Dresses', 'Party Wear', NULL, 3499, 5299, 4.8, 29, 'https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=compress&cs=tinysrgb&w=900', 'Champagne', '["S","M","L"]', 16, 'Bias-cut satin slip dress that hugs natural contours. Features delicate spaghetti straps and cowl neckline.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('linen-trench-women', 'Oversized Linen Trench', 'AUREL', 'Women', 'Dresses', 'Formal', NULL, 4299, 6499, 4.9, 21, 'https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=compress&cs=tinysrgb&w=900', 'Camel', '["S","M","L"]', 12, 'Dramatic lightweight trench coat crafted from heavy unlined linen with storm flap and storm collar.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('forest-runner', 'Forest Runner Sneakers', 'FORM', 'Footwear', 'Footwear', 'Sportswear', '["Men","Women"]', 2799, 3999, 4.7, 53, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=compress&cs=tinysrgb&w=900', 'Forest', '["6","7","8","9","10","11"]', 35, 'Engineered mesh running sneaker with sculpted shock-absorbent midsole and gum rubber tread.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('leather-loafers', 'Classic Penny Loafers', 'OBJECTS', 'Footwear', 'Footwear', 'Formal', '["Men"]', 3899, 5999, 4.8, 34, 'https://images.unsplash.com/photo-1614252235316-8c857d38b5f4?auto=compress&cs=tinysrgb&w=900', 'Cognac', '["7","8","9","10","11"]', 20, 'Hand-stitched full grain Italian leather penny loafers with stacked leather heel and leather insole.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('strappy-heels', 'Minimalist Block Heels', 'MUSE', 'Footwear', 'Footwear', 'Party Wear', '["Women"]', 3199, 4799, 4.6, 27, 'https://images.unsplash.com/photo-1543163521-1bf539c55dd2?auto=compress&cs=tinysrgb&w=900', 'Alabaster', '["5","6","7","8","9"]', 25, 'Square-toe women''s sandals with slender tubular straps and cushioned 2.5-inch architectural block heel.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('women-court-sneakers', 'Women''s Everyday Court Shoes', 'MUSE', 'Footwear', 'Footwear', 'Casual', '["Women"]', 1799, 2699, 4.7, 65, 'https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=compress&cs=tinysrgb&w=900', 'White', '["5","6","7","8","9"]', 38, 'Clean low-profile women''s everyday court sneakers with cushioned memory-foam collar.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('chelsea-boots', 'Heritage Chelsea Boots', 'FORM', 'Footwear', 'Footwear', 'Formal', '["Men","Women"]', 4499, 6999, 4.9, 41, 'https://images.unsplash.com/photo-1638247025967-b4e38f787b76?auto=compress&cs=tinysrgb&w=900', 'Black', '["7","8","9","10","11"]', 18, 'Supple waxed leather Chelsea boots with elasticated side gussets and lugged commuter outsole.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('canvas-low-top', 'Vintage Canvas Low-Top', 'OBJECTS', 'Footwear', 'Footwear', 'Casual', '["Men","Women"]', 1899, 2699, 4.5, 62, 'https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=compress&cs=tinysrgb&w=900', 'Off-White', '["6","7","8","9","10"]', 45, 'Durable cotton canvas sneakers with vulcanized rubber foxing and cushioned ortholite footbed.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('sport-slides', 'Cushioned Pool Slides', 'FORM', 'Footwear', 'Footwear', 'Sportswear', '["Men","Women"]', 449, 799, 4.4, 98, 'https://images.unsplash.com/photo-1603487742131-4160ec999306?auto=compress&cs=tinysrgb&w=900', 'Black', '["6","7","8","9","10"]', 75, 'Lightweight contoured EVA sport slides for post-workout and everyday comfort.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('everyday-set', 'Everyday Ease Set', 'MUSE', 'Kids', 'Casual', 'Casual', NULL, 1299, 1899, 4.6, 19, 'https://images.unsplash.com/photo-1519457431-44ccd64a579b?auto=compress&cs=tinysrgb&w=900', 'Cream', '["2-3Y","4-5Y","6-7Y","8-9Y"]', 30, 'Ultra-soft waffle knit organic cotton sweatshirt and matching drawstring joggers for all-day play.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('kids-organic-tee', 'Kids Organic Play T-Shirt', 'MUSE', 'Kids', 'T-Shirts', 'Casual', NULL, 399, 699, 4.6, 47, 'https://images.unsplash.com/photo-1518831959646-742c3a14ebf7?auto=compress&cs=tinysrgb&w=900', 'Sage', '["2-3Y","4-5Y","6-7Y","8-9Y"]', 60, 'Gentle breathable cotton T-shirt crafted for active everyday kids'' play.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('kids-denim-jacket', 'Junior Denim Trucker Jacket', 'FORM', 'Kids', 'Jackets', 'Casual', NULL, 1699, 2499, 4.8, 23, 'https://images.unsplash.com/photo-1503919545889-aef636e10ad4?auto=compress&cs=tinysrgb&w=900', 'Washed Blue', '["3-4Y","5-6Y","7-8Y","9-10Y"]', 25, 'Durable pure cotton denim jacket with brass snap buttons and cozy relaxed fit.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('kids-party-dress', 'Girls Embroidered Party Dress', 'MUSE', 'Kids', 'Dresses', 'Party Wear', NULL, 1899, 2999, 4.9, 31, 'https://images.unsplash.com/photo-1622290291468-a28f7a7dc6a8?auto=compress&cs=tinysrgb&w=900', 'Blush Pink', '["2-3Y","4-5Y","6-7Y","8-9Y"]', 22, 'Tiered tulle frock with delicate floral embroidery on bodice and satin ribbon waist sash.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('kids-linen-shirt', 'Boys Resort Collar Linen Shirt', 'AUREL', 'Kids', 'Shirts', 'Casual', NULL, 1199, 1799, 4.5, 14, 'https://images.unsplash.com/photo-1519238263530-99bdd11df2ea?auto=compress&cs=tinysrgb&w=900', 'Sage', '["3-4Y","5-6Y","7-8Y","9-10Y"]', 28, 'Breathable linen-cotton blend shirt with camp collar and lightweight mother-of-pearl buttons.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('daily-tote', 'Daily Carry Tote', 'OBJECTS', 'Accessories', 'Bags', 'Casual', NULL, 1599, 2499, 4.5, 37, 'https://images.pexels.com/photos/13131123/pexels-photo-13131123.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1200&w=1000', 'Forest', '["One size"]', 40, 'Structured heavy canvas tote with genuine leather handles, interior padded laptop divider, and magnetic closure.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('minimal-leather-watch', 'Chronometer 40mm Minimal Watch', 'OBJECTS', 'Accessories', 'Watches', 'Formal', NULL, 4999, 7999, 4.9, 58, 'https://images.unsplash.com/photo-1524805444758-089113d48a6d?auto=compress&cs=tinysrgb&w=900', 'Silver / Tan', '["One size"]', 15, 'Surgical grade 316L stainless steel case with sapphire crystal glass and interchangeable vegetable-tanned leather band.');
INSERT IGNORE INTO products (id, name, brand, category, subcategory, style, audience_json, price, original_price, rating, reviews, image, color, sizes_json, stock, description) VALUES ('sunglasses-aviator', 'Handmade Acetate Sunglasses', 'FORM', 'Accessories', 'Other', 'Casual', NULL, 2899, 4299, 4.7, 44, 'https://images.unsplash.com/photo-1511499767150-a48a237f0083?auto=compress&cs=tinysrgb&w=900', 'Tortoise', '["One size"]', 25, 'Custom Italian acetate frame fitted with polarized UV400 lenses and 5-barrel German hinges.');

INSERT IGNORE INTO orders (id, customer_name, customer_email, customer_phone, delivery_full_name, delivery_mobile, delivery_address, delivery_city, delivery_state, delivery_pincode, subtotal, delivery_charge, discount, total, payment_method, payment_status, status)
VALUES
  ('SHP-240821', 'Alex Morgan', 'alex.morgan@email.com', '+91 98765 43210', 'Alex Morgan', '+91 98765 43210', 'Flat 402, Green Glen Residency, Outer Ring Road', 'Bengaluru', 'Karnataka', '560103', 4098, 0, 0, 4098, 'UPI', 'Paid', 'Delivered'),
  ('SHP-241105', 'Alex Morgan', 'alex.morgan@email.com', '+91 98765 43210', 'Alex Morgan', '+91 98765 43210', 'Flat 402, Green Glen Residency, Outer Ring Road', 'Bengaluru', 'Karnataka', '560103', 3299, 0, 0, 3299, 'Credit Card', 'Paid', 'Shipped');

INSERT INTO order_items (order_id, product_id, product_name, brand, price, quantity, size, color, image)
SELECT 'SHP-240821', 'linen-overshirt', 'The Linen Overshirt', 'AUREL', 2499, 1, 'L', 'Sand', 'https://images.unsplash.com/photo-1654463313125-20ac01f54613?crop=entropy&cs=srgb&fm=jpg&q=85&w=900'
WHERE NOT EXISTS (SELECT 1 FROM order_items WHERE order_id = 'SHP-240821' AND product_id = 'linen-overshirt');

INSERT INTO order_items (order_id, product_id, product_name, brand, price, quantity, size, color, image)
SELECT 'SHP-240821', 'daily-tote', 'Daily Carry Tote', 'OBJECTS', 1599, 1, 'One size', 'Forest', 'https://images.pexels.com/photos/13131123/pexels-photo-13131123.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1200&w=1000'
WHERE NOT EXISTS (SELECT 1 FROM order_items WHERE order_id = 'SHP-240821' AND product_id = 'daily-tote');

INSERT INTO order_items (order_id, product_id, product_name, brand, price, quantity, size, color, image)
SELECT 'SHP-241105', 'olive-midi', 'Olive Column Dress', 'NOMA', 3299, 1, 'M', 'Olive', 'https://images.pexels.com/photos/9489282/pexels-photo-9489282.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=1000&w=800'
WHERE NOT EXISTS (SELECT 1 FROM order_items WHERE order_id = 'SHP-241105' AND product_id = 'olive-midi');
