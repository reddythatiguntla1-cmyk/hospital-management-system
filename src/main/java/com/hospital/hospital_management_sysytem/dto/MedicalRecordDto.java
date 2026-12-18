package com.hospital.hospital_management_sysytem.dto;

import com.hospital.hospital_management_sysytem.entity.MedicalRecord;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class MedicalRecordDto {
    private MedicalRecordDto() {
    }

    public record Request(
            @NotNull(message = "Patient is required") Long patientId,
            Long doctorId,
            @NotNull(message = "Visit date is required") @PastOrPresent(message = "Visit date cannot be in the future") LocalDate visitDate,
            @NotBlank(message = "Diagnosis is required") @Size(max = 300, message = "Diagnosis must be at most 300 characters") String diagnosis,
            @Size(max = 1000, message = "Treatment must be at most 1000 characters") String treatment,
            @Size(max = 1000, message = "Prescription must be at most 1000 characters") String prescription,
            @Size(max = 2000, message = "Notes must be at most 2000 characters") String notes) {
    }

    public record Response(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                           LocalDate visitDate, String diagnosis, String treatment, String prescription,
                           String notes) {
        public static Response from(MedicalRecord r) {
            return new Response(r.getId(), r.getPatient().getId(), r.getPatient().getFullName(),
                    r.getDoctor() == null ? null : r.getDoctor().getId(),
                    r.getDoctor() == null ? null : r.getDoctor().getFullName(),
                    r.getVisitDate(), r.getDiagnosis(), r.getTreatment(), r.getPrescription(), r.getNotes());
        }
    }
}
