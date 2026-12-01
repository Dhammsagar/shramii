package com.shramii.service;

import com.shramii.dto.OrderResponse;
import com.shramii.entity.DeliveryOrder;
import com.shramii.entity.OrderStatus;
import com.shramii.entity.Role;
import com.shramii.entity.User;
import com.shramii.exception.ApiException;
import com.shramii.repository.OrderRepository;
import com.shramii.repository.UserRepository;
import com.shramii.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** Unit tests for the order status flow CREATED -> PAID -> ASSIGNED -> DELIVERED. */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository orderRepository;
    @Mock UserRepository userRepository;
    @InjectMocks OrderService orderService;

    private User customer;
    private User agent;
    private DeliveryOrder order;

    @BeforeEach
    void setUp() {
        customer = new User("Asha", "asha@test.com", "hash", Role.CUSTOMER);
        customer.setId(1L);
        agent = new User("Ravi", "ravi@test.com", "hash", Role.AGENT);
        agent.setId(2L);
        order = new DeliveryOrder(customer, "Books", "A", "B", 25000);
        order.setId(10L);
        when(orderRepository.findWithUsersById(10L)).thenReturn(Optional.of(order));
    }

    @Test
    void adminCanAssignPaidOrder() {
        order.moveTo(OrderStatus.PAID);
        when(userRepository.findById(2L)).thenReturn(Optional.of(agent));

        OrderResponse response = orderService.assignAgent(10L, 2L);

        assertThat(response.status()).isEqualTo(OrderStatus.ASSIGNED);
        assertThat(response.agentId()).isEqualTo(2L);
    }

    @Test
    void cannotAssignUnpaidOrder() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(agent));

        assertThatThrownBy(() -> orderService.assignAgent(10L, 2L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CREATED to ASSIGNED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void assignedAgentCanMarkDelivered() {
        order.moveTo(OrderStatus.PAID);
        order.assignTo(agent);

        OrderResponse response = orderService.markDelivered(new AuthUser(2L, "ravi@test.com", Role.AGENT), 10L);

        assertThat(response.status()).isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void otherAgentCannotMarkDelivered() {
        order.moveTo(OrderStatus.PAID);
        order.assignTo(agent);

        assertThatThrownBy(() -> orderService.markDelivered(new AuthUser(99L, "x@test.com", Role.AGENT), 10L))
                .isInstanceOf(ApiException.class)
                .hasMessage("This order is not assigned to you");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    }
}
