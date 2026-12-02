package com.danielmontero.inventory.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

	// @EntityGraph loads each order's customer in the same query, avoiding one extra query per order (N+1).
	@Override
	@EntityGraph(attributePaths = "customer")
	Page<Order> findAll(Pageable pageable);

	@EntityGraph(attributePaths = "customer")
	Page<Order> findByStatus(OrderStatus status, Pageable pageable);

	@EntityGraph(attributePaths = "customer")
	Page<Order> findByCustomerId(Long customerId, Pageable pageable);

}
