package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.DoctorDto;
import com.hospital.hospital_management_sysytem.entity.Department;
import com.hospital.hospital_management_sysytem.entity.Doctor;
import com.hospital.hospital_management_sysytem.exception.BadRequestException;
import com.hospital.hospital_management_sysytem.exception.ConflictException;
import com.hospital.hospital_management_sysytem.exception.ResourceNotFoundException;
import com.hospital.hospital_management_sysytem.repository.AppointmentRepository;
import com.hospital.hospital_management_sysytem.repository.DoctorRepository;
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
public class DoctorService {

    private final DoctorRepository repo;
    private final DepartmentService departments;

    private final AppointmentRepository appointments;
    private final MedicalRecordRepository records;

    public DoctorService(DoctorRepository repo, DepartmentService departments,
                         AppointmentRepository appointments, MedicalRecordRepository records) {
        this.repo = repo;
        this.departments = departments;
        this.appointments = appointments;
        this.records = records;
    }

    @Transactional(readOnly = true)
    public List<DoctorDto.Response> search(String q, String specialization, Long departmentId, Boolean available) {
        String term = SearchUtil.clean(q);
        String spec = SearchUtil.clean(specialization);
        Specification<Doctor> s = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (term != null) {
                ps.add(SearchUtil.containsAny(cb, term, root.get("firstName"), root.get("lastName"),
                        root.get("email"), root.get("specialization")));
            }
            if (spec != null) {
                ps.add(SearchUtil.containsAny(cb, spec, root.get("specialization")));
            }
            if (departmentId != null) {
                ps.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (available != null) {
                ps.add(cb.equal(root.get("available"), available));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return repo.findAll(s, Sort.by("id").descending()).stream().map(DoctorDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public DoctorDto.Response get(Long id) {
        return DoctorDto.Response.from(find(id));
    }

    public DoctorDto.Response create(DoctorDto.Request r) {
        if (repo.existsByEmailIgnoreCase(r.email().trim())) {
            throw new ConflictException("A doctor with email '" + r.email().trim() + "' already exists");
        }
        Doctor d = new Doctor();
        apply(d, r);
        return DoctorDto.Response.from(repo.save(d));
    }

    public DoctorDto.Response update(Long id, DoctorDto.Request r) {
        Doctor d = find(id);
        if (repo.existsByEmailIgnoreCaseAndIdNot(r.email().trim(), id)) {
            throw new ConflictException("A doctor with email '" + r.email().trim() + "' already exists");
        }
        apply(d, r);
        return DoctorDto.Response.from(repo.save(d));
    }

    public void delete(Long id) {
        Doctor d = find(id);
        if (appointments.existsByDoctorId(id) || records.existsByDoctorId(id)) {
            throw new ConflictException("Doctor has appointments or medical records and cannot be deleted; mark the doctor as unavailable instead");
        }
        repo.delete(d);
    }

    Doctor find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Doctor", id));
    }

    private void apply(Doctor d, DoctorDto.Request r) {
        if ((r.availableFrom() == null) != (r.availableTo() == null)) {
            throw new BadRequestException("Provide both availability start and end times, or neither");
        }
        if (r.availableFrom() != null && !r.availableFrom().isBefore(r.availableTo())) {
            throw new BadRequestException("Availability start time must be before end time");
        }
        Department dept = r.departmentId() == null ? null : departments.find(r.departmentId());
        d.setFirstName(r.firstName().trim());
        d.setLastName(r.lastName().trim());
        d.setEmail(r.email().trim());
        d.setPhone(r.phone().trim());
        d.setSpecialization(r.specialization().trim());
        d.setQualification(SearchUtil.clean(r.qualification()));
        d.setAvailableDays(SearchUtil.clean(r.availableDays()));
        d.setAvailableFrom(r.availableFrom());
        d.setAvailableTo(r.availableTo());
        d.setAvailable(r.available());
        d.setDepartment(dept);
    }
}
