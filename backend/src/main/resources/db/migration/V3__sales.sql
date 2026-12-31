CREATE TABLE sales_order (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer VARCHAR(150) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_by BIGINT NOT NULL,
  created_at TIMESTAMP(6) NOT NULL,
  FOREIGN KEY (created_by) REFERENCES users(id)
);
CREATE TABLE sales_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL,
  batch_id BIGINT NOT NULL,
  quantity INT NOT NULL CHECK (quantity > 0),
  returned_qty INT NOT NULL DEFAULT 0,
  unit_price DECIMAL(12,2) NOT NULL,
  FOREIGN KEY (order_id) REFERENCES sales_order(id),
  FOREIGN KEY (batch_id) REFERENCES batch(id)
);