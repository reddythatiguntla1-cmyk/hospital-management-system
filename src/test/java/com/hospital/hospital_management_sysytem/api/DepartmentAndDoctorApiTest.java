package com.hospital.hospital_management_sysytem.api;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DepartmentAndDoctorApiTest extends ApiTestSupport {

    @Test
    void departmentCrud() throws Exception {
        String name = "Cardio-" + unique();
        long id = idOf(postJson("/api/departments", department(name)));

        mvc.perform(get("/api/departments/" + id)).andExpect(jsonPath("$.name").value(name));
        mvc.perform(get("/api/departments").param("q", name.toLowerCase())).andExpect(jsonPath("$", hasSize(1)));

        Map<String, Object> changed = department(name);
        changed.put("location", "Block B");
        putJson("/api/departments/" + id, changed).andExpect(status().isOk())
                .andExpect(jsonPath("$.location").value("Block B"));

        postJson("/api/departments", department(name.toUpperCase())).andExpect(status().isConflict());
        postJson("/api/departments", department(" ")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Department name is required"));

        mvc.perform(delete("/api/departments/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/departments/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void departmentInUseCannotBeDeleted() throws Exception {
        long dept = idOf(postJson("/api/departments", department("Neuro-" + unique())));
        postJson("/api/doctors", doctor(unique() + "@example.com", dept)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentId").value(dept));
        mvc.perform(delete("/api/departments/" + dept)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("referenced")));
    }

    @Test
    void doctorCrudAndFilters() throws Exception {
        long dept = idOf(postJson("/api/departments", department("Ortho-" + unique())));
        String email = unique() + "@example.com";
        long id = idOf(postJson("/api/doctors", doctor(email, dept)));

        mvc.perform(get("/api/doctors/" + id)).andExpect(jsonPath("$.fullName").value("Dr. Ravi Kumar"))
                .andExpect(jsonPath("$.available").value(true));

        Map<String, Object> changed = doctor(email, dept);
        changed.put("specialization", "Orthopedics");
        changed.put("available", false);
        putJson("/api/doctors/" + id, changed).andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mvc.perform(get("/api/doctors").param("departmentId", "" + dept).param("available", "false")
                        .param("specialization", "ortho"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/doctors").param("departmentId", "" + dept).param("available", "true"))
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(delete("/api/doctors/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/doctors/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void doctorValidation() throws Exception {
        Map<String, Object> bad = doctor("bad", null);
        bad.put("specialization", "");
        bad.put("available", null);
        postJson("/api/doctors", bad).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.specialization").exists())
                .andExpect(jsonPath("$.fieldErrors.available").exists());

        Map<String, Object> badTimes = doctor(unique() + "@example.com", null);
        badTimes.put("availableFrom", "18:00");
        badTimes.put("availableTo", "09:00");
        postJson("/api/doctors", badTimes).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("before end time")));

        postJson("/api/doctors", doctor(unique() + "@example.com", 999999L)).andExpect(status().isNotFound());
    }

    @Test
    void duplicateDoctorEmailRejected() throws Exception {
        String email = unique() + "@example.com";
        postJson("/api/doctors", doctor(email, null)).andExpect(status().isCreated());
        postJson("/api/doctors", doctor(email, null)).andExpect(status().isConflict());
    }
}
