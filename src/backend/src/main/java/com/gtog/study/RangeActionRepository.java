package com.gtog.study;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RangeActionRepository extends JpaRepository<RangeAction, Long> {

    List<RangeAction> findByRangeIdOrderByHandIdAscIdAsc(Long rangeId);

    List<RangeAction> findByRangeIdAndHandId(Long rangeId, Integer handId);

    /** Bulk delete, executed immediately so the new rows of the same hand can be inserted afterwards. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from RangeAction a where a.rangeId = :rangeId and a.handId = :handId")
    void deleteHandActions(@Param("rangeId") Long rangeId, @Param("handId") Integer handId);
}
