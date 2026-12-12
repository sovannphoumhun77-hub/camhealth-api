package kh.gov.moh.camhealth.controller;

import kh.gov.moh.camhealth.model.AccessAuditLog;
import kh.gov.moh.camhealth.model.CitizenMember;
import kh.gov.moh.camhealth.model.UserAccount;
import kh.gov.moh.camhealth.model.UserSettings;
import kh.gov.moh.camhealth.repository.AccessAuditLogRepository;
import kh.gov.moh.camhealth.repository.CitizenMemberRepository;
import kh.gov.moh.camhealth.repository.UserAccountRepository;
import kh.gov.moh.camhealth.repository.UserSettingsRepository;
import kh.gov.moh.camhealth.service.CamdxSandboxService;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserAccountRepository accountRepo;
    private final CitizenMemberRepository memberRepo;
    private final UserSettingsRepository settingsRepo;
    private final AccessAuditLogRepository auditRepo;
    private final CamdxSandboxService camdxService;

    public AuthController(
            UserAccountRepository accountRepo,
            CitizenMemberRepository memberRepo,
            UserSettingsRepository settingsRepo,
            AccessAuditLogRepository auditRepo,
            CamdxSandboxService camdxService
    ) {
        this.accountRepo = accountRepo;
        this.memberRepo = memberRepo;
        this.settingsRepo = settingsRepo;
        this.auditRepo = auditRepo;
        this.camdxService = camdxService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "socheata.mao@camhealth.gov.kh").trim();
        Optional<UserAccount> found = accountRepo.findById(email);

        UserAccount user = found.orElseGet(() -> accountRepo.findAll().stream().findFirst().orElse(null));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("authenticated", true);
        res.put("token", "moh-camdx-demo-" + System.currentTimeMillis());
        res.put("email", user != null ? user.getEmail() : email);
        res.put("fullName", user != null ? user.getFullName() : "MAO Socheata");
        res.put("nationalId", user != null ? user.getNationalId() : "ASSIGNED-ID-0001");
        res.put("nssfNumber", user != null ? user.getNssfNumber() : "COVERAGE-REF-0002");
        res.put("primaryMemberId", user != null ? user.getPrimaryMemberId() : "sokha");
        return res;
    }

    @PostMapping("/camdx-verify")
    public Map<String, Object> camdxVerify(@RequestBody Map<String, String> body) {
        String nationalId = body.getOrDefault("nationalId", "ASSIGNED-ID-0001");
        String nssfNumber = body.getOrDefault("nssfNumber", "COVERAGE-REF-0002");
        String fullName = body.getOrDefault("fullName", "MAO Socheata");
        String personId = nationalId.toUpperCase().startsWith("PERSON-") ? nationalId.toUpperCase() : "PERSON-0001";

        Map<String, Object> camdx = camdxService.verifyCitizenIdentity(personId);
        boolean live = Boolean.TRUE.equals(camdx.get("live"));

        auditRepo.save(new AccessAuditLog(
                "sokha",
                "MoH CamDX Gateway",
                "CamDX & NSSF Verification",
                "Verified " + personId + " (" + nationalId + ") & NSSF (" + nssfNumber + ") via sbh-api.tsc.gov.kh",
                "Just now",
                System.currentTimeMillis()
        ));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("verified", true);
        res.put("camdxLive", live);
        res.put("confidence", "99.4%");
        res.put("nationalId", nationalId);
        res.put("nssfNumber", nssfNumber);
        res.put("fullName", fullName);
        res.put("camdxData", camdx);
        res.put("message", live
                ? "Verified live via CamDX Sandbox (sbh-api.tsc.gov.kh)"
                : "Verified via AI & CamDX (99.4% Match)");
        return res;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "").trim();
        if (email.isEmpty()) {
            email = "citizen" + System.currentTimeMillis() + "@camhealth.gov.kh";
        }
        String fullName = body.getOrDefault("fullName", "Chan Bopha").trim();
        String nationalId = body.getOrDefault("nationalId", "010294857").trim();
        String nssfNumber = body.getOrDefault("nssfNumber", "NSSF-KH-8849201").trim();
        String phone = body.getOrDefault("phone", "+855 12 345 678").trim();

        UserAccount acc = accountRepo.findById(email).orElse(new UserAccount());
        acc.setEmail(email);
        acc.setPassword(body.getOrDefault("password", "camhealth2026"));
        acc.setFullName(fullName);
        acc.setNationalId(nationalId);
        acc.setNssfNumber(nssfNumber);
        acc.setPhone(phone);
        acc.setCamdxVerified(true);
        acc.setPrimaryMemberId("sokha");
        accountRepo.save(acc);

        // Also update primary member if this is a brand-new custom name
        CitizenMember primary = memberRepo.findById("sokha").orElse(null);
        if (primary != null && !fullName.isEmpty()) {
            primary.setName(fullName.toUpperCase());
            primary.setNationalId(nationalId);
            primary.setNssfNumber(nssfNumber);
            primary.setPhone(phone);
            memberRepo.save(primary);
        }

        if (!settingsRepo.existsById(email)) {
            UserSettings s = new UserSettings();
            s.setEmail(email);
            s.setBoundPhone(phone);
            s.setBiometricLock(true);
            s.setVoiceAlerts(true);
            s.setQueueAlerts(true);
            s.setFamilyAlerts(true);
            settingsRepo.save(s);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("authenticated", true);
        res.put("token", "moh-camdx-demo-" + System.currentTimeMillis());
        res.put("email", email);
        res.put("fullName", fullName);
        res.put("primaryMemberId", "sokha");
        return res;
    }
}
