package com.eggcost.repository;

import com.eggcost.entity.Farm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FarmRepository extends JpaRepository<Farm, Long> {

    @Query("SELECT f FROM Farm f WHERE f.chickenCount >= :minCount AND f.chickenCount < :maxCount")
    List<Farm> findByChickenCountBetween(@Param("minCount") Integer minCount, @Param("maxCount") Integer maxCount);

    @Query("SELECT f FROM Farm f WHERE f.id <> :excludeId AND f.chickenCount >= :minCount AND f.chickenCount < :maxCount")
    List<Farm> findByChickenCountBetweenExcludeId(
            @Param("minCount") Integer minCount,
            @Param("maxCount") Integer maxCount,
            @Param("excludeId") Long excludeId
    );
}
