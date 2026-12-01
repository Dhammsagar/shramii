package com.shramii.service;

import com.shramii.dto.AgentResponse;
import com.shramii.dto.CreateOrderRequest;
import com.shramii.dto.OrderResponse;
import com.shramii.dto.PageResponse;
import com.shramii.entity.DeliveryOrder;
import com.shramii.entity.OrderStatus;
import com.shramii.entity.Role;
import com.shramii.entity.User;
import com.shramii.exception.ApiException;
import com.shramii.repository.OrderRepository;
import com.shramii.repository.UserRepository;
import com.shramii.security.AuthUser;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    // ---------- customer ----------

    @Transactional
    public OrderResponse create(AuthUser customer, CreateOrderRequest request) {
        User user = userRepository.findById(customer.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User no longer exists"));
        long amountPaise = request.amount().movePointRight(2).longValueExact();
        DeliveryOrder order = new DeliveryOrder(user, request.description().trim(),
                request.pickupAddress().trim(), request.deliveryAddress().trim(), amountPaise);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> customerOrders(AuthUser customer, Pageable pageable) {
        return PageResponse.from(orderRepository.findByCustomerId(customer.id(), pageable).map(OrderResponse::from));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(AuthUser user, Long orderId) {
        DeliveryOrder order = findOrder(orderId);
        checkCanView(user, order);
        return OrderResponse.from(order);
    }

    // ---------- admin ----------

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> allOrders(Pageable pageable) {
        return PageResponse.from(orderRepository.findAll(pageable).map(OrderResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<AgentResponse> agents(Pageable pageable) {
        Set<Long> busyAgentIds = orderRepository.findAgentIdsByStatus(OrderStatus.ASSIGNED);
        return PageResponse.from(userRepository.findByRole(Role.AGENT, pageable)
                .map(a -> new AgentResponse(a.getId(), a.getName(), a.getEmail(), !busyAgentIds.contains(a.getId()))));
    }

    @Transactional
    public OrderResponse assignAgent(Long orderId, Long agentId) {
        DeliveryOrder order = findOrder(orderId);
        User agent = userRepository.findById(agentId)
                .filter(u -> u.getRole() == Role.AGENT)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Agent not found"));
        order.assignTo(agent); // throws IllegalStateException unless status is PAID
        return OrderResponse.from(order);
    }

    // ---------- agent ----------

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> agentOrders(AuthUser agent, Pageable pageable) {
        return PageResponse.from(orderRepository.findByAgentId(agent.id(), pageable).map(OrderResponse::from));
    }

    @Transactional
    public OrderResponse markDelivered(AuthUser agent, Long orderId) {
        DeliveryOrder order = findOrder(orderId);
        if (!order.isAssignedTo(agent.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This order is not assigned to you");
        }
        order.moveTo(OrderStatus.DELIVERED);
        return OrderResponse.from(order);
    }

    // ---------- used by payments and live tracking ----------

    /** Payment flow: order must belong to the customer. */
    @Transactional(readOnly = true)
    public DeliveryOrder getOwnedOrder(AuthUser customer, Long orderId) {
        DeliveryOrder order = findOrder(orderId);
        if (!order.isOwnedBy(customer.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only access your own orders");
        }
        return order;
    }

    /** Agent may share location only for an order assigned to them and still in ASSIGNED status. */
    @Transactional(readOnly = true)
    public void checkAgentCanShare(AuthUser agent, Long orderId) {
        DeliveryOrder order = findOrder(orderId);
        if (agent.role() != Role.AGENT || !order.isAssignedTo(agent.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This order is not assigned to you");
        }
        if (order.getStatus() != OrderStatus.ASSIGNED) {
            throw new ApiException(HttpStatus.CONFLICT, "Order is not out for delivery");
        }
    }

    /** Only the owner customer (or an admin) may track an order. */
    @Transactional(readOnly = true)
    public void checkCanTrack(AuthUser user, Long orderId) {
        DeliveryOrder order = findOrder(orderId);
        boolean allowed = user.role() == Role.ADMIN
                || (user.role() == Role.CUSTOMER && order.isOwnedBy(user.id()));
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot track this order");
        }
    }

    private void checkCanView(AuthUser user, DeliveryOrder order) {
        boolean allowed = switch (user.role()) {
            case ADMIN -> true;
            case CUSTOMER -> order.isOwnedBy(user.id());
            case AGENT -> order.isAssignedTo(user.id());
        };
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot view this order");
        }
    }

    private DeliveryOrder findOrder(Long orderId) {
        return orderRepository.findWithUsersById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
    }
}
