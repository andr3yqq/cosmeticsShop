package com.andr3yqq.cosmeticsshop.brand;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BrandMapperTest {

    private final BrandMapper brandMapper = Mappers.getMapper(BrandMapper.class);

    @Test
    void toBrand_LeavesIdAndLogoUnset() {
        Brand brand = brandMapper.toBrand(new BrandRequest("Loreal", "desc", 5L));

        assertEquals("Loreal", brand.getName());
        assertNull(brand.getId());
        assertNull(brand.getLogo(), "the service loads the logo from the database");
    }
}
