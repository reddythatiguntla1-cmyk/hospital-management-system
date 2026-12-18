package com.hospital.hospital_management_sysytem.dto;

import com.hospital.hospital_management_sysytem.entity.Gender;
import com.hospital.hospital_management_sysytem.entity.Patient;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public final class PatientDto {
    private PatientDto() {
    }

    public record Request(
            @NotBlank(message = "First name is required") @Size(max = 100, message = "First name must be at most 100 characters") String firstName,
            @NotBlank(message = "Last name is required") @Size(max = 100, message = "Last name must be at most 100 characters") String lastName,
            @Email(message = "Email must be a valid address") @Size(max = 150, message = "Email must be at most 150 characters") String email,
            @NotBlank(message = "Phone is required") @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "Phone must be 7-20 characters: digits, spaces, + - ( )") String phone,
            @NotNull(message = "Date of birth is required") @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
            @NotNull(message = "Gender is required (MALE, FEMALE or OTHER)") Gender gender,
            @Pattern(regexp = "^(A|B|AB|O)[+-]$", message = "Blood group must be like A+, O-, AB+") String bloodGroup,
            @Size(max = 300, message = "Address must be at most 300 characters") String address) {
    }

    public record Response(Long id, String firstName, String lastName, String fullName, String email, String phone,
                           LocalDate dateOfBirth, Gender gender, String bloodGroup, String address) {
        public static Response from(Patient p) {
            return new Response(p.getId(), p.getFirstName(), p.getLastName(), p.getFullName(), p.getEmail(),
                    p.getPhone(), p.getDateOfBirth(), p.getGender(), p.getBloodGroup(), p.getAddress());
        }
    }
}
