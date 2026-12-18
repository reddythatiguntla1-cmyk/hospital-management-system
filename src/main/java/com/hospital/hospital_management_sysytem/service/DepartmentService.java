package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.DepartmentDto;
import com.hospital.hospital_management_sysytem.entity.Department;
import com.hospital.hospital_management_sysytem.exception.ConflictException;
import com.hospital.hospital_management_sysytem.exception.ResourceNotFoundException;
import com.hospital.hospital_management_sysytem.repository.DepartmentRepository;
import com.hospital.hospital_management_sysytem.repository.DoctorRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository repo;

    private final DoctorRepository doctors;

    public DepartmentService(DepartmentRepository repo, DoctorRepository doctors) {
        this.repo = repo;
        this.doctors = doctors;
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto.Response> search(String q) {
        String term = SearchUtil.clean(q);
        Specification<Department> spec = (root, query, cb) -> term == null ? cb.conjunction()
                : SearchUtil.containsAny(cb, term, root.get("name"), root.get("location"));
        return repo.findAll(spec, Sort.by("name")).stream().map(DepartmentDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public DepartmentDto.Response get(Long id) {
        return DepartmentDto.Response.from(find(id));
    }

    public DepartmentDto.Response create(DepartmentDto.Request r) {
        String name = r.name().trim();
        if (repo.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A department named '" + name + "' already exists");
        }
        Department d = new Department();
        apply(d, r);
        return DepartmentDto.Response.from(repo.save(d));
    }

    public DepartmentDto.Response update(Long id, DepartmentDto.Request r) {
        Department d = find(id);
        if (repo.existsByNameIgnoreCaseAndIdNot(r.name().trim(), id)) {
            throw new ConflictException("A department named '" + r.name().trim() + "' already exists");
        }
        apply(d, r);
        return DepartmentDto.Response.from(repo.save(d));
    }

    public void delete(Long id) {
        Department d = find(id);
        if (doctors.existsByDepartmentId(id)) {
            throw new ConflictException("Department is referenced by doctors; reassign or delete them first");
        }
        repo.delete(d);
    }

    Department find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department", id));
    }

    private void apply(Department d, DepartmentDto.Request r) {
        d.setName(r.name().trim());
        d.setDescription(SearchUtil.clean(r.description()));
        d.setLocation(SearchUtil.clean(r.location()));
    }
}
