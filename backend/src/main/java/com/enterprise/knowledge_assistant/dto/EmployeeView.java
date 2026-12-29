package com.enterprise.knowledge_assistant.dto;

import com.enterprise.knowledge_assistant.domain.Employee;

public record EmployeeView(Long id, String fullName, String email, String jobTitle,
                           String department, String location, String phone) {

    /** The phone number is only included when the viewer is allowed to see it. */
    public static EmployeeView from(Employee e, boolean canSeePhone) {
        return new EmployeeView(e.getId(), e.getFullName(), e.getEmail(), e.getJobTitle(),
                e.getDepartment(), e.getLocation(), canSeePhone ? e.getPhone() : null);
    }
}