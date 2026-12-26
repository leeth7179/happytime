package com.example.wms.domain.item;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, Long> {
    boolean existsByCode(String code);
    boolean existsByNameAndDeletedFalse(String name);
    Optional<Item> findByCode(String code);
    List<Item> findByDeletedFalseOrderByCode();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.code = :code")
    Optional<Item> lockByCode(@Param("code") String code);

    /** 여러 품목은 id 순서로 잠가 교착을 피한다 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.id in :ids order by i.id")
    List<Item> lockAllByIds(@Param("ids") Collection<Long> ids);
}
