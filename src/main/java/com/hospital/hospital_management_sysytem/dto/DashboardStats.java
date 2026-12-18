package com.hospital.hospital_management_sysytem.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardStats(long totalPatients, long totalDoctors, long availableDoctors, long totalDepartments,
                             long totalAppointments, long appointmentsToday, long pendingBills,
                             BigDecimal revenueCollected, BigDecimal revenuePending,
                             Map<String, Long> appointmentsByStatus,
                             List<AppointmentDto.Response> recentAppointments) {
}
