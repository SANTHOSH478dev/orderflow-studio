package com.orderpulse.spring.repository;

import com.orderpulse.spring.model.OrderStatusHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistoryEntity, Long> {
    List<OrderStatusHistoryEntity> findByOrderIdOrderByChangedAtAscIdAsc(Long orderId);
}
