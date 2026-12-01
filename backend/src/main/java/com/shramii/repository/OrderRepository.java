package com.shramii.repository;

import com.shramii.entity.DeliveryOrder;
import com.shramii.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;

/**
 * @EntityGraph loads customer and agent in the SAME query (LEFT JOIN),
 * which avoids the N+1 query problem when mapping orders to DTOs.
 */
public interface OrderRepository extends JpaRepository<DeliveryOrder, Long> {

    @Override
    @EntityGraph(attributePaths = {"customer", "agent"})
    Page<DeliveryOrder> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "agent"})
    Page<DeliveryOrder> findByCustomerId(Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "agent"})
    Page<DeliveryOrder> findByAgentId(Long agentId, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "agent"})
    Optional<DeliveryOrder> findWithUsersById(Long id);

    @Query("select distinct o.agent.id from DeliveryOrder o where o.status = :status and o.agent is not null")
    Set<Long> findAgentIdsByStatus(@Param("status") OrderStatus status);
}
