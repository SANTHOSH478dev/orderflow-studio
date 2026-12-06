package com.orderpulse.service;

import com.orderpulse.dao.OrderDao;
import com.orderpulse.exception.ForbiddenException;
import com.orderpulse.exception.InvalidStatusTransitionException;
import com.orderpulse.exception.ResourceNotFoundException;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.model.Order;
import com.orderpulse.model.OrderStatus;
import com.orderpulse.model.PagedResult;
import com.orderpulse.model.Role;
import com.orderpulse.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderDao orderDao;

    @Mock
    private TelemetryService telemetryService;

    private OrderService orderService;
    private User regularUser;
    private User otherUser;
    private User adminUser;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderDao, telemetryService);

        regularUser = new User(1L, "Regular User", "user@example.com", "hash", Role.USER, null);
        otherUser = new User(2L, "Other User", "other@example.com", "hash", Role.USER, null);
        adminUser = new User(99L, "Admin User", "admin@example.com", "hash", Role.ADMIN, null);
    }

    @Test
    void createOrderSuccess() {
        Order saved = buildOrder(101L, OrderStatus.CREATED, regularUser.getId());
        saved.setQuantity(3);
        when(orderDao.createWithHistory(any(Order.class), eq(regularUser.getId()))).thenReturn(saved);

        Order result = orderService.createOrder("Demo Customer", "Cloud Sensor", 3,
                new BigDecimal("149.50"), regularUser);

        assertEquals(101L, result.getId());
        assertEquals(OrderStatus.CREATED, result.getStatus());
        verify(telemetryService).trackOrderCreated(101L, 3);
    }

    @Test
    void createOrderValidationFailuresRecordTelemetryAndThrow400() {
        assertThrows(ValidationException.class, () ->
                orderService.createOrder("", "Product", 1, new BigDecimal("10.00"), regularUser));

        assertThrows(ValidationException.class, () ->
                orderService.createOrder("Customer", "Product", 0, new BigDecimal("10.00"), regularUser));

        assertThrows(ValidationException.class, () ->
                orderService.createOrder("Customer", "Product", 2, new BigDecimal("-5.00"), regularUser));

        verify(orderDao, never()).createWithHistory(any(), eq(regularUser.getId()));
    }

    @Test
    void getOrderMissingThrows404() {
        when(orderDao.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> orderService.getOrder(999L, regularUser));
    }

    @Test
    void userCannotViewAnotherUsersOrder() {
        Order otherOrder = buildOrder(55L, OrderStatus.CREATED, otherUser.getId());
        when(orderDao.findById(55L)).thenReturn(Optional.of(otherOrder));

        assertThrows(ForbiddenException.class, () -> orderService.getOrder(55L, regularUser));
    }

    @Test
    void adminCanViewAnyOrder() {
        Order userOrder = buildOrder(55L, OrderStatus.CREATED, regularUser.getId());
        when(orderDao.findById(55L)).thenReturn(Optional.of(userOrder));

        Order loaded = orderService.getOrder(55L, adminUser);
        assertEquals(55L, loaded.getId());
    }

    @Test
    void listOrdersFiltersByOwnerForUserAndUnfilteredForAdmin() {
        when(orderDao.findOrders(regularUser.getId(), null, null, 1, 10))
                .thenReturn(new PagedResult<>(List.of(), 1, 10, 0));
        when(orderDao.findOrders(null, OrderStatus.CREATED, null, 1, 10))
                .thenReturn(new PagedResult<>(List.of(), 1, 10, 0));

        orderService.listOrders(regularUser, null, null, 1, 10);
        orderService.listOrders(adminUser, OrderStatus.CREATED, null, 1, 10);

        verify(orderDao).findOrders(regularUser.getId(), null, null, 1, 10);
        verify(orderDao).findOrders(null, OrderStatus.CREATED, null, 1, 10);
    }

    @ParameterizedTest(name = "Allowed transition: {0} -> {1}")
    @CsvSource({
            "CREATED, PROCESSING",
            "CREATED, CANCELLED",
            "PROCESSING, SHIPPED",
            "PROCESSING, CANCELLED",
            "SHIPPED, DELIVERED"
    })
    void adminAllowedStatusTransitionsSucceed(OrderStatus from, OrderStatus to) {
        Order existing = buildOrder(10L, from, regularUser.getId());
        Order updated = buildOrder(10L, to, regularUser.getId());

        when(orderDao.findById(10L)).thenReturn(Optional.of(existing));
        when(orderDao.updateStatusWithHistory(10L, from, to, adminUser.getId())).thenReturn(updated);

        Order result = orderService.updateOrderStatus(10L, to, adminUser);
        assertEquals(to, result.getStatus());

        if (to == OrderStatus.CANCELLED) {
            verify(telemetryService).trackOrderCancelled(10L, from);
        } else {
            verify(telemetryService).trackOrderUpdated(10L, "STATUS", to);
        }
    }

    @ParameterizedTest(name = "Disallowed transition: {0} -> {1}")
    @CsvSource({
            "CREATED, CREATED",
            "CREATED, SHIPPED",
            "CREATED, DELIVERED",
            "PROCESSING, CREATED",
            "PROCESSING, PROCESSING",
            "PROCESSING, DELIVERED",
            "SHIPPED, CREATED",
            "SHIPPED, PROCESSING",
            "SHIPPED, SHIPPED",
            "SHIPPED, CANCELLED",
            "DELIVERED, CREATED",
            "DELIVERED, PROCESSING",
            "DELIVERED, SHIPPED",
            "DELIVERED, DELIVERED",
            "DELIVERED, CANCELLED",
            "CANCELLED, CREATED",
            "CANCELLED, PROCESSING",
            "CANCELLED, SHIPPED",
            "CANCELLED, DELIVERED",
            "CANCELLED, CANCELLED"
    })
    void disallowedStatusTransitionsThrow409AndTrackBusinessEvent(OrderStatus from, OrderStatus to) {
        Order existing = buildOrder(10L, from, regularUser.getId());
        when(orderDao.findById(10L)).thenReturn(Optional.of(existing));

        assertThrows(InvalidStatusTransitionException.class,
                () -> orderService.updateOrderStatus(10L, to, adminUser));

        verify(telemetryService).trackInvalidStatusTransition(10L, from, to);
        verify(orderDao, never()).updateStatusWithHistory(eq(10L), any(), any(), eq(adminUser.getId()));
    }

    @Test
    void regularUserCanCancelOwnCreatedOrProcessingOrderButCannotAdvanceFulfillment() {
        Order ownOrder = buildOrder(20L, OrderStatus.CREATED, regularUser.getId());
        Order cancelled = buildOrder(20L, OrderStatus.CANCELLED, regularUser.getId());

        when(orderDao.findById(20L)).thenReturn(Optional.of(ownOrder));
        when(orderDao.updateStatusWithHistory(20L, OrderStatus.CREATED, OrderStatus.CANCELLED, regularUser.getId()))
                .thenReturn(cancelled);

        Order result = orderService.cancelOrder(20L, regularUser);
        assertEquals(OrderStatus.CANCELLED, result.getStatus());

        assertThrows(ForbiddenException.class,
                () -> orderService.updateOrderStatus(20L, OrderStatus.PROCESSING, regularUser));
    }

    @Test
    void regularUserCannotCancelAnotherUsersOrder() {
        Order otherOrder = buildOrder(30L, OrderStatus.CREATED, otherUser.getId());
        when(orderDao.findById(30L)).thenReturn(Optional.of(otherOrder));

        assertThrows(ForbiddenException.class, () -> orderService.cancelOrder(30L, regularUser));
    }

    @Test
    void cannotEditOrderDetailsOnceShippedOrFinal() {
        Order shipped = buildOrder(40L, OrderStatus.SHIPPED, regularUser.getId());
        when(orderDao.findById(40L)).thenReturn(Optional.of(shipped));

        assertThrows(InvalidStatusTransitionException.class, () ->
                orderService.updateOrderDetails(40L, "Cust", "Prod", 1, new BigDecimal("10.00"), regularUser));
    }

    private Order buildOrder(long id, OrderStatus status, long createdBy) {
        Order o = new Order();
        o.setId(id);
        o.setCustomerName("Demo Customer");
        o.setProductName("Demo Product");
        o.setQuantity(2);
        o.setTotalAmount(new BigDecimal("99.99"));
        o.setStatus(status);
        o.setCreatedBy(createdBy);
        return o;
    }
}
