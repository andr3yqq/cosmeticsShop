package com.andr3yqq.cosmeticsshop.address;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AddressMapperTest {

    private final AddressMapper addressMapper = Mappers.getMapper(AddressMapper.class);

    @Test
    void toAddress_IgnoresClientSuppliedIdAndTimestamps() {
        AddressDTO dto = new AddressDTO(99L, "123 Street", "Apt 1", "City", "State", "12345", "Country",
                LocalDateTime.now(), LocalDateTime.now());

        Address address = addressMapper.toAddress(dto);

        assertNull(address.getId());
        assertNull(address.getCreatedAt());
        assertNull(address.getUpdatedAt());
        assertEquals("123 Street", address.getStreetLine1());
        assertEquals("Country", address.getCountry());
    }
}
