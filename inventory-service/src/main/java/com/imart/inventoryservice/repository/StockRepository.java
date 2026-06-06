package com.imart.inventoryservice.repository;

import com.imart.inventoryservice.entity.Stock;
import com.imart.inventoryservice.projection.StockAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository
public interface StockRepository extends JpaRepository<Stock, UUID> {

    Optional<Stock> findByDarkStoreIdAndProductId(UUID darkStoreId, String productId);

    // Projection — only quantity + reserved fields, used by cart validation
    Optional<StockAvailability> findStockAvailabilityByProductIdAndDarkStoreId(String productId, UUID darkStoreId);

    // Bulk projection for cart validation across multiple products in one dark store.
    @Query("SELECT s.id AS id, s.quantity AS quantity, s.reserved AS reserved " +
           "FROM Stock s WHERE s.darkStoreId = :darkStoreId AND s.productId IN :productIds")
    List<StockAvailability> findBulkStockAvailabilityByProductIdsAndDarkStoreId(
            @Param("productIds") List<String> productIds,
            @Param("darkStoreId") UUID darkStoreId
    );

    @Modifying
    @Query("UPDATE Stock s SET s.quantity = s.quantity + :qty WHERE s.productId = :productId AND s.darkStoreId = :darkStoreId")
    int addStock(
            @Param("productId") String productId,
            @Param("darkStoreId") UUID darkStoreId,
            @Param("qty") int qty
    );

    // Reserve stock at checkout: increments reserved only if enough available
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Stock s SET s.reserved = s.reserved + :qty " +
           "WHERE s.productId = :productId AND s.darkStoreId = :darkStoreId " +
           "AND (s.quantity - s.reserved) >= :qty")
    int reserveStock(@Param("productId") String productId,
                     @Param("darkStoreId") UUID darkStoreId,
                     @Param("qty") int qty);

    // Commit stock on payment success: deduct quantity AND release reservation
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Stock s SET s.quantity = s.quantity - :qty, s.reserved = s.reserved - :qty " +
           "WHERE s.productId = :productId AND s.darkStoreId = :darkStoreId " +
           "AND s.reserved >= :qty")
    int commitStock(@Param("productId") String productId,
                    @Param("darkStoreId") UUID darkStoreId,
                    @Param("qty") int qty);

    // Release reservation on payment failure / timeout
    @Modifying
    @Query("UPDATE Stock s SET s.reserved = s.reserved - :qty " +
           "WHERE s.productId = :productId AND s.darkStoreId = :darkStoreId " +
           "AND s.reserved >= :qty")
    int releaseStock(@Param("productId") String productId,
                     @Param("darkStoreId") UUID darkStoreId,
                     @Param("qty") int qty);

    // Decrease physical stock (manual adjustment, e.g., damaged goods).
    // Ensures available stock (quantity - reserved) is sufficient before decrementing.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Stock s SET s.quantity = s.quantity - :qty " +
           "WHERE s.productId = :productId AND s.darkStoreId = :darkStoreId " +
           "AND (s.quantity - s.reserved) >= :qty")
    int decreaseStock(@Param("productId") String productId,
                      @Param("darkStoreId") UUID darkStoreId,
                      @Param("qty") int qty);
}
