package com.ticketflow.bookingservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${spring.application.name}")
    private String applicationName;

    @Bean
    public OpenAPI bookingServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("TicketFlow - Booking Service API")
                        .description("Microservice responsible for managing reservations, inventory, and booking lifecycle")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("TicketFlow Team")
                                .url("https://github.com/kahaidous/ticketflow")
                                .email("contact@ticketflow.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8083")
                                .description("Development server"),
                        new Server()
                                .url("http://localhost:8080/booking-service")
                                .description("API Gateway")
                ));
    }
}
