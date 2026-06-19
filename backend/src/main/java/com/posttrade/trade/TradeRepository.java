package com.posttrade.trade;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TradeRepository extends JpaRepository<Trade, Long> {

    @Query("""
            SELECT t FROM Trade t
            WHERE t.userId = :userId
              AND (:symbol IS NULL OR t.symbol = :symbol)
              AND (:from IS NULL OR t.executedAt >= :from)
              AND (:to IS NULL OR t.executedAt <= :to)
            ORDER BY t.executedAt DESC
            """)
    Page<Trade> findByFilters(
            @Param("userId") Long userId,
            @Param("symbol") String symbol,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);

    List<Trade> findByUserIdOrderByExecutedAtAscIdAsc(Long userId);
}
