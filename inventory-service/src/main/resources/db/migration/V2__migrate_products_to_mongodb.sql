-- Products are now stored in MongoDB; remove them from PostgreSQL.
-- 1. Drop the FK constraint so stock no longer references the products table.
ALTER TABLE stock DROP CONSTRAINT fk_stock_product;

-- 2. Change product_id from UUID type to VARCHAR(36) so it can hold MongoDB document IDs (UUID strings).
ALTER TABLE stock ALTER COLUMN product_id TYPE VARCHAR(36) USING product_id::TEXT;

-- 3. Drop the products table; it is no longer managed by this schema.
DROP TABLE products;
