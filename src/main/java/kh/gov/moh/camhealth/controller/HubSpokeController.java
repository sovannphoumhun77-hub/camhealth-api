package kh.gov.moh.camhealth.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import kh.gov.moh.camhealth.service.HubExchangeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Bakong-style Spoke Exchange API for hospitals that run their own local HIS servers
 * (e.g. Hospital A on :8081 and Hospital B on :8082) connecting to the MoH Central Hub (:8080).
 */
@RestController
@RequestMapping("/api/hub")
@Tag(name = "Bakong Spoke Exchange", description = "Standard MoH Hub endpoints used by dedicated Hospital A / B servers")
@SecurityRequirement(name = "HospitalId")
@SecurityRequirement(name = "HospitalKey")
public class HubSpokeController {

    private final HospitalRepository hospitalRepo;
    private final CitizenMemberRepository memberRepo;
    private final MedicalRecordRepository recordRepo;
    private final AccessAuditLogRepository auditRepo;
    private final HospitalReferralRepository referralRepo;
    private final HubExchangeService exchangeService;

    public HubSpokeController(
            HospitalRepository hospitalRepo,
            CitizenMemberRepository memberRepo,
            MedicalRecordRepository recordRepo,
            AccessAuditLogRepository auditRepo,
            HospitalReferralRepository referralRepo,
            HubExchangeService exchangeService
    ) {
        this.hospitalRepo = hospitalRepo;
        this.memberRepo = memberRepo;
        this.recordRepo = recordRepo;
        this.auditRepo = auditRepo;
        this.referralRepo = referralRepo;
        this.exchangeService = exchangeService;
    }

    private Optional<Hospital> authenticateSpoke(String hospitalId, String hospitalKey) {
        if (hospitalId == null || hospitalKey == null) return Optional.empty();
        return hospitalRepo.findById(hospitalId.trim())
                .filter(h -> h.getSpokeKey() != null && h.getSpokeKey().equals(hospitalKey.trim()));
    }

    @GetMapping("/nodes")
    public List<Hospital> listConnectedNodes() {
        return hospitalRepo.findAll();
    }

    @PostMapping("/spoke/register")
    public ResponseEntity<Map<String, Object>> registerHospitalNode(
            @RequestHeader(value = "X-Hospital-Id", required = false) String hospitalId,
            @RequestHeader(value = "X-Hospital-Key", required = false) String hospitalKey,
            @RequestBody(required = false) Map<String, String> body
    ) {
        Optional<Hospital> opt = authenticateSpoke(hospitalId, hospitalKey);
        if (!opt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Collections.singletonMap("error", "Invalid X-Hospital-Id or X-Hospital-Key"));
        }

