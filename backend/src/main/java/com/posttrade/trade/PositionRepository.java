package com.posttrade.trade;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PositionRepository extends JpaRepository<Position, Long> {

    Optional<Position> findByUserIdAndSymbol(Long userId, String symbol);

    List<Position> findByUserId(Long userId);
}
