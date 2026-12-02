package com.danielmontero.inventory.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.danielmontero.inventory.common.ConflictException;
import com.danielmontero.inventory.customer.Customer;
import com.danielmontero.inventory.product.Product;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

// "order" is a reserved word in SQL, so the table is named "orders".
@Entity
@Table(name = "orders")
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id", nullable = false)
	private Customer customer;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderStatus status = OrderStatus.PENDING;

	@Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal totalAmount = BigDecimal.ZERO;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	// Items live and die with their order: saving or deleting the order does the same to its items.
	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<OrderItem> items = new ArrayList<>();

	protected Order() {
		// Required by JPA.
	}

	public Order(Customer customer) {
		this.customer = customer;
	}

	@PrePersist
	void onCreate() {
		this.createdAt = Instant.now();
	}

	/**
	 * Adds a line to the order at the product's current price and updates the total.
	 */
	public OrderItem addItem(Product product, int quantity) {
		OrderItem item = new OrderItem(this, product, quantity, product.getPrice());
		this.items.add(item);
		this.totalAmount = this.totalAmount.add(item.getSubtotal());
		return item;
	}

	public Long getId() {
		return id;
	}

	public Customer getCustomer() {
		return customer;
	}

	public OrderStatus getStatus() {
		return status;
	}

	/**
	 * Moves the order to a new status, rejecting moves the business does not allow.
	 */
	public void changeStatus(OrderStatus target) {
		if (!this.status.canTransitionTo(target)) {
			throw new ConflictException(
					"Order %d cannot change from %s to %s".formatted(this.id, this.status, target));
		}
		this.status = target;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public List<OrderItem> getItems() {
		return Collections.unmodifiableList(items);
	}

}
