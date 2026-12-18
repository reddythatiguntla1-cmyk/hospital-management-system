package com.hospital.hospital_management_sysytem.controller;

import com.hospital.hospital_management_sysytem.dto.MedicalRecordDto;
import com.hospital.hospital_management_sysytem.service.MedicalRecordService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medical-records")
public class MedicalRecordController {

    private final MedicalRecordService service;

    public MedicalRecordController(MedicalRecordService service) {
        this.service = service;
    }

    @GetMapping
    public List<MedicalRecordDto.Response> list(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) Long patientId,
                                                @RequestParam(required = false) Long doctorId) {
        return service.search(q, patientId, doctorId);
    }

    @GetMapping("/{id}")
    public MedicalRecordDto.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicalRecordDto.Response create(@Valid @RequestBody MedicalRecordDto.Request r) {
        return service.create(r);
    }

    @PutMapping("/{id}")
    public MedicalRecordDto.Response update(@PathVariable Long id, @Valid @RequestBody MedicalRecordDto.Request r) {
        return service.update(id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
