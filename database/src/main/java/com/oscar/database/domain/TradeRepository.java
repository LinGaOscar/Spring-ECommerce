package com.oscar.database.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TradeRepository extends JpaRepository<Trade, Long> {

    List<Trade> findByOrderNo(String orderNo);

    List<Trade> findByUserId(Long userId);
}
