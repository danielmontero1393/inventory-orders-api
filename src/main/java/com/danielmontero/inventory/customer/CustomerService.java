package com.danielmontero.inventory.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danielmontero.inventory.common.ConflictException;
import com.danielmontero.inventory.common.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class CustomerService {

	private final CustomerRepository customers;

	public CustomerService(CustomerRepository customers) {
		this.customers = customers;
	}

	public Page<CustomerResponse> findAll(Pageable pageable) {
		return customers.findAll(pageable).map(CustomerResponse::from);
	}

	public CustomerResponse findById(Long id) {
		return CustomerResponse.from(getCustomer(id));
	}

	@Transactional
	public CustomerResponse create(CustomerRequest request) {
		if (customers.existsByEmail(request.email())) {
			throw new ConflictException("A customer with email %s already exists".formatted(request.email()));
		}
		return CustomerResponse.from(customers.save(new Customer(request.name(), request.email())));
	}

	@Transactional
	public CustomerResponse update(Long id, CustomerRequest request) {
		Customer customer = getCustomer(id);
		boolean emailChanged = !customer.getEmail().equals(request.email());
		if (emailChanged && customers.existsByEmail(request.email())) {
			throw new ConflictException("A customer with email %s already exists".formatted(request.email()));
		}
		customer.setName(request.name());
		customer.setEmail(request.email());
		return CustomerResponse.from(customer);
	}

	@Transactional
	public void delete(Long id) {
		Customer customer = getCustomer(id);
		customers.delete(customer);
		// Flush now so a foreign-key violation (data that orders still reference) is raised inside this method.
		customers.flush();
	}

	private Customer getCustomer(Long id) {
		return customers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id));
	}

}
