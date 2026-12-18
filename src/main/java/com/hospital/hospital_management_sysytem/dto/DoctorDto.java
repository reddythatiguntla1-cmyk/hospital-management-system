package com.hospital.hospital_management_sysytem.dto;

import com.hospital.hospital_management_sysytem.entity.Doctor;
import jakarta.validation.constraints.*;

import java.time.LocalTime;

public final class DoctorDto {
    private DoctorDto() {
    }

    public record Request(
            @NotBlank(message = "First name is required") @Size(max = 100, message = "First name must be at most 100 characters") String firstName,
            @NotBlank(message = "Last name is required") @Size(max = 100, message = "Last name must be at most 100 characters") String lastName,
            @NotBlank(message = "Email is required") @Email(message = "Email must be a valid address") @Size(max = 150, message = "Email must be at most 150 characters") String email,
            @NotBlank(message = "Phone is required") @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "Phone must be 7-20 characters: digits, spaces, + - ( )") String phone,
            @NotBlank(message = "Specialization is required") @Size(max = 100, message = "Specialization must be at most 100 characters") String specialization,
            @Size(max = 200, message = "Qualification must be at most 200 characters") String qualification,
            @Size(max = 100, message = "Available days must be at most 100 characters") String availableDays,
            LocalTime availableFrom,
            LocalTime availableTo,
            @NotNull(message = "Availability flag is required") Boolean available,
            Long departmentId) {
    }

    public record Response(Long id, String firstName, String lastName, String fullName, String email, String phone,
                           String specialization, String qualification, String availableDays,
                           LocalTime availableFrom, LocalTime availableTo, boolean available,
                           Long departmentId, String departmentName) {
        public static Response from(Doctor d) {
            return new Response(d.getId(), d.getFirstName(), d.getLastName(), d.getFullName(), d.getEmail(),
                    d.getPhone(), d.getSpecialization(), d.getQualification(), d.getAvailableDays(),
                    d.getAvailableFrom(), d.getAvailableTo(), d.isAvailable(),
                    d.getDepartment() == null ? null : d.getDepartment().getId(),
                    d.getDepartment() == null ? null : d.getDepartment().getName());
        }
    }
}
