package com.gtog.study;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RangeRepository extends JpaRepository<Range, Long> {

    List<Range> findAllByOrderBySortOrderAsc();

    List<Range> findByHeroPositionIdOrderBySortOrderAsc(Long heroPositionId);
}
