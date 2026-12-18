package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.AppointmentDto;
import com.hospital.hospital_management_sysytem.entity.Appointment;
import com.hospital.hospital_management_sysytem.entity.AppointmentStatus;
import com.hospital.hospital_management_sysytem.entity.Doctor;
import com.hospital.hospital_management_sysytem.exception.BadRequestException;
import com.hospital.hospital_management_sysytem.exception.ConflictException;
import com.hospital.hospital_management_sysytem.exception.ResourceNotFoundException;
import com.hospital.hospital_management_sysytem.repository.AppointmentRepository;
import com.hospital.hospital_management_sysytem.repository.BillRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class AppointmentService {

    static final int SLOT_MINUTES = 30;

    private final AppointmentRepository repo;
    private final PatientService patients;
    private final DoctorService doctors;

    private final BillRepository bills;

    public AppointmentService(AppointmentRepository repo, PatientService patients, DoctorService doctors,
                              BillRepository bills) {
        this.repo = repo;
        this.patients = patients;
        this.doctors = doctors;
        this.bills = bills;
    }

    @Transactional(readOnly = true)
    public List<AppointmentDto.Response> search(String q, AppointmentStatus status, Long doctorId, Long patientId,
                                                LocalDate date) {
        String term = SearchUtil.clean(q);
        Specification<Appointment> s = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (term != null) {
                var patient = root.join("patient");
                var doctor = root.join("doctor");
                ps.add(SearchUtil.containsAny(cb, term, patient.get("firstName"), patient.get("lastName"),
                        doctor.get("firstName"), doctor.get("lastName"), root.get("reason")));
            }
            if (status != null) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (doctorId != null) {
                ps.add(cb.equal(root.get("doctor").get("id"), doctorId));
            }
            if (patientId != null) {
                ps.add(cb.equal(root.get("patient").get("id"), patientId));
            }
            if (date != null) {
                ps.add(cb.greaterThanOrEqualTo(root.get("appointmentDateTime"), date.atStartOfDay()));
                ps.add(cb.lessThan(root.get("appointmentDateTime"), date.plusDays(1).atStartOfDay()));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return repo.findAll(s, Sort.by("appointmentDateTime").descending()).stream()
                .map(AppointmentDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public AppointmentDto.Response get(Long id) {
        return AppointmentDto.Response.from(find(id));
    }

    public AppointmentDto.Response book(AppointmentDto.Request r) {
        if (!r.appointmentDateTime().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Appointment must be scheduled in the future");
        }
        Appointment a = new Appointment();
        a.setStatus(AppointmentStatus.SCHEDULED);
        fill(a, r, true);
        return AppointmentDto.Response.from(repo.save(a));
    }

    public AppointmentDto.Response update(Long id, AppointmentDto.Request r) {
        Appointment a = find(id);
        if (a.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ConflictException("A cancelled appointment cannot be modified; book a new one instead");
        }
        boolean timeChanged = !a.getAppointmentDateTime().equals(r.appointmentDateTime());
        if (timeChanged && !r.appointmentDateTime().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Appointment must be scheduled in the future");
        }
        AppointmentStatus newStatus = r.status() == null ? a.getStatus() : r.status();
        boolean checkSlot = newStatus != AppointmentStatus.CANCELLED
                && (timeChanged || !a.getDoctor().getId().equals(r.doctorId()));
        fill(a, r, checkSlot);
        a.setStatus(newStatus);
        return AppointmentDto.Response.from(repo.save(a));
    }

    public AppointmentDto.Response cancel(Long id) {
        Appointment a = find(id);
        if (a.getStatus() == AppointmentStatus.COMPLETED) {
            throw new ConflictException("A completed appointment cannot be cancelled");
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        return AppointmentDto.Response.from(repo.save(a));
    }

    public void delete(Long id) {
        Appointment a = find(id);
        if (bills.existsByAppointmentId(id)) {
            throw new ConflictException("Appointment has bills and cannot be deleted; cancel it instead");
        }
        repo.delete(a);
    }

    Appointment find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Appointment", id));
    }

    private void fill(Appointment a, AppointmentDto.Request r, boolean checkSlot) {
        Doctor doctor = doctors.find(r.doctorId());
        var patient = patients.find(r.patientId());
        if (checkSlot) {
            if (!doctor.isAvailable()) {
                throw new ConflictException(doctor.getFullName() + " is currently not available for appointments");
            }
            var time = r.appointmentDateTime().toLocalTime();
            if (doctor.getAvailableFrom() != null
                    && (time.isBefore(doctor.getAvailableFrom()) || time.isAfter(doctor.getAvailableTo()))) {
                throw new ConflictException(doctor.getFullName() + " is only available between "
                        + doctor.getAvailableFrom() + " and " + doctor.getAvailableTo());
            }
            LocalDateTime t = r.appointmentDateTime();
            long excludeId = a.getId() == null ? -1L : a.getId();
            if (repo.existsConflict(doctor.getId(), t.minusMinutes(SLOT_MINUTES), t.plusMinutes(SLOT_MINUTES), excludeId)) {
                throw new ConflictException(doctor.getFullName() + " already has an appointment within "
                        + SLOT_MINUTES + " minutes of that time");
            }
        }
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setAppointmentDateTime(r.appointmentDateTime());
        a.setReason(SearchUtil.clean(r.reason()));
    }
}
