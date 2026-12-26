package com.example.wms.domain.wip;

import com.example.wms.domain.item.Item;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface WipLotRepository extends JpaRepository<WipLot, Long> {
    boolean existsByItem(Item item);
    Optional<WipLot> findByItemAndExpiryDate(Item item, LocalDate expiryDate);

    @Query("select w from WipLot w join fetch w.item order by w.item.code, w.expiryDate")
    List<WipLot> findAllWithItem();
}
