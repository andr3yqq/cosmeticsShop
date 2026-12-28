package com.andr3yqq.cosmeticsshop.image;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
@RequiredArgsConstructor
@Transactional
public class ImageServiceImpl implements ImageService {

    private final ImageRepository imageRepository;
    private final ImageMapper imageMapper;

    @Override
    public Image createImage(ImageRequest request) {
        Image image = imageMapper.toImage(request);
        return imageRepository.save(image);
    }

    @Override
    public Image updateImage(Long id, ImageRequest request) {
        if (id == null) {
            throw new IllegalArgumentException("Image ID cannot be null for updates");
        }
        Image existingImage = imageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Image not found with id: " + id));

        existingImage.setImageUrl(request.imageUrl());
        existingImage.setName(request.name());
        existingImage.setType(request.type());

        return imageRepository.save(existingImage);
    }

    @Override
    @Transactional(readOnly = true)
    public Image getImageById(Long id) {
        return imageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Image not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Image> getAllImages(Pageable pageable) {
        return imageRepository.findAll(pageable);
    }

    @Override
    public void deleteImage(Long id) {
        Image image = imageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Image not found with id: " + id));
        imageRepository.delete(image);
    }
}
