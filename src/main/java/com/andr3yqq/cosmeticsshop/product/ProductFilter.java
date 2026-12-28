package com.andr3yqq.cosmeticsshop.product;

import java.math.BigDecimal;

public record ProductFilter(
        String brand,
        String category,
        String q,
        BigDecimal minPrice,
        BigDecimal maxPrice
) {
}
