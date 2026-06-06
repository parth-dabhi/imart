-- Remove old unique constraint with wrong column order
ALTER TABLE stock
    DROP CONSTRAINT uq_stock_product_store;

-- Create new unique constraint with optimized order
-- (dark_store_id, product_id)
ALTER TABLE stock
    ADD CONSTRAINT uq_stock_store_product
        UNIQUE (dark_store_id, product_id);