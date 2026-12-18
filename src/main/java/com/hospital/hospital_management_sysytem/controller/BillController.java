package com.hospital.hospital_management_sysytem.controller;

import com.hospital.hospital_management_sysytem.dto.BillDto;
import com.hospital.hospital_management_sysytem.entity.BillStatus;
import com.hospital.hospital_management_sysytem.service.BillService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bills")
public class BillController {

    private final BillService service;

    public BillController(BillService service) {
        this.service = service;
    }

    @GetMapping
    public List<BillDto.Response> list(@RequestParam(required = false) String q,
                                       @RequestParam(required = false) BillStatus status,
                                       @RequestParam(required = false) Long patientId) {
        return service.search(q, status, patientId);
    }

    @GetMapping("/{id}")
    public BillDto.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BillDto.Response create(@Valid @RequestBody BillDto.Request r) {
        return service.create(r);
    }

    @PutMapping("/{id}")
    public BillDto.Response update(@PathVariable Long id, @Valid @RequestBody BillDto.Request r) {
        return service.update(id, r);
    }

    @PatchMapping("/{id}/pay")
    public BillDto.Response pay(@PathVariable Long id) {
        return service.markPaid(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
