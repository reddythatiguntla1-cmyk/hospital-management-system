package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.BillDto;
import com.hospital.hospital_management_sysytem.entity.Appointment;
import com.hospital.hospital_management_sysytem.entity.Bill;
import com.hospital.hospital_management_sysytem.entity.BillStatus;
import com.hospital.hospital_management_sysytem.exception.BadRequestException;
import com.hospital.hospital_management_sysytem.exception.ResourceNotFoundException;
import com.hospital.hospital_management_sysytem.repository.BillRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class BillService {

    private final BillRepository repo;
    private final PatientService patients;
    private final AppointmentService appointments;

    public BillService(BillRepository repo, PatientService patients, AppointmentService appointments) {
        this.repo = repo;
        this.patients = patients;
        this.appointments = appointments;
    }

    @Transactional(readOnly = true)
    public List<BillDto.Response> search(String q, BillStatus status, Long patientId) {
        String term = SearchUtil.clean(q);
        Specification<Bill> s = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (term != null) {
                var patient = root.join("patient");
                ps.add(SearchUtil.containsAny(cb, term, root.get("description"),
                        patient.get("firstName"), patient.get("lastName")));
            }
            if (status != null) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (patientId != null) {
                ps.add(cb.equal(root.get("patient").get("id"), patientId));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return repo.findAll(s, Sort.by("billDate").descending().and(Sort.by("id").descending())).stream()
                .map(BillDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public BillDto.Response get(Long id) {
        return BillDto.Response.from(find(id));
    }

    public BillDto.Response create(BillDto.Request r) {
        Bill b = new Bill();
        apply(b, r);
        return BillDto.Response.from(repo.save(b));
    }

    public BillDto.Response update(Long id, BillDto.Request r) {
        Bill b = find(id);
        apply(b, r);
        return BillDto.Response.from(repo.save(b));
    }

    public BillDto.Response markPaid(Long id) {
        Bill b = find(id);
        b.setStatus(BillStatus.PAID);
        return BillDto.Response.from(repo.save(b));
    }

    public void delete(Long id) {
        repo.delete(find(id));
    }

    private Bill find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bill", id));
    }

    private void apply(Bill b, BillDto.Request r) {
        var patient = patients.find(r.patientId());
        Appointment appt = null;
        if (r.appointmentId() != null) {
            appt = appointments.find(r.appointmentId());
            if (!appt.getPatient().getId().equals(patient.getId())) {
                throw new BadRequestException("The selected appointment does not belong to the selected patient");
            }
        }
        b.setPatient(patient);
        b.setAppointment(appt);
        b.setDescription(r.description().trim());
        b.setAmount(r.amount());
        b.setStatus(r.status() == null ? (b.getStatus() == null ? BillStatus.PENDING : b.getStatus()) : r.status());
        b.setBillDate(r.billDate() == null ? (b.getBillDate() == null ? LocalDate.now() : b.getBillDate()) : r.billDate());
    }
}
