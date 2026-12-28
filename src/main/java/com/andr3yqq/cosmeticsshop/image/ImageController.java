package com.andr3yqq.cosmeticsshop.image;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageService imageService;
    private final ImageMapper imageMapper;

    @GetMapping
    public ResponseEntity<Page<ImageResponse>> getAllImages(Pageable pageable) {
        Page<ImageResponse> images = imageService.getAllImages(pageable)
                .map(imageMapper::toImageResponse);
        return ResponseEntity.ok(images);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ImageResponse> getImageById(@PathVariable Long id) {
        Image image = imageService.getImageById(id);
        return ResponseEntity.ok(imageMapper.toImageResponse(image));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ImageResponse> createImage(@Valid @RequestBody ImageRequest request) {
        Image savedImage = imageService.createImage(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(imageMapper.toImageResponse(savedImage));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ImageResponse> updateImage(@PathVariable Long id, @Valid @RequestBody ImageRequest request) {
        Image updatedImage = imageService.updateImage(id, request);
        return ResponseEntity.ok(imageMapper.toImageResponse(updatedImage));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteImage(@PathVariable Long id) {
        imageService.deleteImage(id);
        return ResponseEntity.noContent().build();
    }
}
