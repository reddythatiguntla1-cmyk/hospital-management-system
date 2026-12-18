package com.hospital.hospital_management_sysytem.controller;

import com.hospital.hospital_management_sysytem.dto.DoctorDto;
import com.hospital.hospital_management_sysytem.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService service;

    public DoctorController(DoctorService service) {
        this.service = service;
    }

    @GetMapping
    public List<DoctorDto.Response> list(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) String specialization,
                                         @RequestParam(required = false) Long departmentId,
                                         @RequestParam(required = false) Boolean available) {
        return service.search(q, specialization, departmentId, available);
    }

    @GetMapping("/{id}")
    public DoctorDto.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorDto.Response create(@Valid @RequestBody DoctorDto.Request r) {
        return service.create(r);
    }

    @PutMapping("/{id}")
    public DoctorDto.Response update(@PathVariable Long id, @Valid @RequestBody DoctorDto.Request r) {
        return service.update(id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
