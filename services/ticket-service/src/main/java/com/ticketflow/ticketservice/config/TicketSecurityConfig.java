package com.ticketflow.ticketservice.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.*;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class TicketSecurityConfig {

    @Bean
    @Profile("standalone & demo & !prod & !production")
    public SecurityFilterChain localSecurity(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(
                    "/actuator/health",
                    "/demo/tickets/**",
                    "/api/v1/me/**",
                    "/api/v1/tickets/**"
                ).permitAll()
                .anyRequest().denyAll()
            );

        return http.build();
    }

    @Bean
    @Profile("!standalone | !demo | prod | production")
    public SecurityFilterChain jwtSecurity(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(
                    "/actuator/health"
                ).permitAll()
                .requestMatchers(
                    "/api/v1/me/**",
                    "/api/v1/tickets/**"
                ).authenticated()
                .anyRequest().denyAll()
            )
            .oauth2ResourceServer(oauth ->
                oauth.jwt(Customizer.withDefaults())
            );

        return http.build();
    }
}
