package com.example.wms.domain.bom;

import com.example.wms.domain.item.Item;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface BomRepository extends JpaRepository<Bom, Long> {
    Optional<Bom> findByParentAndActiveTrue(Item parent);
    List<Bom> findByActiveTrue();
    List<Bom> findByParent(Item parent);
    int countByParent(Item parent);

    @Query("select count(b) > 0 from Bom b left join b.lines l where b.parent.id = :id or l.child.id = :id")
    boolean existsUsing(@Param("id") Long itemId);

    @Query("select count(l) > 0 from BomLine l where l.bom.active = true and l.child.id = :id")
    boolean existsActiveWithChild(@Param("id") Long itemId);
}
