package com.example.backendLearning.modules.customer.dto;

public record CustomerResponseCallFull(
    Long id,
    String firstName,
    String lastName,
    String email
) {}
