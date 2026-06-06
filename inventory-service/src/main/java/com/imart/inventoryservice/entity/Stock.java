package com.imart.inventoryservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "stock", uniqueConstraints = {
    @UniqueConstraint(name = "uq_stock_product_store", columnNames = {"dark_store_id", "product_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // MongoDB product document ID stored as a VARCHAR(36) UUID string
    @Column(name = "product_id", nullable = false, length = 64)
    private String productId;

    @Column(name = "dark_store_id", nullable = false)
    private UUID darkStoreId;

    @Column(nullable = false)
    @Builder.Default
    private Integer quantity = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer reserved = 0;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
