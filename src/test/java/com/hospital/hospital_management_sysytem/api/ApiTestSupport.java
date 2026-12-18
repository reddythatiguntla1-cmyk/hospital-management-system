package com.hospital.hospital_management_sysytem.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Base for integration tests: full Spring context, H2 database, each test rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper json;

    protected ResultActions postJson(String url, Object body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected ResultActions putJson(String url, Object body) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected long idOf(ResultActions r) throws Exception {
        JsonNode n = json.readTree(r.andReturn().getResponse().getContentAsString());
        return n.get("id").asLong();
    }

    protected static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    protected static Map<String, Object> patient(String email) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("firstName", "Asha");
        m.put("lastName", "Rao");
        m.put("email", email);
        m.put("phone", "+91 98765 43210");
        m.put("dateOfBirth", "1990-05-20");
        m.put("gender", "FEMALE");
        m.put("bloodGroup", "O+");
        m.put("address", "12 MG Road");
        return m;
    }

    protected static Map<String, Object> doctor(String email, Long departmentId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("firstName", "Ravi");
        m.put("lastName", "Kumar");
        m.put("email", email);
        m.put("phone", "9876543210");
        m.put("specialization", "Cardiology");
        m.put("qualification", "MD");
        m.put("availableDays", "Mon-Fri");
        m.put("availableFrom", "00:00");
        m.put("availableTo", "23:59");
        m.put("available", true);
        m.put("departmentId", departmentId);
        return m;
    }

    protected static Map<String, Object> department(String name) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("description", "Heart care");
        m.put("location", "Block A");
        return m;
    }

    protected long createPatient() throws Exception {
        return idOf(postJson("/api/patients", patient(unique() + "@example.com")));
    }

    protected long createDoctor() throws Exception {
        return idOf(postJson("/api/doctors", doctor(unique() + "@example.com", null)));
    }

    protected static Map<String, Object> appointment(long patientId, long doctorId, LocalDateTime when) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("patientId", patientId);
        m.put("doctorId", doctorId);
        m.put("appointmentDateTime", when.withNano(0).toString());
        m.put("reason", "Checkup");
        return m;
    }
}
