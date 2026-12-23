CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL
);
CREATE TABLE refresh_token (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  token_hash VARCHAR(64) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  expires_at TIMESTAMP(6) NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE category (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE
);
CREATE TABLE supplier (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(150) NOT NULL,
  email VARCHAR(150)
);
CREATE TABLE product (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  sku VARCHAR(50) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  category_id BIGINT NOT NULL,
  supplier_id BIGINT,
  price DECIMAL(12,2) NOT NULL CHECK (price >= 0),
  reorder_level INT NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 0,
  FOREIGN KEY (category_id) REFERENCES category(id),
  FOREIGN KEY (supplier_id) REFERENCES supplier(id)
);
CREATE TABLE batch (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id BIGINT NOT NULL,
  batch_number VARCHAR(60) NOT NULL,
  expiry_date DATE,
  quantity INT NOT NULL CHECK (quantity >= 0),
  version INT NOT NULL DEFAULT 0,
  UNIQUE (product_id, batch_number),
  FOREIGN KEY (product_id) REFERENCES product(id)
);
CREATE TABLE stock_movement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  batch_id BIGINT NOT NULL,
  type VARCHAR(20) NOT NULL,
  quantity_change INT NOT NULL,
  reason VARCHAR(255),
  created_by BIGINT NOT NULL,
  created_at TIMESTAMP(6) NOT NULL,
  FOREIGN KEY (batch_id) REFERENCES batch(id),
  FOREIGN KEY (created_by) REFERENCES users(id)
);