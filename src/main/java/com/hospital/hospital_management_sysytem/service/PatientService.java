package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.PatientDto;
import com.hospital.hospital_management_sysytem.entity.Gender;
import com.hospital.hospital_management_sysytem.entity.Patient;
import com.hospital.hospital_management_sysytem.exception.ConflictException;
import com.hospital.hospital_management_sysytem.exception.ResourceNotFoundException;
import com.hospital.hospital_management_sysytem.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class PatientService {

    private final PatientRepository repo;

    private final AppointmentRepository appointments;
    private final MedicalRecordRepository records;
    private final BillRepository bills;

    public PatientService(PatientRepository repo, AppointmentRepository appointments,
                          MedicalRecordRepository records, BillRepository bills) {
        this.repo = repo;
        this.appointments = appointments;
        this.records = records;
        this.bills = bills;
    }

    @Transactional(readOnly = true)
    public List<PatientDto.Response> search(String q, Gender gender) {
        String term = SearchUtil.clean(q);
        Specification<Patient> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (term != null) {
                ps.add(SearchUtil.containsAny(cb, term, root.get("firstName"), root.get("lastName"),
                        root.get("email"), root.get("phone")));
            }
            if (gender != null) {
                ps.add(cb.equal(root.get("gender"), gender));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return repo.findAll(spec, Sort.by("id").descending()).stream().map(PatientDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public PatientDto.Response get(Long id) {
        return PatientDto.Response.from(find(id));
    }

    public PatientDto.Response create(PatientDto.Request r) {
        String email = SearchUtil.clean(r.email());
        if (email != null && repo.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A patient with email '" + email + "' already exists");
        }
        Patient p = new Patient();
        apply(p, r);
        return PatientDto.Response.from(repo.save(p));
    }

    public PatientDto.Response update(Long id, PatientDto.Request r) {
        Patient p = find(id);
        String email = SearchUtil.clean(r.email());
        if (email != null && repo.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("A patient with email '" + email + "' already exists");
        }
        apply(p, r);
        return PatientDto.Response.from(repo.save(p));
    }

    public void delete(Long id) {
        Patient p = find(id);
        if (appointments.existsByPatientId(id) || records.existsByPatientId(id) || bills.existsByPatientId(id)) {
            throw new ConflictException("Patient has appointments, medical records or bills and cannot be deleted");
        }
        repo.delete(p);
    }

    Patient find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Patient", id));
    }

    private void apply(Patient p, PatientDto.Request r) {
        p.setFirstName(r.firstName().trim());
        p.setLastName(r.lastName().trim());
        p.setEmail(SearchUtil.clean(r.email()));
        p.setPhone(r.phone().trim());
        p.setDateOfBirth(r.dateOfBirth());
        p.setGender(r.gender());
        p.setBloodGroup(SearchUtil.clean(r.bloodGroup()));
        p.setAddress(SearchUtil.clean(r.address()));
    }
}
