package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.MedicalRecordDto;
import com.hospital.hospital_management_sysytem.entity.MedicalRecord;
import com.hospital.hospital_management_sysytem.exception.ResourceNotFoundException;
import com.hospital.hospital_management_sysytem.repository.MedicalRecordRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class MedicalRecordService {

    private final MedicalRecordRepository repo;
    private final PatientService patients;
    private final DoctorService doctors;

    public MedicalRecordService(MedicalRecordRepository repo, PatientService patients, DoctorService doctors) {
        this.repo = repo;
        this.patients = patients;
        this.doctors = doctors;
    }

    @Transactional(readOnly = true)
    public List<MedicalRecordDto.Response> search(String q, Long patientId, Long doctorId) {
        String term = SearchUtil.clean(q);
        Specification<MedicalRecord> s = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (term != null) {
                var patient = root.join("patient");
                ps.add(SearchUtil.containsAny(cb, term, root.get("diagnosis"), root.get("treatment"),
                        patient.get("firstName"), patient.get("lastName")));
            }
            if (patientId != null) {
                ps.add(cb.equal(root.get("patient").get("id"), patientId));
            }
            if (doctorId != null) {
                ps.add(cb.equal(root.get("doctor").get("id"), doctorId));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return repo.findAll(s, Sort.by("visitDate").descending().and(Sort.by("id").descending())).stream()
                .map(MedicalRecordDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public MedicalRecordDto.Response get(Long id) {
        return MedicalRecordDto.Response.from(find(id));
    }

    public MedicalRecordDto.Response create(MedicalRecordDto.Request r) {
        MedicalRecord m = new MedicalRecord();
        apply(m, r);
        return MedicalRecordDto.Response.from(repo.save(m));
    }

    public MedicalRecordDto.Response update(Long id, MedicalRecordDto.Request r) {
        MedicalRecord m = find(id);
        apply(m, r);
        return MedicalRecordDto.Response.from(repo.save(m));
    }

    public void delete(Long id) {
        repo.delete(find(id));
    }

    private MedicalRecord find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Medical record", id));
    }

    private void apply(MedicalRecord m, MedicalRecordDto.Request r) {
        m.setPatient(patients.find(r.patientId()));
        m.setDoctor(r.doctorId() == null ? null : doctors.find(r.doctorId()));
        m.setVisitDate(r.visitDate());
        m.setDiagnosis(r.diagnosis().trim());
        m.setTreatment(SearchUtil.clean(r.treatment()));
        m.setPrescription(SearchUtil.clean(r.prescription()));
        m.setNotes(SearchUtil.clean(r.notes()));
    }
}
