package com.ticketflow.customerservice.controllers;

import com.ticketflow.customerservice.dto.ProfileResponse;
import com.ticketflow.customerservice.dto.UpdatePreferencesRequest;
import com.ticketflow.customerservice.dto.UpdateProfileRequest;
import com.ticketflow.customerservice.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final CustomerService service;

    public MeController(CustomerService service) {
        this.service = service;
    }

    @GetMapping
    public ProfileResponse getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        return ProfileResponse.from(service.getOrProvisionProfile(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name")
        ));
    }

    @PatchMapping
    public ProfileResponse updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProfileRequest request) {
        service.getOrProvisionProfile(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name")
        );
        return ProfileResponse.from(service.updateMyProfile(jwt.getSubject(), request));
    }

    @PatchMapping("/preferences")
    public ProfileResponse updateMyPreferences(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody UpdatePreferencesRequest request) {
        service.getOrProvisionProfile(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name")
        );
        return ProfileResponse.from(service.updateMyPreferences(jwt.getSubject(), request));
    }

    @DeleteMapping
    public ResponseEntity<Void> closeMyAccount(@AuthenticationPrincipal Jwt jwt) {
        service.closeMyAccount(jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}