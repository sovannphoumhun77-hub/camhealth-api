package kh.gov.moh.camhealth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:camhealth_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CamHealthApiApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void seedDataAndMobileEndpointsWork() throws Exception {
        mockMvc.perform(get("/api/hospitals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))))
                .andExpect(jsonPath("$[*].id", hasItem("FACILITY-0001")))
                .andExpect(jsonPath("$[*].id", hasItem("FACILITY-0008")));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title", is("CamHealth MoH Central Hub API")));

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userName", equalToIgnoringCase("Mao Socheata")))
                .andExpect(jsonPath("$.healthFeed", hasSize(3)))
                .andExpect(jsonPath("$.environment.province", is("Phnom Penh")))
                .andExpect(jsonPath("$.exchangeRate.currency", is("USD/KHR")));

        mockMvc.perform(get("/api/open-data/national-health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospitalDatasetId", is("pd_6768d9b031140500019758c4")));

        mockMvc.perform(get("/api/open-data/verify-signatures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));

        mockMvc.perform(get("/api/open-data/social-protection"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPoorCoverages", isA(java.util.List.class)))
                .andExpect(jsonPath("$.geoAreas", isA(java.util.List.class)))
                .andExpect(jsonPath("$.nssfPaymentStatuses", isA(java.util.List.class)));

        mockMvc.perform(get("/api/open-data/social-protection/PERSON-0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nssfEligible", is(true)))
                .andExpect(jsonPath("$.idPoorEligible", is(true)))
                .andExpect(jsonPath("$.hefEligible", is(true)));

        mockMvc.perform(post("/api/auth/camdx-verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"personId\":\"PERSON-0001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified", is(true)))
                .andExpect(jsonPath("$.nationalId", is("ASSIGNED-ID-0001")));

        mockMvc.perform(get("/api/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sokha.healthId", is("PERSON-0001")))
                .andExpect(jsonPath("$.sokha.bills[0].amountUsd", not(emptyOrNullString())))
                .andExpect(jsonPath("$.mother.healthId", is("PERSON-0116")))
                .andExpect(jsonPath("$.child.isChild", is(true)));
    }

    @Test
    void mobileBookingSyncsToHospitalPortalAndBack() throws Exception {
        // 1. Mobile app books an appointment
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberId\":\"sokha\",\"person\":\"Me\",\"hospitalId\":\"FACILITY-0001\",\"dateLabel\":\"Tue, 15 Dec\",\"time\":\"10:00 AM\",\"note\":\"Check BP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospital", is("Tonle Basak community clinic")))
                .andExpect(jsonPath("$.nssfFree", is(true)));

        // 2. Angular Hospital Portal sees it in Tonle Basak's queue
        mockMvc.perform(get("/api/portal/overview").param("hospitalId", "FACILITY-0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointments[0].note", is("Check BP")));

        // 3. Hospital Portal looks up citizen via CamDX (writes audit log)
        mockMvc.perform(post("/api/portal/patients/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"PERSON-0001\",\"hospitalName\":\"Tonle Basak community clinic\",\"actor\":\"Dr. KEO Sophea\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", equalToIgnoringCase("Mao Socheata")));

        // 4. Live CamDX MoI lookup auto-imports PERSON-0002 when sandbox API is reachable
        mockMvc.perform(post("/api/portal/patients/lookup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"PERSON-0002\",\"hospitalName\":\"Tonle Basak community clinic\",\"actor\":\"Dr. KEO Sophea\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.healthId", is("PERSON-0002")));

        // 5. Settings CamDX Access History reflects the lookup
        mockMvc.perform(get("/api/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hospitalName", is("Tonle Basak community clinic")));

        // 6. Inter-hospital cooperation: send referral, accept it (auto-books), and update hospital capacity
        mockMvc.perform(post("/api/portal/referrals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberId\":\"sokha\",\"fromHospitalId\":\"FACILITY-0001\",\"toHospitalId\":\"FACILITY-0008\",\"urgency\":\"Urgent\",\"specialty\":\"Internal Medicine\",\"reason\":\"ECG follow-up\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("Pending")));

        mockMvc.perform(patch("/api/portal/hospitals/FACILITY-0001/capacity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"waitTime\":\"~12 min\",\"availableBeds\":15,\"referralStatus\":\"OPEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waitTime", is("~12 min")))
                .andExpect(jsonPath("$.availableBeds", is(15)));

        mockMvc.perform(patch("/api/portal/referrals/1/respond")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Accepted\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("Accepted")));

        // 7. Patient directory & Hospital A -> Hospital B sickness continuity tracking
        mockMvc.perform(get("/api/portal/patients").param("hospitalId", "FACILITY-0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].healthId", not(emptyOrNullString())));

        mockMvc.perform(post("/api/portal/patients/register-visit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hospitalId\":\"FACILITY-0008\",\"healthIdOrNationalId\":\"PERSON-0001\",\"diagnosis\":\"Follow-up Hypertension Check\",\"doctor\":\"Dr. MoH Specialist\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visitedHospitals", hasItem("Tonle Basak community clinic")))
                .andExpect(jsonPath("$.visitedHospitals", hasItem("7 Makara referral hospital")))
                .andExpect(jsonPath("$.sicknessTimeline[0].title", is("Follow-up Hypertension Check")));

        // 8. Brand-new patient (PERSON-0005) walks into Hospital B with ONLY unique ID:
        //    Hospital B pulls Hospital A's prior CamDX clinical summary & adds new Hospital B diagnosis
        mockMvc.perform(post("/api/portal/patients/register-visit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hospitalId\":\"FACILITY-0008\",\"healthIdOrNationalId\":\"PERSON-0005\",\"diagnosis\":\"Acute Fever Transfer Check\",\"doctor\":\"Dr. MoH Specialist\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.healthId", is("PERSON-0005")))
                .andExpect(jsonPath("$.labs[0].name", not(emptyOrNullString())))
                .andExpect(jsonPath("$.meds[0].name", not(emptyOrNullString())))
                .andExpect(jsonPath("$.visitedHospitals", hasItem("Tonle Basak community clinic")))
                .andExpect(jsonPath("$.visitedHospitals", hasItem("7 Makara referral hospital")));

        // 9. Bakong Spoke Node API: reject invalid key, register Hospital A & B servers, exchange encounter
        mockMvc.perform(post("/api/hub/spoke/register")
                        .header("X-Hospital-Id", "FACILITY-0001")
                        .header("X-Hospital-Key", "WRONG-KEY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nodeUrl\":\"http://localhost:8081\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/hub/spoke/register")
                        .header("X-Hospital-Id", "FACILITY-0001")
                        .header("X-Hospital-Key", "CAMHEALTH-SPOKE-FAC-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nodeUrl\":\"http://localhost:8091\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hospital.nodeMode", is("DEDICATED_SERVER")))
                .andExpect(jsonPath("$.hospital.nodeUrl", is("http://localhost:8091")));

        mockMvc.perform(post("/api/hub/spoke/encounters")
                        .header("X-Hospital-Id", "FACILITY-0001")
                        .header("X-Hospital-Key", "CAMHEALTH-SPOKE-FAC-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"healthId\":\"PERSON-0005\",\"diagnosis\":\"Hospital A Spoke Lab Diagnosis\",\"doctor\":\"Dr. KEO Sophea\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncedToHub", is(true)));

        mockMvc.perform(get("/api/hub/spoke/patients/PERSON-0005")
                        .header("X-Hospital-Id", "FACILITY-0008")
                        .header("X-Hospital-Key", "CAMHEALTH-SPOKE-FAC-0008"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sicknessTimeline[0].title", is("Hospital A Spoke Lab Diagnosis")));
    }
}
