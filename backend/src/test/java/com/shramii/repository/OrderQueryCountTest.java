package com.shramii.repository;

import com.shramii.entity.DeliveryOrder;
import com.shramii.entity.Role;
import com.shramii.entity.User;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MEASUREMENT for OPTIMIZATION.md: number of SQL statements needed to load
 * 10 orders and read each order's customer name.
 */
@DataJpaTest
class OrderQueryCountTest {

    @Autowired EntityManager em;
    @Autowired OrderRepository orderRepository;

    private Statistics stats;

    @BeforeEach
    void setUp() {
        for (int i = 0; i < 10; i++) { // 10 different customers -> worst case for N+1
            User customer = new User("Customer " + i, "c" + i + "@test.com", "hash", Role.CUSTOMER);
            em.persist(customer);
            em.persist(new DeliveryOrder(customer, "Item " + i, "A", "B", 10000));
        }
        em.flush();
        em.clear(); // empty persistence context, like a fresh HTTP request
        stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.clear();
    }

    @Test
    void beforeOptimization_plainQueryCausesNPlusOne() {
        List<DeliveryOrder> orders = em.createQuery("select o from DeliveryOrder o", DeliveryOrder.class)
                .setMaxResults(10).getResultList();
        orders.forEach(o -> o.getCustomer().getName()); // each access triggers a lazy SELECT

        long statements = stats.getPrepareStatementCount();
        System.out.println("[MEASUREMENT] BEFORE (no fetch plan): SQL statements = " + statements);
        assertThat(statements).isGreaterThanOrEqualTo(11); // 1 for orders + 10 for customers
    }

    @Test
    void afterOptimization_entityGraphUsesJoin() {
        orderRepository.findAll(PageRequest.of(0, 10))
                .forEach(o -> o.getCustomer().getName()); // already loaded, no extra SELECT

        long statements = stats.getPrepareStatementCount();
        System.out.println("[MEASUREMENT] AFTER (@EntityGraph): SQL statements = " + statements);
        assertThat(statements).isLessThanOrEqualTo(2); // 1 select with JOIN (+1 count query if needed)
    }
}
