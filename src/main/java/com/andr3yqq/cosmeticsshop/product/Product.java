package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.brand.Brand;
import com.andr3yqq.cosmeticsshop.common.BaseEntity;
import com.andr3yqq.cosmeticsshop.image.Image;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Formula;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "products")
public class Product extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String sku;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @Column(name="name", nullable = false)
    private String name;

    private String description;

    @Column(name="price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name="last_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal lastPrice;

    @Column(name="available_stock", nullable = false)
    private Long availableStock;

    @Column(name="category", nullable = false)
    @Enumerated(EnumType.STRING)
    private ProductCategory category;

    @Column(name="status", nullable = false)
    @Enumerated(EnumType.STRING)
    private ProductStatus status;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Image> images;

    @ElementCollection
    private List<String> features;

    // Computed by the database on every load; null while the product has no reviews.
    @Formula("(SELECT ROUND(AVG(r.rating), 1) FROM reviews r WHERE r.product_id = id)")
    private BigDecimal averageRating;

    public Product(String sku, Brand brand, String name, String description, BigDecimal price, Long availableStock, ProductStatus status, ProductCategory category) {
        this.sku = sku;
        this.brand = brand;
        this.name = name;
        this.description = description;
        this.price = price;
        this.lastPrice = price;
        this.availableStock = availableStock;
        this.status = status;
        this.category = category;
    }
}
