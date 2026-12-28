package com.andr3yqq.cosmeticsshop.brand;

import java.util.List;

public interface BrandService {
    Brand createBrand(BrandRequest request);
    Brand updateBrand(Long id, BrandRequest request);
    Brand getBrandById(Long id);
    List<Brand> getAllBrands();
    void deleteBrand(Long id);
}
