package com.andr3yqq.cosmeticsshop.cart;

import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CartItemDTO {
    private Long id;
    private Long productId;
    @Positive(message = "Quantity must be greater than zero")
    private Integer quantity;
}
