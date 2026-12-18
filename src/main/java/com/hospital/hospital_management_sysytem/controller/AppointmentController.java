package com.hospital.hospital_management_sysytem.controller;

import com.hospital.hospital_management_sysytem.dto.AppointmentDto;
import com.hospital.hospital_management_sysytem.entity.AppointmentStatus;
import com.hospital.hospital_management_sysytem.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<AppointmentDto.Response> list(@RequestParam(required = false) String q,
                                              @RequestParam(required = false) AppointmentStatus status,
                                              @RequestParam(required = false) Long doctorId,
                                              @RequestParam(required = false) Long patientId,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.search(q, status, doctorId, patientId, date);
    }

    @GetMapping("/{id}")
    public AppointmentDto.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentDto.Response book(@Valid @RequestBody AppointmentDto.Request r) {
        return service.book(r);
    }

    @PutMapping("/{id}")
    public AppointmentDto.Response update(@PathVariable Long id, @Valid @RequestBody AppointmentDto.Request r) {
        return service.update(id, r);
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentDto.Response cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
