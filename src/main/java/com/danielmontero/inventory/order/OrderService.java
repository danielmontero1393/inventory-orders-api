package com.danielmontero.inventory.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danielmontero.inventory.common.ResourceNotFoundException;
import com.danielmontero.inventory.customer.Customer;
import com.danielmontero.inventory.customer.CustomerRepository;
import com.danielmontero.inventory.product.Product;
import com.danielmontero.inventory.product.ProductRepository;

@Service
@Transactional(readOnly = true)
public class OrderService {

	private final OrderRepository orders;

	private final CustomerRepository customers;

	private final ProductRepository products;

	public OrderService(OrderRepository orders, CustomerRepository customers, ProductRepository products) {
		this.orders = orders;
		this.customers = customers;
		this.products = products;
	}

	public Page<OrderSummaryResponse> findAll(OrderStatus status, Pageable pageable) {
		Page<Order> page = (status != null) ? orders.findByStatus(status, pageable) : orders.findAll(pageable);
		return page.map(OrderSummaryResponse::from);
	}

	public Page<OrderSummaryResponse> findByCustomer(Long customerId, Pageable pageable) {
		if (!customers.existsById(customerId)) {
			throw new ResourceNotFoundException("Customer", customerId);
		}
		return orders.findByCustomerId(customerId, pageable).map(OrderSummaryResponse::from);
	}

	public OrderResponse findById(Long id) {
		return OrderResponse.from(getOrder(id));
	}

	/**
	 * Creates an order and takes its items out of stock.
	 * Everything happens in one transaction: if any product lacks stock, nothing is saved.
	 */
	@Transactional
	public OrderResponse create(CreateOrderRequest request) {
		Customer customer = customers.findById(request.customerId())
				.orElseThrow(() -> new ResourceNotFoundException("Customer", request.customerId()));

		Order order = new Order(customer);
		for (CreateOrderRequest.Item line : request.items()) {
			Product product = products.findById(line.productId())
					.orElseThrow(() -> new ResourceNotFoundException("Product", line.productId()));
			product.decreaseStock(line.quantity());
			order.addItem(product, line.quantity());
		}
		return OrderResponse.from(orders.save(order));
	}

	/**
	 * Changes the order status. Cancelling an order returns its items to stock.
	 */
	@Transactional
	public OrderResponse updateStatus(Long id, OrderStatus target) {
		Order order = getOrder(id);
		order.changeStatus(target);
		if (target == OrderStatus.CANCELLED) {
			order.getItems().forEach(item -> item.getProduct().increaseStock(item.getQuantity()));
		}
		return OrderResponse.from(order);
	}

	private Order getOrder(Long id) {
		return orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order", id));
	}

}
