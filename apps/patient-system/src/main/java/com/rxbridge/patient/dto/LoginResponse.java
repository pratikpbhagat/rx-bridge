package com.rxbridge.patient.dto;

public record LoginResponse(String token, String role, String name) {
}