        Hospital h = opt.get();
        String nodeUrl = body != null ? body.getOrDefault("nodeUrl", h.getNodeUrl()) : h.getNodeUrl();
        h.setNodeMode("DEDICATED_SERVER");
        h.setNodeUrl(nodeUrl);
        h.setNodeOnline(true);
        h.setLastSyncLabel("Registered Dedicated Server (" + (nodeUrl != null ? nodeUrl : "Spoke") + ")");
        Hospital saved = hospitalRepo.save(h);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", "REGISTERED");
        out.put("hub", "MoH Central Hub (CamHealth)");
        out.put("hospital", saved);
        return ResponseEntity.ok(out);
    }

    @GetMapping("/spoke/patients/{query}")
    public ResponseEntity<?> pullSharedPatient(
            @RequestHeader(value = "X-Hospital-Id", required = false) String hospitalId,
            @RequestHeader(value = "X-Hospital-Key", required = false) String hospitalKey,
            @PathVariable String query,
            @RequestParam(defaultValue = "Hospital Spoke Server") String actor
    ) {
        Optional<Hospital> opt = authenticateSpoke(hospitalId, hospitalKey);
        if (!opt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Collections.singletonMap("error", "Invalid X-Hospital-Id or X-Hospital-Key"));
        }

        Hospital h = opt.get();
        h.setLastSyncLabel("Pulled EHR " + query + " • Just now");
        hospitalRepo.save(h);

        return exchangeService.lookupCitizenWithAudit(query, h.getName(), actor, "Spoke Server Sync")
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/spoke/encounters")
    public ResponseEntity<?> publishEncounter(
            @RequestHeader(value = "X-Hospital-Id", required = false) String hospitalId,
            @RequestHeader(value = "X-Hospital-Key", required = false) String hospitalKey,
            @RequestBody Map<String, String> body
    ) {
        Optional<Hospital> opt = authenticateSpoke(hospitalId, hospitalKey);
        if (!opt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Collections.singletonMap("error", "Invalid X-Hospital-Id or X-Hospital-Key"));
        }

        Hospital h = opt.get();
        String patientQuery = body.getOrDefault("healthId", body.getOrDefault("personId", "")).trim();
        Optional<CitizenMember> found = exchangeService.findOrImportCitizen(patientQuery);
        if (!found.isPresent()) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("error", "Patient not found in MoH/CamDX"));
        }

        CitizenMember m = found.get();
        String diagnosis = body.getOrDefault("diagnosis", "Outpatient Consultation");
        String doctor = body.getOrDefault("doctor", h.getDoctor());
        String note = body.getOrDefault("note", "Published by " + h.getName() + " server node");
        String date = body.getOrDefault("date", "12 Dec 2026");

        MedicalRecord savedRec = recordRepo.save(new MedicalRecord(m.getId(), date, diagnosis, doctor, h.getName(), note));
        h.setLastSyncLabel("Published encounter • Just now");
        hospitalRepo.save(h);

        auditRepo.save(new AccessAuditLog(
                m.getId(),
                h.getName(),
                h.getName() + " • Server Sync",
                doctor + " published diagnosis \"" + diagnosis + "\" from dedicated hospital server",
                "Just now",
                System.currentTimeMillis()
        ));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("syncedToHub", true);
        out.put("hospital", h.getName());
        out.put("record", savedRec);
        out.put("citizenHealthId", m.getHealthId());
        return ResponseEntity.ok(out);
    }

    @GetMapping("/spoke/referrals")
    public ResponseEntity<?> listHospitalReferrals(
            @RequestHeader(value = "X-Hospital-Id", required = false) String hospitalId,
            @RequestHeader(value = "X-Hospital-Key", required = false) String hospitalKey
    ) {
        Optional<Hospital> opt = authenticateSpoke(hospitalId, hospitalKey);
        if (!opt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Collections.singletonMap("error", "Invalid X-Hospital-Id or X-Hospital-Key"));
        }
        String hid = opt.get().getId();
        return ResponseEntity.ok(referralRepo.findByFromHospitalIdOrToHospitalIdOrderByCreatedAtDesc(hid, hid));
    }

    @PostMapping("/spoke/referrals")
    public ResponseEntity<?> sendSpokeReferral(
            @RequestHeader(value = "X-Hospital-Id", required = false) String hospitalId,
            @RequestHeader(value = "X-Hospital-Key", required = false) String hospitalKey,
            @RequestBody Map<String, String> body
    ) {
        Optional<Hospital> opt = authenticateSpoke(hospitalId, hospitalKey);
        if (!opt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Collections.singletonMap("error", "Invalid X-Hospital-Id or X-Hospital-Key"));
        }

        Hospital fromHosp = opt.get();
        Hospital toHosp = hospitalRepo.findById(body.getOrDefault("toHospitalId", "FACILITY-0008")).orElse(null);
        CitizenMember member = exchangeService.findOrImportCitizen(body.getOrDefault("healthId", body.getOrDefault("memberId", "sokha"))).orElse(null);
        if (toHosp == null || member == null) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("error", "Invalid target hospital or patient"));
        }

        HospitalReferral saved = exchangeService.createReferralAndAudit(
                member,
                fromHosp,
                toHosp,
                body.getOrDefault("urgency", "Urgent"),
                body.getOrDefault("specialty", toHosp.getSpecialty()),
                body.getOrDefault("reason", "Bakong-style Spoke Referral from " + fromHosp.getName())
        );
        return ResponseEntity.ok(saved);
    }

    @PatchMapping("/spoke/referrals/{id}")
    public ResponseEntity<?> respondSpokeReferral(
            @RequestHeader(value = "X-Hospital-Id", required = false) String hospitalId,
            @RequestHeader(value = "X-Hospital-Key", required = false) String hospitalKey,
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        Optional<Hospital> opt = authenticateSpoke(hospitalId, hospitalKey);
        if (!opt.isPresent()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Collections.singletonMap("error", "Invalid X-Hospital-Id or X-Hospital-Key"));
        }
        String status = body.getOrDefault("status", "Accepted");
        return exchangeService.respondReferralAndAudit(id, status)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
