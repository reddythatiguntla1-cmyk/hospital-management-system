package com.hospital.hospital_management_sysytem.dto;

import com.hospital.hospital_management_sysytem.entity.Appointment;
import com.hospital.hospital_management_sysytem.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AppointmentDto {
    private AppointmentDto() {
    }

    public record Request(
            @NotNull(message = "Patient is required") Long patientId,
            @NotNull(message = "Doctor is required") Long doctorId,
            @NotNull(message = "Appointment date and time is required") LocalDateTime appointmentDateTime,
            AppointmentStatus status,
            @Size(max = 500, message = "Reason must be at most 500 characters") String reason) {
    }

    public record Response(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                           String specialization, LocalDateTime appointmentDateTime, AppointmentStatus status,
                           String reason) {
        public static Response from(Appointment a) {
            return new Response(a.getId(), a.getPatient().getId(), a.getPatient().getFullName(),
                    a.getDoctor().getId(), a.getDoctor().getFullName(), a.getDoctor().getSpecialization(),
                    a.getAppointmentDateTime(), a.getStatus(), a.getReason());
        }
    }
}
