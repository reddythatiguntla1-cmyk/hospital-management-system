package com.hospital.hospital_management_sysytem.controller;

import com.hospital.hospital_management_sysytem.dto.PatientDto;
import com.hospital.hospital_management_sysytem.entity.Gender;
import com.hospital.hospital_management_sysytem.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @GetMapping
    public List<PatientDto.Response> list(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) Gender gender) {
        return service.search(q, gender);
    }

    @GetMapping("/{id}")
    public PatientDto.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientDto.Response create(@Valid @RequestBody PatientDto.Request r) {
        return service.create(r);
    }

    @PutMapping("/{id}")
    public PatientDto.Response update(@PathVariable Long id, @Valid @RequestBody PatientDto.Request r) {
        return service.update(id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
