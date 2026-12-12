package kh.gov.moh.camhealth.controller;

import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import kh.gov.moh.camhealth.service.CamdxSandboxService;
import kh.gov.moh.camhealth.service.MemberProfileAssembler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class MemberController {

    private final CitizenMemberRepository memberRepo;
    private final MedicalBillRepository billRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final AccessAuditLogRepository auditRepo;
    private final UserSettingsRepository settingsRepo;
    private final MemberProfileAssembler assembler;
    private final CamdxSandboxService camdxService;

    public MemberController(
            CitizenMemberRepository memberRepo,
            MedicalBillRepository billRepo,
            PrescriptionRepository prescriptionRepo,
            AccessAuditLogRepository auditRepo,
            UserSettingsRepository settingsRepo,
            MemberProfileAssembler assembler,
            CamdxSandboxService camdxService
    ) {
        this.memberRepo = memberRepo;
        this.billRepo = billRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.auditRepo = auditRepo;
        this.settingsRepo = settingsRepo;
        this.assembler = assembler;
        this.camdxService = camdxService;
    }

    @GetMapping("/members")
    public Map<String, Object> getAllMembers() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (CitizenMember m : memberRepo.findAll()) {
            result.put(m.getId(), assembler.toProfileMap(m));
        }
        return result;
    }

    @GetMapping("/members/{id}")
    public ResponseEntity<Map<String, Object>> getMember(@PathVariable String id) {
        return memberRepo.findById(id)
                .map(m -> ResponseEntity.ok(assembler.toProfileMap(m)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/care-circle/request-access")
    public Map<String, Object> requestCareCircleAccess(@RequestBody Map<String, String> body) {
        String query = body.getOrDefault("query", "").trim();
        Map<String, Object> res = new LinkedHashMap<>();
        if (query.isEmpty()) {
            res.put("granted", false);
            res.put("message", "Please enter a National ID or Health ID (e.g. PERSON-0025) to send a consent request.");
            return res;
        }

        String camdxNote = "";
        if (query.toUpperCase().startsWith("PERSON-")) {
            Map<String, Object> person = camdxService.fetchPerson(query.toUpperCase());
            if (!person.isEmpty()) {
                camdxNote = " [CamDX Found: " + person.get("full_name") + " • Identity: " + person.get("identity_status") + "]";
            }
        }

        res.put("granted", false);
        res.put("status", "PENDING_CAMDIGIKEY_CONSENT");
        res.put("message", "Access Locked: \"" + query + "\"" + camdxNote + " has NOT granted caregiver authorisation yet. A consent request has been sent to their CamDigiKey / mobile app.");

        auditRepo.save(new AccessAuditLog(
                "sokha",
                "MoH Consent Gateway",
                "Care Circle Access Request",
                "Requested caregiver consent for \"" + query + "\"" + camdxNote,
                "Just now",
                System.currentTimeMillis()
        ));
        return res;
    }

    @PostMapping("/bills/{id}/pay-khqr")
    public ResponseEntity<MedicalBill> payBillViaKhqr(@PathVariable String id) {
        return billRepo.findById(id).map(bill -> {
            bill.setPaid(true);
            bill.setKhqrRef("KHQR-" + (100000 + (System.currentTimeMillis() % 900000)));
            MedicalBill saved = billRepo.save(bill);

            auditRepo.save(new AccessAuditLog(
                    saved.getMemberId(),
                    saved.getHospital(),
                    saved.getHospital() + " • Bakong KHQR",
                    "Paid " + saved.getAmount() + " for " + saved.getDescription() + " (" + saved.getKhqrRef() + ")",
                    "Just now",
                    System.currentTimeMillis()
            ));

            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/prescriptions/{id}/refill")
    public ResponseEntity<Prescription> requestRefill(@PathVariable Long id) {
        return prescriptionRepo.findById(id).map(p -> {
            if (p.getRefills() > 0 && !p.isRefillRequested()) {
                p.setRefills(p.getRefills() - 1);
            }
            p.setRefillRequested(true);
            Prescription saved = prescriptionRepo.save(p);

            auditRepo.save(new AccessAuditLog(
                    saved.getMemberId(),
                    saved.getHospital(),
                    saved.getHospital() + " • Pharmacy Hub",
                    "Prescription refill requested for " + saved.getName(),
                    "Just now",
                    System.currentTimeMillis()
            ));

            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/audit-logs")
    public List<AccessAuditLog> getAuditLogs(@RequestParam(required = false) String memberId) {
        if (memberId != null && !memberId.isEmpty()) {
            return auditRepo.findByMemberIdOrderByCreatedAtDesc(memberId);
        }
        return auditRepo.findAllByOrderByCreatedAtDesc();
    }

    @GetMapping("/settings")
    public Map<String, Object> getSettings(@RequestParam(defaultValue = "bopha.chan@gmail.com") String email) {
        UserSettings s = settingsRepo.findById(email).orElseGet(() ->
                settingsRepo.findAll().stream().findFirst().orElse(new UserSettings())
        );
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("settings", s);
        res.put("auditLogs", auditRepo.findAllByOrderByCreatedAtDesc());
        res.put("hotlines", Arrays.asList(
                mapOf("Emergency Ambulance: 119", "24/7 nationwide medical emergency dispatch"),
                mapOf("Ministry of Health (MoH): 115", "Public health guidance and disease reporting"),
                mapOf("NSSF Support Center: 1286", "Social security & hospital coverage inquiries")
        ));
        return res;
    }

    @PatchMapping("/settings")
    public UserSettings updateSettings(@RequestBody UserSettings incoming) {
        String email = incoming.getEmail() != null ? incoming.getEmail() : "bopha.chan@gmail.com";
        UserSettings s = settingsRepo.findById(email).orElse(new UserSettings());
        s.setEmail(email);
        if (incoming.getBoundPhone() != null) s.setBoundPhone(incoming.getBoundPhone());
        s.setKhmerLang(incoming.isKhmerLang());
        s.setBiometricLock(incoming.isBiometricLock());
        s.setVoiceAlerts(incoming.isVoiceAlerts());
        s.setLargeText(incoming.isLargeText());
        s.setQueueAlerts(incoming.isQueueAlerts());
        s.setFamilyAlerts(incoming.isFamilyAlerts());
        return settingsRepo.save(s);
    }

    private Map<String, String> mapOf(String title, String sub) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("title", title);
        m.put("sub", sub);
        return m;
    }
}
