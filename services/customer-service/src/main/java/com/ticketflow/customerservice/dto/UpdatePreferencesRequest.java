package com.ticketflow.customerservice.dto;

public record UpdatePreferencesRequest(
        Boolean emailEnabled,
        Boolean telegramEnabled,
        Boolean marketingOptOut) {
}