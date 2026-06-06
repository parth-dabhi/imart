CREATE TABLE dark_stores (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    latitude DECIMAL(10, 7),
    longitude DECIMAL(11, 7),
    geohash VARCHAR(12),
    pincode VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE
);

CREATE INDEX idx_dark_stores_geohash ON dark_stores(geohash);

CREATE TABLE products (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    category VARCHAR(255),
    image_url VARCHAR(1024),
    price DECIMAL(10, 2) NOT NULL,
    unit VARCHAR(50)
);

CREATE TABLE stock (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    dark_store_id UUID NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    reserved INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_stock_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_stock_dark_store FOREIGN KEY (dark_store_id) REFERENCES dark_stores(id),
    CONSTRAINT uq_stock_product_store UNIQUE (product_id, dark_store_id)
);
