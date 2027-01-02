package com.andr3yqq.cosmeticsshop.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReviewService {
    Review createReview(Long authorId, Long productId, CreateReviewRequest request);
    Page<Review> getReviewsByProductId(Long productId, Pageable pageable);
}
