package com.hospital.hospital_management_sysytem.dto;

import com.hospital.hospital_management_sysytem.entity.Department;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class DepartmentDto {
    private DepartmentDto() {
    }

    public record Request(
            @NotBlank(message = "Department name is required") @Size(max = 100, message = "Name must be at most 100 characters") String name,
            @Size(max = 500, message = "Description must be at most 500 characters") String description,
            @Size(max = 100, message = "Location must be at most 100 characters") String location) {
    }

    public record Response(Long id, String name, String description, String location) {
        public static Response from(Department d) {
            return new Response(d.getId(), d.getName(), d.getDescription(), d.getLocation());
        }
    }
}
