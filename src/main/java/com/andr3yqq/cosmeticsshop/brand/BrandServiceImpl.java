package com.andr3yqq.cosmeticsshop.brand;

import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.image.Image;
import com.andr3yqq.cosmeticsshop.image.ImageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BrandServiceImpl implements BrandService {

    private final BrandRepository brandRepository;
    private final ImageRepository imageRepository;
    private final BrandMapper brandMapper;

    @Override
    public Brand createBrand(BrandRequest request) {
        if (brandRepository.findByName(request.name()).isPresent()) {
            throw new ConflictException("Brand with name " + request.name() + " already exists");
        }
        Brand brand = brandMapper.toBrand(request);
        if (request.imageId() != null) {
            Image logo = imageRepository.findById(request.imageId())
                    .orElseThrow(() -> new IllegalArgumentException("Image not found with id: " + request.imageId()));
            brand.setLogo(logo);
        } else {
            brand.setLogo(null);
        }
        return brandRepository.save(brand);
    }

    @Override
    public Brand updateBrand(Long id, BrandRequest request) {
        if (id == null) {
            throw new IllegalArgumentException("Brand ID cannot be null for updates");
        }
        Brand existingBrand = brandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Brand not found with id: " + id));

        if (!existingBrand.getName().equals(request.name()) &&
                brandRepository.findByName(request.name()).isPresent()) {
            throw new ConflictException("Brand with name " + request.name() + " already exists");
        }

        existingBrand.setName(request.name());
        existingBrand.setDescription(request.description());

        if (request.imageId() != null) {
            Image logo = imageRepository.findById(request.imageId())
                    .orElseThrow(() -> new IllegalArgumentException("Image not found with id: " + request.imageId()));
            existingBrand.setLogo(logo);
        } else {
            existingBrand.setLogo(null);
        }

        return brandRepository.save(existingBrand);
    }

    @Override
    @Transactional(readOnly = true)
    public Brand getBrandById(Long id) {
        return brandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Brand not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Brand> getAllBrands() {
        return brandRepository.findAll();
    }

    @Override
    public void deleteBrand(Long id) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Brand not found with id: " + id));
        try {
            brandRepository.delete(brand);
            brandRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Brand " + id + " still has products and cannot be deleted.");
        }
    }
}
