package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.address.Address;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ShippingAddress(
        @Column(name = "shipping_street_line1", nullable = false)
        String streetLine1,
        @Column(name = "shipping_street_line2")
        String streetLine2,
        @Column(name = "shipping_city", nullable = false)
        String city,
        @Column(name = "shipping_state", nullable = false)
        String state,
        @Column(name = "shipping_zipcode", nullable = false)
        String zipcode,
        @Column(name = "shipping_country", nullable = false)
        String country
) {
    static ShippingAddress from(Address address) {
        return new ShippingAddress(address.getStreetLine1(), address.getStreetLine2(), address.getCity(),
                address.getState(), address.getZipcode(), address.getCountry());
    }
}
