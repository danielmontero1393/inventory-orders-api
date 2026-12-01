package com.danielmontero.inventory.order;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

	List<Order> findByCustomerId(Long customerId);

	List<Order> findByStatus(OrderStatus status);

}
