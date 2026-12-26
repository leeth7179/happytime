package com.example.wms.domain.stock;

import com.example.wms.domain.item.Item;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface StockLotRepository extends JpaRepository<StockLot, Long> {
    List<StockLot> findByItemOrderByExpiryDate(Item item);
    Optional<StockLot> findByItemAndExpiryDate(Item item, LocalDate expiryDate);

    @Query("select l from StockLot l join fetch l.item order by l.item.code, l.expiryDate")
    List<StockLot> findAllWithItem();

    /** 만료되지 않은 수량 */
    @Query("select coalesce(sum(l.qty), 0) from StockLot l where l.item = :item and l.expiryDate >= :today")
    BigDecimal usableQty(@Param("item") Item item, @Param("today") LocalDate today);
}
