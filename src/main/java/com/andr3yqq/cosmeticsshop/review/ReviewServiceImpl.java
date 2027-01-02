package com.andr3yqq.cosmeticsshop.review;

import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.order.OrderItemRepository;
import com.andr3yqq.cosmeticsshop.order.OrderStatus;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final String ALREADY_REVIEWED = "You have already reviewed this product.";

    private final ReviewRepository reviewRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public Review createReview(Long authorId, Long productId, CreateReviewRequest request) {
        requireProduct(productId);
        if (!orderItemRepository.existsByOrderUserIdAndProductIdAndOrderStatus(
                authorId, productId, OrderStatus.DELIVERED)) {
            throw new ForbiddenException("Only customers who received this product can review it.");
        }
        if (reviewRepository.existsByProductIdAndAuthorId(productId, authorId)) {
            throw new ConflictException(ALREADY_REVIEWED);
        }

        Review review = new Review();
        review.setAuthor(userRepository.getReferenceById(authorId));
        review.setProduct(productRepository.getReferenceById(productId));
        review.setRating(request.rating());
        review.setComment(request.comment());
        try {
            return reviewRepository.saveAndFlush(review);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException(ALREADY_REVIEWED);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Review> getReviewsByProductId(Long productId, Pageable pageable) {
        requireProduct(productId);
        return reviewRepository.findByProductId(productId, pageable);
    }

    private void requireProduct(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new NotFoundException("Product not found with id: " + productId);
        }
    }
}
