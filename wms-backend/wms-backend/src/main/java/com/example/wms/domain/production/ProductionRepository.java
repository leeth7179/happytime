package com.example.wms.domain.production;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ProductionRepository extends JpaRepository<Production, Long> {
    List<Production> findAllByOrderByIdDesc();

    /** 동시에 두 번 취소되는 것을 막는다 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Production p where p.id = :id")
    Optional<Production> lockById(@Param("id") Long id);
}
