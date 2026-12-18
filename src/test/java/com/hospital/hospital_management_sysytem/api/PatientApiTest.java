package com.hospital.hospital_management_sysytem.api;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientApiTest extends ApiTestSupport {

    @Test
    void crudLifecycle() throws Exception {
        String email = unique() + "@example.com";
        long id = idOf(postJson("/api/patients", patient(email)));

        mvc.perform(get("/api/patients/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value(email));

        Map<String, Object> changed = patient(email);
        changed.put("firstName", "Meera");
        putJson("/api/patients/" + id, changed)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Meera"));

        mvc.perform(get("/api/patients")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + id + ")]", hasSize(1)));

        mvc.perform(delete("/api/patients/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/patients/" + id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Patient not found with id " + id));
    }

    @Test
    void searchAndFilter() throws Exception {
        String tag = "Zed" + unique();
        Map<String, Object> p = patient(unique() + "@example.com");
        p.put("lastName", tag);
        long id = idOf(postJson("/api/patients", p));

        mvc.perform(get("/api/patients").param("q", tag.toLowerCase()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/patients").param("q", tag).param("gender", "MALE"))
                .andExpect(jsonPath("$", hasSize(0)));
        // wildcard characters are treated literally, not as SQL patterns
        mvc.perform(get("/api/patients").param("q", "%'; DROP TABLE patients;--"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/patients").param("gender", "ROBOT")).andExpect(status().isBadRequest());
    }

    @Test
    void validationErrorsAreReportedPerField() throws Exception {
        Map<String, Object> bad = patient("not-an-email");
        bad.put("firstName", "");
        bad.put("phone", "abc");
        bad.put("dateOfBirth", "2999-01-01");
        bad.put("bloodGroup", "Z+");
        postJson("/api/patients", bad)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Validation failed")))
                .andExpect(jsonPath("$.fieldErrors.firstName").value("First name is required"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.dateOfBirth").exists())
                .andExpect(jsonPath("$.fieldErrors.bloodGroup").exists());
    }

    @Test
    void malformedBodyAndUnknownIdsAreHandled() throws Exception {
        mvc.perform(post("/api/patients").contentType("application/json").content("{bad json"))
                .andExpect(status().isBadRequest());
        Map<String, Object> badEnum = patient(null);
        badEnum.put("gender", "ROBOT");
        postJson("/api/patients", badEnum).andExpect(status().isBadRequest());
        putJson("/api/patients/999999", patient(null)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/patients/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/patients/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        String email = unique() + "@example.com";
        postJson("/api/patients", patient(email)).andExpect(status().isCreated());
        postJson("/api/patients", patient(email.toUpperCase())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already exists")));
    }
}
