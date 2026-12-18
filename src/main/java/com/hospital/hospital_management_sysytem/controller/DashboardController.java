package com.hospital.hospital_management_sysytem.controller;

import com.hospital.hospital_management_sysytem.dto.DashboardStats;
import com.hospital.hospital_management_sysytem.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    public DashboardStats stats() {
        return service.stats();
    }
}
