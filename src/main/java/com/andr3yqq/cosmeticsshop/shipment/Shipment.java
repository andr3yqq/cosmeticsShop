package com.andr3yqq.cosmeticsshop.shipment;

import com.andr3yqq.cosmeticsshop.common.BaseEntity;
import com.andr3yqq.cosmeticsshop.order.Order;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "shipments")
public class Shipment extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;
    private String address;
    private String trackingNumber;
    @Column(name = "shipping_provider", nullable = false)
    private String shippingProvider;
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private ShipmentStatus status;
    @Column(precision = 12, scale = 2)
    private BigDecimal shippingCost;
}
