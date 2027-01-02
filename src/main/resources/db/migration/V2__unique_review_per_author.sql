ALTER TABLE reviews
    ADD CONSTRAINT uk_reviews_product_id_author_id UNIQUE (product_id, author_id);

DROP INDEX idx_reviews_product_id;
