package kh.gov.moh.camhealth.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import kh.gov.moh.camhealth.service.CamdxSandboxService;
import kh.gov.moh.camhealth.service.DataEfOpenApiService;
import kh.gov.moh.camhealth.service.HubExchangeService;
import kh.gov.moh.camhealth.service.MemberProfileAssembler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/portal")
@Tag(name = "Hospital Web Portal", description = "Shared MoH Web Portal endpoints for hospitals & rural clinics")
public class PortalController {

    private final HospitalRepository hospitalRepo;
    private final AppointmentRepository appointmentRepo;
    private final CitizenMemberRepository memberRepo;
    private final MedicalRecordRepository recordRepo;
    private final LabReportRepository labRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final AccessAuditLogRepository auditRepo;
    private final MemberProfileAssembler assembler;
    private final DataEfOpenApiService dataEfService;
    private final HospitalReferralRepository referralRepo;
    private final MedicalAlertRepository alertRepo;
    private final CamdxSandboxService camdxService;
    private final HubExchangeService exchangeService;

    public PortalController(
            HospitalRepository hospitalRepo,
            AppointmentRepository appointmentRepo,
            CitizenMemberRepository memberRepo,
            MedicalRecordRepository recordRepo,
            LabReportRepository labRepo,
            PrescriptionRepository prescriptionRepo,
            AccessAuditLogRepository auditRepo,
            MemberProfileAssembler assembler,
            DataEfOpenApiService dataEfService,
            HospitalReferralRepository referralRepo,
            MedicalAlertRepository alertRepo,
            CamdxSandboxService camdxService,
            HubExchangeService exchangeService
    ) {
        this.hospitalRepo = hospitalRepo;
        this.appointmentRepo = appointmentRepo;
        this.memberRepo = memberRepo;
        this.recordRepo = recordRepo;
        this.labRepo = labRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.auditRepo = auditRepo;
        this.assembler = assembler;
        this.dataEfService = dataEfService;
        this.referralRepo = referralRepo;
        this.alertRepo = alertRepo;
        this.camdxService = camdxService;
        this.exchangeService = exchangeService;
    }

    @GetMapping("/overview")
    public Map<String, Object> getOverview(@RequestParam(required = false, defaultValue = "ALL") String hospitalId) {
        List<Appointment> appts = "ALL".equalsIgnoreCase(hospitalId)
                ? appointmentRepo.findAllByOrderByIdDesc()
                : appointmentRepo.findByHospitalIdOrderByIdDesc(hospitalId);

        long activeCount = appts.stream()
                .filter(a -> "Confirmed".equals(a.getStatus()) || "Doctor Updated".equals(a.getStatus()))
                .count();
        long checkedInCount = appts.stream().filter(Appointment::isCheckedIn).count();
        long nssfCount = appts.stream().filter(Appointment::isNssfFree).count();
        long refillRequests = prescriptionRepo.findAll().stream().filter(Prescription::isRefillRequested).count();

        List<HospitalReferral> referrals = "ALL".equalsIgnoreCase(hospitalId)
                ? referralRepo.findAllByOrderByCreatedAtDesc()
                : referralRepo.findByFromHospitalIdOrToHospitalIdOrderByCreatedAtDesc(hospitalId, hospitalId);
        long pendingReferrals = referrals.stream().filter(r -> "Pending".equals(r.getStatus())).count();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("hospitalId", hospitalId);
        res.put("hospitals", hospitalRepo.findAll());
        res.put("appointments", appts);
        res.put("referrals", referrals);
        res.put("patients", buildHospitalPatientRoster(hospitalId));
        res.put("stats", new LinkedHashMap<String, Object>() {{
            put("totalAppointments", appts.size());
            put("activeQueue", activeCount);
            put("checkedIn", checkedInCount);
            put("nssfCovered", nssfCount);
            put("sharedRecords", recordRepo.count());
            put("refillRequests", refillRequests);
            put("pendingReferrals", pendingReferrals);
        }});
        res.put("refills", prescriptionRepo.findAll().stream()
                .filter(Prescription::isRefillRequested)
                .collect(Collectors.toList()));
        res.put("auditLogs", auditRepo.findAllByOrderByCreatedAtDesc());
        res.put("nationalOpenData", dataEfService.getNationalHealthOpenData());
        res.put("socialProtection", camdxService.getNationalSocialProtectionSummary());
        return res;
    }

    @GetMapping("/patients")
    public List<Map<String, Object>> listHospitalPatients(@RequestParam(required = false, defaultValue = "ALL") String hospitalId) {
        return buildHospitalPatientRoster(hospitalId);
    }

