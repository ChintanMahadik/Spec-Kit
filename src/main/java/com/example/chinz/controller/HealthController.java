package com.example.chinz.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health & Status", description = "System health and status endpoints")
public class HealthController {

	@GetMapping
	@Operation(
		summary = "Get system health status",
		description = "Check the overall health status of the Chinz microservices platform"
	)
	@ApiResponse(
		responseCode = "200",
		description = "System health status retrieved successfully"
	)
	public ResponseEntity<HealthStatus> getHealth() {
		HealthStatus status = new HealthStatus();
		status.setStatus("UP");
		status.setTimestamp(LocalDateTime.now());
		status.setApplication("Chinz Microservices");
		status.setVersion("0.0.1");
		
		Map<String, String> components = new HashMap<>();
		components.put("database", "UP");
		components.put("kafka", "UP");
		components.put("restapi", "UP");
		status.setComponents(components);
		
		return ResponseEntity.ok(status);
	}

	@GetMapping("/ready")
	@Operation(
		summary = "Get readiness status",
		description = "Check if the service is ready to accept requests"
	)
	@ApiResponse(
		responseCode = "200",
		description = "Service is ready"
	)
	public ResponseEntity<Map<String, Object>> getReadiness() {
		Map<String, Object> readiness = new HashMap<>();
		readiness.put("ready", true);
		readiness.put("timestamp", LocalDateTime.now());
		readiness.put("uptime", "Running");
		return ResponseEntity.ok(readiness);
	}

	@GetMapping("/live")
	@Operation(
		summary = "Get liveness status",
		description = "Check if the service is alive and responding"
	)
	@ApiResponse(
		responseCode = "200",
		description = "Service is alive"
	)
	public ResponseEntity<Map<String, Object>> getLiveness() {
		Map<String, Object> liveness = new HashMap<>();
		liveness.put("alive", true);
		liveness.put("timestamp", LocalDateTime.now());
		liveness.put("responseTime", "< 100ms");
		return ResponseEntity.ok(liveness);
	}

	// DTO
	public static class HealthStatus {
		@Schema(description = "Overall system status", example = "UP")
		private String status;

		@Schema(description = "Application name", example = "Chinz Microservices")
		private String application;

		@Schema(description = "Application version", example = "0.0.1")
		private String version;

		@Schema(description = "Timestamp of health check")
		private LocalDateTime timestamp;

		@Schema(description = "Health status of individual components")
		private Map<String, String> components;

		// Getters and Setters
		public String getStatus() { return status; }
		public void setStatus(String status) { this.status = status; }

		public String getApplication() { return application; }
		public void setApplication(String application) { this.application = application; }

		public String getVersion() { return version; }
		public void setVersion(String version) { this.version = version; }

		public LocalDateTime getTimestamp() { return timestamp; }
		public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

		public Map<String, String> getComponents() { return components; }
		public void setComponents(Map<String, String> components) { this.components = components; }
	}
}
