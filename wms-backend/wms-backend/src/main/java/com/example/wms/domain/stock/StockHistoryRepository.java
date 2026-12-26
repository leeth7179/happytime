package com.example.wms.domain.stock;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface StockHistoryRepository extends JpaRepository<StockHistory, Long> {
    String WHERE = " where (:code is null or i.code = :code) and (:type is null or h.type = :type)"
            + " and h.createdAt >= :from and h.createdAt < :to";

    @Query(value = "select h from StockHistory h join fetch h.item i" + WHERE + " order by h.id desc",
           countQuery = "select count(h) from StockHistory h join h.item i" + WHERE)
    Page<StockHistory> search(@Param("code") String code, @Param("type") MovementType type,
                              @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query("select h from StockHistory h join fetch h.item i" + WHERE + " order by h.id desc")
    List<StockHistory> searchAll(@Param("code") String code, @Param("type") MovementType type,
                                 @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** 이력에 실제로 있는 유형만 */
    @Query("select distinct h.type from StockHistory h")
    List<MovementType> usedTypes();
}
