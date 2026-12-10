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
    role VARCHAR(20) NOT NULL DEFAULT 'ROLE_CUSTOMER',
    session_version BIGINT NOT NULL DEFAULT 0,
    cart_json TEXT,
    wishlist_json TEXT,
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
    customer_id VARCHAR(64),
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
    razorpay_order_id VARCHAR(80) UNIQUE,
    razorpay_payment_id VARCHAR(84) UNIQUE,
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
