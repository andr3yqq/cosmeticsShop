package com.andr3yqq.cosmeticsshop.address;

import java.time.Instant;

public record AddressResponse(
        Long id,
        String streetLine1,
        String streetLine2,
        String city,
        String state,
        String zipcode,
        String country,
        Instant createdAt,
        Instant updatedAt
) {
}
