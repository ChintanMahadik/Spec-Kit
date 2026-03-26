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

import java.util.*;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User Management", description = "APIs for managing users")
public class UserController {

	private final Map<String, User> users = new HashMap<>();

	public UserController() {
		// Initialize with sample users
		users.put("1", new User("1", "John Doe", "john@example.com", "ACTIVE"));
		users.put("2", new User("2", "Jane Smith", "jane@example.com", "ACTIVE"));
	}

	@GetMapping
	@Operation(
		summary = "Get all users",
		description = "Retrieve a list of all users in the system"
	)
	@ApiResponse(
		responseCode = "200",
		description = "List of users retrieved successfully"
	)
	public ResponseEntity<List<User>> getAllUsers() {
		return ResponseEntity.ok(new ArrayList<>(users.values()));
	}

	@GetMapping("/{id}")
	@Operation(
		summary = "Get user by ID",
		description = "Retrieve a specific user by their ID"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "User found"),
		@ApiResponse(responseCode = "404", description = "User not found")
	})
	public ResponseEntity<User> getUserById(
		@Parameter(description = "User ID", example = "1")
		@PathVariable String id
	) {
		User user = users.get(id);
		if (user != null) {
			return ResponseEntity.ok(user);
		}
		return ResponseEntity.notFound().build();
	}

	@PostMapping
	@Operation(
		summary = "Create a new user",
		description = "Create a new user in the system"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "User created successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid user data")
	})
	public ResponseEntity<User> createUser(
		@io.swagger.v3.oas.annotations.parameters.RequestBody(
			description = "User object to create"
		)
		@RequestBody User user
	) {
		String id = UUID.randomUUID().toString();
		user.setId(id);
		users.put(id, user);
		return ResponseEntity.status(HttpStatus.CREATED).body(user);
	}

	@PutMapping("/{id}")
	@Operation(
		summary = "Update an existing user",
		description = "Update user information by their ID"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "User updated successfully"),
		@ApiResponse(responseCode = "404", description = "User not found"),
		@ApiResponse(responseCode = "400", description = "Invalid user data")
	})
	public ResponseEntity<User> updateUser(
		@Parameter(description = "User ID", example = "1")
		@PathVariable String id,
		@io.swagger.v3.oas.annotations.parameters.RequestBody(
			description = "Updated user object"
		)
		@RequestBody User user
	) {
		if (!users.containsKey(id)) {
			return ResponseEntity.notFound().build();
		}
		user.setId(id);
		users.put(id, user);
		return ResponseEntity.ok(user);
	}

	@DeleteMapping("/{id}")
	@Operation(
		summary = "Delete a user",
		description = "Delete a user by their ID"
	)
	@ApiResponses({
		@ApiResponse(responseCode = "204", description = "User deleted successfully"),
		@ApiResponse(responseCode = "404", description = "User not found")
	})
	public ResponseEntity<Void> deleteUser(
		@Parameter(description = "User ID", example = "1")
		@PathVariable String id
	) {
		if (users.remove(id) != null) {
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.notFound().build();
	}

	@GetMapping("/search")
	@Operation(
		summary = "Search users by email",
		description = "Search for users by their email address"
	)
	@ApiResponse(responseCode = "200", description = "Search results")
	public ResponseEntity<List<User>> searchByEmail(
		@Parameter(description = "Email to search for", example = "john@example.com")
		@RequestParam String email
	) {
		List<User> results = users.values().stream()
			.filter(u -> u.getEmail().equalsIgnoreCase(email))
			.toList();
		return ResponseEntity.ok(results);
	}

	@GetMapping("/status/{status}")
	@Operation(
		summary = "Filter users by status",
		description = "Get all users with a specific status"
	)
	@ApiResponse(responseCode = "200", description = "Users with matching status")
	public ResponseEntity<List<User>> filterByStatus(
		@Parameter(description = "User status (ACTIVE, INACTIVE, SUSPENDED)", example = "ACTIVE")
		@PathVariable String status
	) {
		List<User> results = users.values().stream()
			.filter(u -> u.getStatus().equalsIgnoreCase(status))
			.toList();
		return ResponseEntity.ok(results);
	}

	// DTOs
	public static class User {
		@Schema(description = "Unique user identifier", example = "1")
		private String id;

		@Schema(description = "User's full name", example = "John Doe")
		private String name;

		@Schema(description = "User's email address", example = "john@example.com")
		private String email;

		@Schema(description = "User status (ACTIVE, INACTIVE, SUSPENDED)", example = "ACTIVE")
		private String status;

		public User() {}

		public User(String id, String name, String email, String status) {
			this.id = id;
			this.name = name;
			this.email = email;
			this.status = status;
		}

		// Getters and Setters
		public String getId() { return id; }
		public void setId(String id) { this.id = id; }

		public String getName() { return name; }
		public void setName(String name) { this.name = name; }

		public String getEmail() { return email; }
		public void setEmail(String email) { this.email = email; }

		public String getStatus() { return status; }
		public void setStatus(String status) { this.status = status; }
	}
}