    @PostMapping("/patients/register-visit")
    public ResponseEntity<Map<String, Object>> registerPatientVisit(@RequestBody Map<String, String> body) {
        String hospitalId = body.getOrDefault("hospitalId", "1");
        Hospital hospital = hospitalRepo.findById(hospitalId).orElse(hospitalRepo.findById("1").orElse(null));
        String hospitalName = hospital != null ? hospital.getName() : body.getOrDefault("hospitalName", "Calmette Hospital");

        String query = body.getOrDefault("healthIdOrNationalId", "").trim();
        CitizenMember member = query.isEmpty() ? null : exchangeService.findOrImportCitizen(query).orElse(null);

        if (member == null) {
            String fullName = body.getOrDefault("fullName", "").trim();
            if (fullName.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            String newId = "pat-" + (System.currentTimeMillis() % 100000);
            member = new CitizenMember();
            member.setId(newId);
            member.setLabel(fullName.split("\\s+")[0]);
            member.setHomeLabel(fullName);
            member.setSchedulePerson("Me");
            member.setScheduleTag(body.getOrDefault("coverage", "NSSF Member"));
            member.setName(fullName.toUpperCase());
            member.setKhmerName(body.getOrDefault("khmerName", fullName));
            member.setAge(body.getOrDefault("age", "32 yrs"));
            member.setGender(body.getOrDefault("gender", "Male"));
            member.setDob(body.getOrDefault("dob", "01 Jan 1994"));
            member.setHealthId("KHM-2026-" + (1000 + (System.currentTimeMillis() % 8999)));
            member.setNationalId(query.isEmpty() ? "010" + (100000 + (System.currentTimeMillis() % 899999)) : query);
            member.setNssfNumber(body.getOrDefault("nssfNumber", "NSSF-KH-" + (1000000 + (System.currentTimeMillis() % 899999))));
            member.setPhone(body.getOrDefault("phone", "+855 12 000 000"));
            member.setAddress(body.getOrDefault("address", "Phnom Penh"));
            member.setBlood(body.getOrDefault("blood", "O+"));
            member.setCoverage(body.getOrDefault("coverage", "NSSF Member"));
            member.setEmergency("Registered at " + hospitalName);
            member.setAuthBadge("Verified via MoH Hospital Portal");
            member.setChild(false);
            member.setMonthlyNote(hospitalName + " • Registered");
            member = memberRepo.save(member);
        }

        String diagnosis = body.getOrDefault("diagnosis", "").trim();
        String doctor = body.getOrDefault("doctor", hospital != null ? hospital.getDoctor() : "Dr. On-Call").trim();
        String note = body.getOrDefault("note", "Walk-in clinical intake registered via MoH Hub").trim();

        if (!diagnosis.isEmpty()) {
            recordRepo.save(new MedicalRecord(member.getId(), "12 Dec 2026", diagnosis, doctor, hospitalName, note));
        }

        Appointment appt = new Appointment();
        appt.setMemberId(member.getId());
        appt.setMemberName(member.getName());
        appt.setPerson(member.getSchedulePerson() != null ? member.getSchedulePerson() : "Me");
        appt.setHospitalId(hospital != null ? hospital.getId() : hospitalId);
        appt.setHospital(hospitalName);
        appt.setDoctor(doctor);
        appt.setSpecialty(hospital != null ? hospital.getSpecialty() : "General Care");
        appt.setRoom(hospital != null ? hospital.getRoom() : "Walk-In Desk");
        appt.setDateLabel("Today, 12 Dec");
        appt.setTime("Walk-In");
        appt.setStatus("Confirmed");
        appt.setNssfFree(hospital == null || hospital.isNssfFree());
        appt.setFeeText((hospital == null || hospital.isNssfFree()) ? "0 KHR • NSSF" : hospital.getFinalFee());
        appt.setNote(diagnosis.isEmpty() ? note : diagnosis + " — " + note);
        appt.setQueueNumber("#W" + (10 + (System.currentTimeMillis() % 89)));
        appt.setCheckedIn(true);
        appt.setCreatedAt(System.currentTimeMillis());
        appointmentRepo.save(appt);

        auditRepo.save(new AccessAuditLog(
                member.getId(),
                hospitalName,
                hospitalName + " • Patient Intake",
                doctor + " registered/accessed MoH Health ID " + member.getHealthId()
                        + (diagnosis.isEmpty() ? "" : " (" + diagnosis + ")"),
                "Just now",
                System.currentTimeMillis()
        ));

        return ResponseEntity.ok(assembler.toProfileMap(member));
    }

    private List<Map<String, Object>> buildHospitalPatientRoster(String hospitalId) {
        String targetHospitalName = null;
        if (hospitalId != null && !hospitalId.isEmpty() && !"ALL".equalsIgnoreCase(hospitalId)) {
            targetHospitalName = hospitalRepo.findById(hospitalId).map(Hospital::getName).orElse(null);
        }

        List<Map<String, Object>> roster = new ArrayList<>();
        for (CitizenMember m : memberRepo.findAll()) {
            List<MedicalRecord> recs = recordRepo.findByMemberIdOrderByIdDesc(m.getId());
            List<LabReport> labs = labRepo.findByMemberIdOrderByIdDesc(m.getId());
            List<Prescription> meds = prescriptionRepo.findByMemberIdOrderByIdDesc(m.getId());
            List<Appointment> appts = appointmentRepo.findByMemberIdOrderByIdDesc(m.getId());
            List<MedicalAlert> alerts = alertRepo.findByMemberId(m.getId());

            Set<String> hospitalsVisited = new LinkedHashSet<>();
            for (MedicalRecord r : recs) if (r.getHospital() != null) hospitalsVisited.add(r.getHospital());
            for (LabReport l : labs) if (l.getHospital() != null) hospitalsVisited.add(l.getHospital());
            for (Prescription p : meds) if (p.getHospital() != null) hospitalsVisited.add(p.getHospital());
            for (Appointment a : appts) if (a.getHospital() != null) hospitalsVisited.add(a.getHospital());

            if (targetHospitalName != null && !hospitalsVisited.contains(targetHospitalName)) {
                continue;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("name", m.getName());
            row.put("khmer", m.getKhmerName());
            row.put("healthId", m.getHealthId());
            row.put("nationalId", m.getNationalId());
            row.put("blood", m.getBlood());
            row.put("coverage", m.getCoverage());
            row.put("visitedHospitals", new ArrayList<>(hospitalsVisited));
            row.put("latestDiagnosis", !recs.isEmpty() ? recs.get(0).getTitle() : "No diagnosis recorded");
            row.put("latestHospital", !recs.isEmpty() ? recs.get(0).getHospital() : (appts.isEmpty() ? "—" : appts.get(0).getHospital()));
            row.put("latestDate", !recs.isEmpty() ? recs.get(0).getDate() : "—");
            row.put("recordsCount", recs.size());
            row.put("alertsCount", alerts.size());
            roster.add(row);
        }
        return roster;
    }

    @PostMapping("/patients/lookup")
    public ResponseEntity<Map<String, Object>> lookupCitizen(@RequestBody Map<String, String> body) {
        String query = body.getOrDefault("query", "").trim();
        String hospitalName = body.getOrDefault("hospitalName", "MoH Central Portal");
        String actor = body.getOrDefault("actor", "Hospital Clinician");

        return exchangeService.lookupCitizenWithAudit(query, hospitalName, actor, "Shared EHR")
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/members/{memberId}/records")
    public ResponseEntity<MedicalRecord> addMedicalRecord(
            @PathVariable String memberId,
            @RequestBody Map<String, String> body
    ) {
        if (!memberRepo.existsById(memberId)) return ResponseEntity.notFound().build();
        String hospital = body.getOrDefault("hospital", "Calmette Hospital");
        String doctor = body.getOrDefault("doctor", "Dr. Chan Dara");
        String title = body.getOrDefault("title", "Clinical Consultation");
        String date = body.getOrDefault("date", "12 Dec 2026");
        String note = body.getOrDefault("note", "Updated via Hospital Portal");

        MedicalRecord saved = recordRepo.save(new MedicalRecord(memberId, date, title, doctor, hospital, note));
        auditRepo.save(new AccessAuditLog(
                memberId,
                hospital,
                hospital + " • EHR Sync",
                doctor + " published medical record \"" + title + "\" to MoH Hub",
                "Just now",
                System.currentTimeMillis()
        ));
        return ResponseEntity.ok(saved);
    }

    @PostMapping("/members/{memberId}/labs")
    public ResponseEntity<LabReport> addLabReport(
            @PathVariable String memberId,
            @RequestBody Map<String, String> body
    ) {
        if (!memberRepo.existsById(memberId)) return ResponseEntity.notFound().build();
        String hospital = body.getOrDefault("hospital", "Calmette Hospital");
        String name = body.getOrDefault("name", "Blood Glucose Test");
        String date = body.getOrDefault("date", "12 Dec 2026");
        String result = body.getOrDefault("result", "110 mg/dL");
        String status = body.getOrDefault("status", "Normal");

        LabReport saved = labRepo.save(new LabReport(memberId, name, date, result, status, hospital));
        auditRepo.save(new AccessAuditLog(
                memberId,
                hospital,
                hospital + " • Lab Sync",
                "Published lab report \"" + name + "\" (" + status + ") to MoH Hub",
                "Just now",
                System.currentTimeMillis()
        ));
        return ResponseEntity.ok(saved);
    }

    @PostMapping("/members/{memberId}/prescriptions")
    public ResponseEntity<Prescription> addPrescription(
            @PathVariable String memberId,
            @RequestBody Map<String, String> body
    ) {
        if (!memberRepo.existsById(memberId)) return ResponseEntity.notFound().build();
        String hospital = body.getOrDefault("hospital", "Calmette Hospital");
        String name = body.getOrDefault("name", "Vitamin D3");
        String dose = body.getOrDefault("dose", "1 tablet");
        String schedule = body.getOrDefault("schedule", "Once daily after meal");
        int refills = Integer.parseInt(body.getOrDefault("refills", "2"));

        Prescription saved = prescriptionRepo.save(new Prescription(memberId, name, dose, schedule, refills, true, hospital));
        auditRepo.save(new AccessAuditLog(
                memberId,
                hospital,
                hospital + " • Pharmacy Sync",
                "Issued prescription \"" + name + "\" to MoH Hub",
                "Just now",
                System.currentTimeMillis()
        ));
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/referrals")
    public List<HospitalReferral> listReferrals(@RequestParam(required = false, defaultValue = "ALL") String hospitalId) {
        if ("ALL".equalsIgnoreCase(hospitalId)) {
            return referralRepo.findAllByOrderByCreatedAtDesc();
        }
        return referralRepo.findByFromHospitalIdOrToHospitalIdOrderByCreatedAtDesc(hospitalId, hospitalId);
    }

    @PostMapping("/referrals")
    public ResponseEntity<HospitalReferral> createReferral(@RequestBody Map<String, String> body) {
        String memberId = body.getOrDefault("memberId", "sokha");
        CitizenMember member = memberRepo.findById(memberId).orElse(null);
        Hospital fromHosp = hospitalRepo.findById(body.getOrDefault("fromHospitalId", "FACILITY-0001")).orElse(null);
        Hospital toHosp = hospitalRepo.findById(body.getOrDefault("toHospitalId", "FACILITY-0008")).orElse(null);
        if (member == null || fromHosp == null || toHosp == null) {
            return ResponseEntity.badRequest().build();
        }

        HospitalReferral saved = exchangeService.createReferralAndAudit(
                member,
                fromHosp,
                toHosp,
                body.getOrDefault("urgency", "Routine"),
                body.getOrDefault("specialty", toHosp.getSpecialty()),
                body.getOrDefault("reason", "MoH Inter-Hospital Specialist Referral")
        );
        return ResponseEntity.ok(saved);
    }

    @PatchMapping("/referrals/{id}/respond")
    public ResponseEntity<HospitalReferral> respondToReferral(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String status = body.getOrDefault("status", "Accepted");
        return exchangeService.respondReferralAndAudit(id, status)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/hospitals/{id}/capacity")
    public ResponseEntity<Hospital> updateHospitalCapacity(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return hospitalRepo.findById(id).map(h -> {
            if (body.containsKey("waitTime")) {
                String wt = String.valueOf(body.get("waitTime"));
                h.setWaitTime(wt);
                h.setWaitEst(wt + " wait");
            }
            if (body.containsKey("availableBeds")) {
                h.setAvailableBeds(Integer.parseInt(String.valueOf(body.get("availableBeds"))));
            }
            if (body.containsKey("referralStatus")) {
                h.setReferralStatus(String.valueOf(body.get("referralStatus")));
            }
            Hospital saved = hospitalRepo.save(h);
            auditRepo.save(new AccessAuditLog(
                    "sokha",
                    saved.getName(),
                    saved.getName() + " • MoH Capacity Hub",
                    "Updated live status: " + saved.getReferralStatus() + ", " + saved.getAvailableBeds() + " beds, wait " + saved.getWaitTime(),
                    "Just now",
                    System.currentTimeMillis()
            ));
            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/prescriptions/{id}/fulfill")
    public ResponseEntity<Prescription> fulfillRefill(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String dispensingHospital = (body != null && body.get("hospital") != null && !body.get("hospital").isEmpty())
                ? body.get("hospital")
                : "MoH Partner Pharmacy";
        return prescriptionRepo.findById(id).map(p -> {
            p.setRefillRequested(false);
            p.setHospital(dispensingHospital);
            Prescription saved = prescriptionRepo.save(p);
            auditRepo.save(new AccessAuditLog(
                    saved.getMemberId(),
                    dispensingHospital,
                    dispensingHospital + " • Pharmacy Dispense",
                    "Dispensed refill for " + saved.getName() + " across MoH network",
                    "Just now",
                    System.currentTimeMillis()
            ));
            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/audit-logs")
    public List<AccessAuditLog> listAuditLogs() {
        return auditRepo.findAllByOrderByCreatedAtDesc();
    }
}
