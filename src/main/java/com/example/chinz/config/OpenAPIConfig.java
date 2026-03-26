package com.example.chinz.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenAPIConfig {

	@Bean
	public OpenAPI customOpenAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("Chinz Microservices API")
				.version("0.0.1")
				.description("RESTful API for the Chinz Microservices Platform - User, Product, and Order Management")
				.contact(new Contact()
					.name("Chinz Development Team")
					.email("dev@chinz.local")
					.url("https://github.com/chinz-microservices")
				)
				.license(new License()
					.name("Apache 2.0")
					.url("https://www.apache.org/licenses/LICENSE-2.0.html")
				)
			)
			.servers(List.of(
				new Server()
					.url("http://localhost:8081")
					.description("Development Server"),
				new Server()
					.url("http://localhost:8082")
					.description("Testing Server"),
				new Server()
					.url("https://api.chinz.local")
					.description("Production Server")
			));
	}
}
