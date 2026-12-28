package com.andr3yqq.cosmeticsshop.address;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.*;

class AddressMapperTest {

    private final AddressMapper addressMapper = Mappers.getMapper(AddressMapper.class);

    @Test
    void toAddress_LeavesIdAndTimestampsUnset() {
        AddressRequest request = new AddressRequest("123 Street", "Apt 1", "City", "State", "12345", "Country");

        Address address = addressMapper.toAddress(request);

        assertNull(address.getId());
        assertNull(address.getCreatedAt());
        assertNull(address.getUpdatedAt());
        assertEquals("123 Street", address.getStreetLine1());
        assertEquals("Country", address.getCountry());
    }
}
