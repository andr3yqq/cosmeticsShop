package com.andr3yqq.cosmeticsshop.address;

import jakarta.validation.constraints.NotBlank;

public record AddressRequest(
        @NotBlank(message = "Street line 1 cannot be blank")
        String streetLine1,
        String streetLine2,
        @NotBlank(message = "City cannot be blank")
        String city,
        @NotBlank(message = "State cannot be blank")
        String state,
        @NotBlank(message = "Zipcode cannot be blank")
        String zipcode,
        @NotBlank(message = "Country cannot be blank")
        String country
) {
}
