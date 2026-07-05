package com.rxbridge.dispensing.dto;

public record LoginResponse(String token, String role, String fullName) {
}
