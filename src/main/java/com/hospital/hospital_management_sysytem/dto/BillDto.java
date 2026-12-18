package com.hospital.hospital_management_sysytem.dto;

import com.hospital.hospital_management_sysytem.entity.Bill;
import com.hospital.hospital_management_sysytem.entity.BillStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class BillDto {
    private BillDto() {
    }

    public record Request(
            @NotNull(message = "Patient is required") Long patientId,
            Long appointmentId,
            @NotBlank(message = "Description is required") @Size(max = 300, message = "Description must be at most 300 characters") String description,
            @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero") @Digits(integer = 10, fraction = 2, message = "Amount must have at most 10 digits and 2 decimals") BigDecimal amount,
            BillStatus status,
            LocalDate billDate) {
    }

    public record Response(Long id, Long patientId, String patientName, Long appointmentId, String description,
                           BigDecimal amount, BillStatus status, LocalDate billDate) {
        public static Response from(Bill b) {
            return new Response(b.getId(), b.getPatient().getId(), b.getPatient().getFullName(),
                    b.getAppointment() == null ? null : b.getAppointment().getId(),
                    b.getDescription(), b.getAmount(), b.getStatus(), b.getBillDate());
        }
    }
}
