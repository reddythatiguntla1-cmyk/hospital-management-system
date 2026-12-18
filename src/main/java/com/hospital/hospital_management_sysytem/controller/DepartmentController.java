package com.hospital.hospital_management_sysytem.controller;

import com.hospital.hospital_management_sysytem.dto.DepartmentDto;
import com.hospital.hospital_management_sysytem.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService service;

    public DepartmentController(DepartmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<DepartmentDto.Response> list(@RequestParam(required = false) String q) {
        return service.search(q);
    }

    @GetMapping("/{id}")
    public DepartmentDto.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentDto.Response create(@Valid @RequestBody DepartmentDto.Request r) {
        return service.create(r);
    }

    @PutMapping("/{id}")
    public DepartmentDto.Response update(@PathVariable Long id, @Valid @RequestBody DepartmentDto.Request r) {
        return service.update(id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
