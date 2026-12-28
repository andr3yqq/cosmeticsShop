package com.andr3yqq.cosmeticsshop.address;

import java.time.LocalDateTime;

public record AddressResponse(
        Long id,
        String streetLine1,
        String streetLine2,
        String city,
        String state,
        String zipcode,
        String country,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
