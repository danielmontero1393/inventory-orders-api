package com.danielmontero.inventory.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danielmontero.inventory.common.ConflictException;
import com.danielmontero.inventory.common.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class ProductService {

	private final ProductRepository products;

	public ProductService(ProductRepository products) {
		this.products = products;
	}

	public Page<ProductResponse> findAll(Pageable pageable) {
		return products.findAll(pageable).map(ProductResponse::from);
	}

	public ProductResponse findById(Long id) {
		return ProductResponse.from(getProduct(id));
	}

	@Transactional
	public ProductResponse create(CreateProductRequest request) {
		if (products.existsBySku(request.sku())) {
			throw new ConflictException("A product with SKU %s already exists".formatted(request.sku()));
		}
		Product product = new Product(request.sku(), request.name(), request.description(), request.price(),
				request.stockQuantity());
		return ProductResponse.from(products.save(product));
	}

	@Transactional
	public ProductResponse update(Long id, UpdateProductRequest request) {
		Product product = getProduct(id);
		product.setName(request.name());
		product.setDescription(request.description());
		product.setPrice(request.price());
		product.setStockQuantity(request.stockQuantity());
		// Flush now so the response carries the new updatedAt value.
		return ProductResponse.from(products.saveAndFlush(product));
	}

	@Transactional
	public void delete(Long id) {
		Product product = getProduct(id);
		products.delete(product);
		// Flush now so a foreign-key violation (data that orders still reference) is raised inside this method.
		products.flush();
	}

	private Product getProduct(Long id) {
		return products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id));
	}

}
