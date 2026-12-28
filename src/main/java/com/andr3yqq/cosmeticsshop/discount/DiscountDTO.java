package com.andr3yqq.cosmeticsshop.discount;

import com.andr3yqq.cosmeticsshop.brand.BrandResponse;
import com.andr3yqq.cosmeticsshop.product.ProductResponse;
import com.andr3yqq.cosmeticsshop.user.UserResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DiscountDTO {
    private Long id;
    @NotBlank(message = "Discount name cannot be blank")
    private String name;
    private String description;
    @Positive(message = "Discount percentage must be greater than zero")
    private Double discountPercentage;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private List<ProductResponse> appliedToProducts;
    private List<String> appliedToCategories;
    private List<UserResponse> appliedToUsers;
    private List<BrandResponse> appliedToBrands;
}
