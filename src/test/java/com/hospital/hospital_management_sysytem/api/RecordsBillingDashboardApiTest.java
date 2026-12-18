package com.hospital.hospital_management_sysytem.api;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RecordsBillingDashboardApiTest extends ApiTestSupport {

    private Map<String, Object> record(long patientId, Long doctorId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("patientId", patientId);
        m.put("doctorId", doctorId);
        m.put("visitDate", LocalDate.now().toString());
        m.put("diagnosis", "Seasonal flu");
        m.put("treatment", "Rest");
        m.put("prescription", "Paracetamol");
        return m;
    }

    private Map<String, Object> bill(long patientId, String amount) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("patientId", patientId);
        m.put("description", "Consultation");
        m.put("amount", amount);
        return m;
    }

    @Test
    void medicalRecordCrud() throws Exception {
        long p = createPatient();
        long d = createDoctor();
        long id = idOf(postJson("/api/medical-records", record(p, d)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientName").value("Asha Rao"))
                .andExpect(jsonPath("$.doctorName").value("Dr. Ravi Kumar")));

        Map<String, Object> changed = record(p, null);
        changed.put("diagnosis", "Migraine");
        putJson("/api/medical-records/" + id, changed).andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnosis").value("Migraine"))
                .andExpect(jsonPath("$.doctorId").doesNotExist());

        mvc.perform(get("/api/medical-records").param("patientId", "" + p).param("q", "migr"))
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(delete("/api/medical-records/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/medical-records/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void medicalRecordValidation() throws Exception {
        Map<String, Object> bad = record(createPatient(), null);
        bad.put("diagnosis", "");
        bad.put("visitDate", "2999-01-01");
        postJson("/api/medical-records", bad).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.diagnosis").exists())
                .andExpect(jsonPath("$.fieldErrors.visitDate").exists());
        postJson("/api/medical-records", record(999999L, null)).andExpect(status().isNotFound());
    }

    @Test
    void billCrudPayAndFilter() throws Exception {
        long p = createPatient();
        long id = idOf(postJson("/api/bills", bill(p, "1500.50")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.billDate").value(LocalDate.now().toString())));

        mvc.perform(get("/api/bills").param("patientId", "" + p).param("status", "PENDING"))
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(patch("/api/bills/" + id + "/pay")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(get("/api/bills").param("patientId", "" + p).param("status", "PENDING"))
                .andExpect(jsonPath("$", hasSize(0)));

        putJson("/api/bills/" + id, bill(p, "2000.00")).andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(2000.00))
                .andExpect(jsonPath("$.status").value("PAID"));

        mvc.perform(delete("/api/bills/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/bills/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void billValidation() throws Exception {
        long p = createPatient();
        postJson("/api/bills", bill(p, "0")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());
        postJson("/api/bills", bill(p, "10.123")).andExpect(status().isBadRequest());
        postJson("/api/bills", Map.of("description", "x")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.patientId").exists())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());
        mvc.perform(patch("/api/bills/999999/pay")).andExpect(status().isNotFound());
    }

    @Test
    void billAppointmentMustBelongToPatient() throws Exception {
        long p = createPatient();
        long other = createPatient();
        long d = createDoctor();
        long appt = idOf(postJson("/api/appointments",
                appointment(p, d, java.time.LocalDateTime.now().plusDays(3))));
        Map<String, Object> b = bill(other, "10.00");
        b.put("appointmentId", appt);
        postJson("/api/bills", b).andExpect(status().isBadRequest());
        b.put("patientId", p);
        postJson("/api/bills", b).andExpect(status().isCreated()).andExpect(jsonPath("$.appointmentId").value(appt));
    }

    @Test
    void dashboardReflectsData() throws Exception {
        long p = createPatient();
        createDoctor();
        long id = idOf(postJson("/api/bills", bill(p, "100.00")));
        mvc.perform(patch("/api/bills/" + id + "/pay"));

        mvc.perform(get("/api/dashboard")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPatients", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.totalDoctors", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.revenueCollected", greaterThanOrEqualTo(100.0)))
                .andExpect(jsonPath("$.appointmentsByStatus.SCHEDULED").exists())
                .andExpect(jsonPath("$.recentAppointments").isArray());
    }

    @Test
    void healthEndpointIsUpAndUnknownApiPathIs404() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/nothing")).andExpect(status().isNotFound());
        mvc.perform(patch("/api/patients")).andExpect(status().isMethodNotAllowed());
    }
}
