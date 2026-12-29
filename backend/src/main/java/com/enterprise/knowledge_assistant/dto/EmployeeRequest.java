package com.enterprise.knowledge_assistant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmployeeRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 160) String email,
        @Size(max = 120) String jobTitle,
        @Size(max = 80) String department,
        @Size(max = 80) String location,
        @Size(max = 40) String phone) {
}