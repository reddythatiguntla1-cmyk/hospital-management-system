package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.AppointmentDto;
import com.hospital.hospital_management_sysytem.dto.DashboardStats;
import com.hospital.hospital_management_sysytem.entity.AppointmentStatus;
import com.hospital.hospital_management_sysytem.entity.BillStatus;
import com.hospital.hospital_management_sysytem.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final DepartmentRepository departments;
    private final AppointmentRepository appointments;
    private final BillRepository bills;

    public DashboardService(PatientRepository patients, DoctorRepository doctors, DepartmentRepository departments,
                            AppointmentRepository appointments, BillRepository bills) {
        this.patients = patients;
        this.doctors = doctors;
        this.departments = departments;
        this.appointments = appointments;
        this.bills = bills;
    }

    public DashboardStats stats() {
        LocalDate today = LocalDate.now();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (AppointmentStatus s : AppointmentStatus.values()) {
            byStatus.put(s.name(), appointments.countByStatus(s));
        }
        return new DashboardStats(
                patients.count(), doctors.count(), doctors.countByAvailableTrue(), departments.count(),
                appointments.count(),
                appointments.countByAppointmentDateTimeGreaterThanEqualAndAppointmentDateTimeLessThan(
                        today.atStartOfDay(), today.plusDays(1).atStartOfDay()),
                bills.countByStatus(BillStatus.PENDING),
                bills.sumByStatus(BillStatus.PAID), bills.sumByStatus(BillStatus.PENDING),
                byStatus,
                appointments.findRecent(PageRequest.of(0, 5)).stream().map(AppointmentDto.Response::from).toList());
    }
}
