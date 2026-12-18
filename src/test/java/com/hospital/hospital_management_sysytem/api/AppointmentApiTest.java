package com.hospital.hospital_management_sysytem.api;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AppointmentApiTest extends ApiTestSupport {

    private LocalDateTime nextWeek() {
        return LocalDateTime.now().plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
    }

    @Test
    void bookUpdateCancelDelete() throws Exception {
        long p = createPatient();
        long d = createDoctor();
        long id = idOf(postJson("/api/appointments", appointment(p, d, nextWeek())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.patientName").value("Asha Rao")));

        Map<String, Object> changed = appointment(p, d, nextWeek().plusHours(2));
        changed.put("status", "COMPLETED");
        putJson("/api/appointments/" + id, changed).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mvc.perform(patch("/api/appointments/" + id + "/cancel")).andExpect(status().isConflict());

        long id2 = idOf(postJson("/api/appointments", appointment(p, d, nextWeek().plusDays(1))));
        mvc.perform(patch("/api/appointments/" + id2 + "/cancel")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        putJson("/api/appointments/" + id2, appointment(p, d, nextWeek().plusDays(2))).andExpect(status().isConflict());

        mvc.perform(delete("/api/appointments/" + id2)).andExpect(status().isNoContent());
        mvc.perform(get("/api/appointments/" + id2)).andExpect(status().isNotFound());
    }

    @Test
    void filtersWork() throws Exception {
        long p = createPatient();
        long d = createDoctor();
        LocalDateTime when = nextWeek();
        postJson("/api/appointments", appointment(p, d, when)).andExpect(status().isCreated());

        mvc.perform(get("/api/appointments").param("doctorId", "" + d).param("date", when.toLocalDate().toString())
                        .param("status", "SCHEDULED"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/appointments").param("patientId", "" + p).param("status", "CANCELLED"))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/appointments").param("q", "ravi").param("patientId", "" + p))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/appointments").param("date", "not-a-date")).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidBookings() throws Exception {
        long p = createPatient();
        long d = createDoctor();

        postJson("/api/appointments", appointment(p, d, LocalDateTime.now().minusDays(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("future")));

        postJson("/api/appointments", Map.of("reason", "x")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.patientId").exists())
                .andExpect(jsonPath("$.fieldErrors.doctorId").exists())
                .andExpect(jsonPath("$.fieldErrors.appointmentDateTime").exists());

        postJson("/api/appointments", appointment(999999L, d, nextWeek())).andExpect(status().isNotFound());
        postJson("/api/appointments", appointment(p, 999999L, nextWeek())).andExpect(status().isNotFound());
    }

    @Test
    void preventsDoubleBookingAndUnavailableDoctors() throws Exception {
        long p = createPatient();
        long d = createDoctor();
        postJson("/api/appointments", appointment(p, d, nextWeek())).andExpect(status().isCreated());
        postJson("/api/appointments", appointment(p, d, nextWeek().plusMinutes(15))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already has an appointment")));
        postJson("/api/appointments", appointment(p, d, nextWeek().plusMinutes(30))).andExpect(status().isCreated());

        Map<String, Object> off = doctor(unique() + "@example.com", null);
        off.put("available", false);
        long offDoc = idOf(postJson("/api/doctors", off));
        postJson("/api/appointments", appointment(p, offDoc, nextWeek())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("not available")));
    }

    @Test
    void patientWithAppointmentsCannotBeDeleted() throws Exception {
        long p = createPatient();
        long d = createDoctor();
        postJson("/api/appointments", appointment(p, d, nextWeek())).andExpect(status().isCreated());
        mvc.perform(delete("/api/patients/" + p)).andExpect(status().isConflict());
    }
}
