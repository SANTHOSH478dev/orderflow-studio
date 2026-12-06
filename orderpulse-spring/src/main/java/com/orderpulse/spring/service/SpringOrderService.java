package com.orderpulse.spring.service;

import com.orderpulse.spring.model.OrderEntity;
import com.orderpulse.spring.model.OrderStatus;
import com.orderpulse.spring.model.OrderStatusHistoryEntity;
import com.orderpulse.spring.repository.OrderRepository;
import com.orderpulse.spring.repository.OrderStatusHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SpringOrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;

    public SpringOrderService(OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository) {
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional
    public OrderEntity createOrder(String customerName, String productName, int quantity, BigDecimal totalAmount) {
        OrderEntity entity = new OrderEntity();
        entity.setCustomerName(customerName.trim());
        entity.setProductName(productName.trim());
        entity.setQuantity(quantity);
        entity.setTotalAmount(totalAmount);
        entity.setStatus(OrderStatus.CREATED);

        OrderEntity saved = orderRepository.save(entity);
        historyRepository.save(new OrderStatusHistoryEntity(saved.getId(), null, OrderStatus.CREATED));
        return saved;
    }

    public Page<OrderEntity> listOrders(OrderStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page - 1), Math.min(Math.max(1, size), 50),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        if (status != null) {
            return orderRepository.findByStatus(status, pageable);
        }
        return orderRepository.findAll(pageable);
    }

    public OrderEntity getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id));
    }

    public List<OrderStatusHistoryEntity> getHistory(Long id) {
        getOrder(id);
        return historyRepository.findByOrderIdOrderByChangedAtAscIdAsc(id);
    }

    @Transactional
    public OrderEntity updateDetails(Long id, String customerName, String productName, int quantity, BigDecimal totalAmount) {
        OrderEntity existing = getOrder(id);
        if (existing.getStatus() != OrderStatus.CREATED && existing.getStatus() != OrderStatus.PROCESSING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order details can only be edited when status is CREATED or PROCESSING.");
        }
        existing.setCustomerName(customerName.trim());
        existing.setProductName(productName.trim());
        existing.setQuantity(quantity);
        existing.setTotalAmount(totalAmount);
        return orderRepository.save(existing);
    }

    @Transactional
    public OrderEntity updateStatus(Long id, OrderStatus targetStatus) {
        OrderEntity existing = getOrder(id);
        OrderStatus current = existing.getStatus();
        if (!current.canTransitionTo(targetStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Invalid status transition from " + current + " to " + targetStatus);
        }
        existing.setStatus(targetStatus);
        OrderEntity saved = orderRepository.save(existing);
        historyRepository.save(new OrderStatusHistoryEntity(id, current, targetStatus));
        return saved;
    }
}
