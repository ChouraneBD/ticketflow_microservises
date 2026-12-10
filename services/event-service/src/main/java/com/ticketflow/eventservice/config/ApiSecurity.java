package com.ticketflow.eventservice.config;

import java.util.Collection;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ApiSecurity {
    @Bean
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        var roles = new JwtAuthenticationConverter();
        roles.setJwtGrantedAuthoritiesConverter(jwt -> {
            var realm = jwt.getClaimAsMap("realm_access");
            if (realm == null || !(realm.get("roles") instanceof Collection<?> names)) return List.of();
            return names.stream().<org.springframework.security.core.GrantedAuthority>map(name -> new SimpleGrantedAuthority("ROLE_" + name)).toList();
        });
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers("/api/v1/internal/**").denyAll()
                        .requestMatchers("/api/v1/management/**").hasAnyRole("ORGANISATEUR", "ORGANIZER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/events/**", "/api/v1/events/**",
                                "/api/v1/categories/**", "/api/v1/venues/**", "/api/v1/ticket-tiers/**").permitAll()
                        .requestMatchers("/api/v1/**").hasAnyRole("ORGANISATEUR", "ORGANIZER", "ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(roles)))
                .build();
    }
}
