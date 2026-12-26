package com.example.wms.domain.shipment;

import com.example.wms.domain.item.Item;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ShipmentLineRepository extends JpaRepository<ShipmentLine, Long> {
    String RESERVED = "select coalesce(sum(l.qty), 0) from ShipmentLine l where l.item = :item"
            + " and l.shipment.status = com.example.wms.domain.shipment.ShipmentStatus.RESERVED"
            + " and (:skip is null or l.shipment.id <> :skip)";

    /** 예약 수량. skip 은 수정 중인 출고장 */
    @Query(RESERVED)
    BigDecimal reserved(@Param("item") Item item, @Param("skip") Long skip);

    /** 특정 유통기한을 지정한 예약 수량 */
    @Query(RESERVED + " and l.pickDate = :pick")
    BigDecimal reservedOfLot(@Param("item") Item item, @Param("pick") LocalDate pick, @Param("skip") Long skip);
}
