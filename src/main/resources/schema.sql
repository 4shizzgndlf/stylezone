CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    starts_at DATETIME NOT NULL UNIQUE,
    beard BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS shop_orders (
    session_id VARCHAR(255) PRIMARY KEY,
    items VARCHAR(1024) NOT NULL,
    amount_ore BIGINT NOT NULL,
    payment_status VARCHAR(16) NOT NULL,
    customer_email VARCHAR(320),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS purchases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    session_id VARCHAR(255) NOT NULL UNIQUE,
    ordered_at DATETIME NOT NULL,
    FOREIGN KEY (session_id) REFERENCES shop_orders(session_id),
    INDEX purchases_user (user_id)
);

CREATE TABLE IF NOT EXISTS admin_order_views (
    admin_id INT NOT NULL,
    purchase_id BIGINT NOT NULL,
    PRIMARY KEY (admin_id, purchase_id)
);
