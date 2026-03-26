package com.example.chinz.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Product Management", description = "APIs for managing products and inventory")
public class ProductController {

	private final Map<String, Product> products = new HashMap<>();

	public ProductController() {
		// Initialize with sample products
		products.put("1", new Product("1", "Laptop", "High-performance laptop", new BigDecimal("999.99"), 50, "AVAILABLE"));
		products.put("2", new Product("2", "Mouse", "Wireless mouse", new BigDecimal("29.99"), 200, "AVAILABLE"));
		products.put("3", new Product("3", "Keyboard", "Mechanical keyboard", new BigDecimal("79.99"), 100, "AVAILABLE"));
	}

	@GetMapping
	@Operation(
		summary = "Get all products",
		description = "Retrieve a list of all products in the catalog"
	)
	@ApiResponse(
		responseCode = "200",
		description = "List of products retrieved successfully"
	)
	public ResponseEntity<List<Product>> getAllProducts() {
		return ResponseEntity.ok(new ArrayList<>(products.values()));
	}

	@GetMapping("/{id}")
	@Operation(
		summary = "Get product by ID",
		description = "Retrieve a specific product details by their ID"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Product found"),
		@ApiResponse(responseCode = "404", description = "Product not found")
	})
	public ResponseEntity<Product> getProductById(
		@Parameter(description = "Product ID", example = "1")
		@PathVariable String id
	) {
		Product product = products.get(id);
		if (product != null) {
			return ResponseEntity.ok(product);
		}
		return ResponseEntity.notFound().build();
	}

	@PostMapping
	@Operation(
		summary = "Create a new product",
		description = "Add a new product to the catalog"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Product created successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid product data")
	})
	public ResponseEntity<Product> createProduct(
		@io.swagger.v3.oas.annotations.parameters.RequestBody(
			description = "Product object to create"
		)
		@RequestBody Product product
	) {
		String id = UUID.randomUUID().toString();
		product.setId(id);
		product.setCreatedAt(LocalDateTime.now());
		products.put(id, product);
		return ResponseEntity.status(HttpStatus.CREATED).body(product);
	}

	@PutMapping("/{id}")
	@Operation(
		summary = "Update an existing product",
		description = "Update product details by their ID"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Product updated successfully"),
		@ApiResponse(responseCode = "404", description = "Product not found"),
		@ApiResponse(responseCode = "400", description = "Invalid product data")
	})
	public ResponseEntity<Product> updateProduct(
		@Parameter(description = "Product ID", example = "1")
		@PathVariable String id,
		@io.swagger.v3.oas.annotations.parameters.RequestBody(
			description = "Updated product object"
		)
		@RequestBody Product product
	) {
		if (!products.containsKey(id)) {
			return ResponseEntity.notFound().build();
		}
		product.setId(id);
		product.setUpdatedAt(LocalDateTime.now());
		products.put(id, product);
		return ResponseEntity.ok(product);
	}

	@DeleteMapping("/{id}")
	@Operation(
		summary = "Delete a product",
		description = "Remove a product from the catalog"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "204", description = "Product deleted successfully"),
		@ApiResponse(responseCode = "404", description = "Product not found")
	})
	public ResponseEntity<Void> deleteProduct(
		@Parameter(description = "Product ID", example = "1")
		@PathVariable String id
	) {
		if (products.remove(id) != null) {
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.notFound().build();
	}

	@PatchMapping("/{id}/stock")
	@Operation(
		summary = "Update product stock",
		description = "Adjust the stock quantity for a product"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Stock updated successfully"),
		@ApiResponse(responseCode = "404", description = "Product not found")
	})
	public ResponseEntity<Product> updateStock(
		@Parameter(description = "Product ID", example = "1")
		@PathVariable String id,
		@Parameter(description = "New stock quantity", example = "100")
		@RequestParam Integer quantity
	) {
		Product product = products.get(id);
		if (product == null) {
			return ResponseEntity.notFound().build();
		}
		product.setQuantityInStock(quantity);
		product.setUpdatedAt(LocalDateTime.now());
		return ResponseEntity.ok(product);
	}

	@GetMapping("/search")
	@Operation(
		summary = "Search products by name",
		description = "Search for products by name (case-insensitive)"
	)
	@ApiResponse(responseCode = "200", description = "Search results")
	public ResponseEntity<List<Product>> searchByName(
		@Parameter(description = "Product name to search for", example = "Laptop")
		@RequestParam String name
	) {
		List<Product> results = products.values().stream()
			.filter(p -> p.getName().toLowerCase().contains(name.toLowerCase()))
			.toList();
		return ResponseEntity.ok(results);
	}

	@GetMapping("/status/{status}")
	@Operation(
		summary = "Filter products by status",
		description = "Get all products with a specific availability status"
	)
	@ApiResponse(responseCode = "200", description = "Products with matching status")
	public ResponseEntity<List<Product>> filterByStatus(
		@Parameter(description = "Product status (AVAILABLE, OUT_OF_STOCK, DISCONTINUED)", example = "AVAILABLE")
		@PathVariable String status
	) {
		List<Product> results = products.values().stream()
			.filter(p -> p.getStatus().equalsIgnoreCase(status))
			.toList();
		return ResponseEntity.ok(results);
	}

	// DTO
	public static class Product {
		@Schema(description = "Unique product identifier", example = "1")
		private String id;

		@Schema(description = "Product name", example = "Laptop")
		private String name;

		@Schema(description = "Product description", example = "High-performance laptop")
		private String description;

		@Schema(description = "Product price", example = "999.99")
		private BigDecimal price;

		@Schema(description = "Quantity in stock", example = "50")
		private Integer quantityInStock;

		@Schema(description = "Product status (AVAILABLE, OUT_OF_STOCK, DISCONTINUED)", example = "AVAILABLE")
		private String status;

		@Schema(description = "Product creation timestamp")
		private LocalDateTime createdAt = LocalDateTime.now();

		@Schema(description = "Last update timestamp")
		private LocalDateTime updatedAt;

		public Product() {}

		public Product(String id, String name, String description, BigDecimal price, Integer quantityInStock, String status) {
			this.id = id;
			this.name = name;
			this.description = description;
			this.price = price;
			this.quantityInStock = quantityInStock;
			this.status = status;
			this.createdAt = LocalDateTime.now();
		}

		// Getters and Setters
		public String getId() { return id; }
		public void setId(String id) { this.id = id; }

		public String getName() { return name; }
		public void setName(String name) { this.name = name; }

		public String getDescription() { return description; }
		public void setDescription(String description) { this.description = description; }

		public BigDecimal getPrice() { return price; }
		public void setPrice(BigDecimal price) { this.price = price; }

		public Integer getQuantityInStock() { return quantityInStock; }
		public void setQuantityInStock(Integer quantityInStock) { this.quantityInStock = quantityInStock; }

		public String getStatus() { return status; }
		public void setStatus(String status) { this.status = status; }

		public LocalDateTime getCreatedAt() { return createdAt; }
		public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

		public LocalDateTime getUpdatedAt() { return updatedAt; }
		public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
	}
}
