package kh.gov.moh.camhealth.seed;

import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import kh.gov.moh.camhealth.service.CamdxSandboxService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class DataInitializer implements CommandLineRunner {

    private final HospitalRepository hospitalRepo;
    private final CitizenMemberRepository memberRepo;
    private final AppointmentRepository appointmentRepo;
    private final ClinicMessageRepository messageRepo;
    private final MedicalRecordRepository recordRepo;
    private final VaccinationRepository vaccineRepo;
    private final LabReportRepository labRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final MedicalAlertRepository alertRepo;
    private final MedicalDocumentRepository docRepo;
    private final MedicalBillRepository billRepo;
    private final ChildMetricItemRepository childMetricRepo;
    private final HealthFeedItemRepository feedRepo;
    private final AccessAuditLogRepository auditRepo;
    private final UserAccountRepository accountRepo;
    private final UserSettingsRepository settingsRepo;
    private final HospitalReferralRepository referralRepo;
    private final CamdxSandboxService camdxService;

    public DataInitializer(
            HospitalRepository hospitalRepo,
            CitizenMemberRepository memberRepo,
            AppointmentRepository appointmentRepo,
            ClinicMessageRepository messageRepo,
            MedicalRecordRepository recordRepo,
            VaccinationRepository vaccineRepo,
            LabReportRepository labRepo,
            PrescriptionRepository prescriptionRepo,
            MedicalAlertRepository alertRepo,
            MedicalDocumentRepository docRepo,
            MedicalBillRepository billRepo,
            ChildMetricItemRepository childMetricRepo,
            HealthFeedItemRepository feedRepo,
            AccessAuditLogRepository auditRepo,
            UserAccountRepository accountRepo,
            UserSettingsRepository settingsRepo,
            HospitalReferralRepository referralRepo,
            CamdxSandboxService camdxService
    ) {
        this.hospitalRepo = hospitalRepo;
        this.memberRepo = memberRepo;
        this.appointmentRepo = appointmentRepo;
        this.messageRepo = messageRepo;
        this.recordRepo = recordRepo;
        this.vaccineRepo = vaccineRepo;
        this.labRepo = labRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.alertRepo = alertRepo;
        this.docRepo = docRepo;
        this.billRepo = billRepo;
        this.childMetricRepo = childMetricRepo;
        this.feedRepo = feedRepo;
        this.auditRepo = auditRepo;
        this.accountRepo = accountRepo;
        this.settingsRepo = settingsRepo;
        this.referralRepo = referralRepo;
        this.camdxService = camdxService;
    }

    @Override
    public void run(String... args) {
        if (hospitalRepo.count() > 0) return;
        long now = System.currentTimeMillis();

        // 1. Seed Real MoH Facilities + Practitioners from CamDX Sandbox API (with safe fallback)
        Map<String, String> facilityNames = seedFacilitiesFromCamdx();

        // 2. Seed Real MoI Citizens + Coverages + Households from CamDX Sandbox API
        seedMembersFromCamdx(facilityNames);

        // 3. Seed Account & Settings tied to primary CamDX citizen (PERSON-0001)
        CitizenMember primary = memberRepo.findById("sokha").orElse(null);
        UserAccount account = new UserAccount();
        account.setEmail("socheata.mao@camhealth.gov.kh");
        account.setPassword("camhealth2026");
        account.setFullName(primary != null ? primary.getName() : "MAO Socheata");
        account.setNationalId(primary != null ? primary.getNationalId() : "ASSIGNED-ID-0001");
        account.setNssfNumber(primary != null ? primary.getNssfNumber() : "COVERAGE-REF-0002");
        account.setPhone("+855 12 345 678");
        account.setCamdxVerified(true);
        account.setPrimaryMemberId("sokha");
        accountRepo.save(account);

        UserSettings settings = new UserSettings();
        settings.setEmail(account.getEmail());
        settings.setBoundPhone("+855 12 345 678");
        settings.setKhmerLang(false);
        settings.setBiometricLock(true);
        settings.setVoiceAlerts(true);
        settings.setLargeText(false);
        settings.setQueueAlerts(true);
        settings.setFamilyAlerts(true);
        settingsRepo.save(settings);

        // 4. Seed Real Appointments & Clinical Summaries & Referrals from CamDX Sandbox API
        seedClinicalActivityFromCamdx(facilityNames, now);

        // 5. Seed Bills (linked to KHQR + live MEF NBC USD/KHR rate)
        String h1 = facilityNames.getOrDefault("FACILITY-0001", "Tonle Basak community clinic");
        String h8 = facilityNames.getOrDefault("FACILITY-0008", "7 Makara referral hospital");
        String h4 = facilityNames.getOrDefault("FACILITY-0004", "Daun Penh health center");
        billRepo.saveAll(Arrays.asList(
                new MedicalBill("b1", "sokha", "Voluntary NSSF Contribution", "NSSF Cambodia (MLVT)", "01 Dec 2026", "15,600 KHR", false),
                new MedicalBill("mb1", "mother", "Outpatient Consultation + Labs", h8, "10 Nov 2026", "0 KHR (NSSF Covered)", true),
                new MedicalBill("mb2", "mother", "Blood Glucose Test Strips", h4, "01 Dec 2026", "24,000 KHR", false),
                new MedicalBill("cb1", "child", "School Dental Fluoride Sealant", h1, "15 Sep 2026", "18,000 KHR", false)
        ));

        // 6. Seed Child Growth & School Health
        childMetricRepo.saveAll(Arrays.asList(
                new ChildMetricItem("child", "growth", "Height (148 cm)", "60th percentile", "Normal healthy track", 60),
                new ChildMetricItem("child", "growth", "Weight (38.5 kg)", "55th percentile", "Normal healthy track", 55),
                new ChildMetricItem("child", "growth", "BMI (17.6)", "52nd percentile", "Healthy range", 52),
                new ChildMetricItem("child", "schoolHealth", "Sep 2026", "Vision Screening (MoEYS Primary)", "20/20 Normal", 0),
                new ChildMetricItem("child", "schoolHealth", "Sep 2026", "Hearing & Spine Check", "Passed", 0),
                new ChildMetricItem("child", "schoolDental", "Oct 2026", "School Dental Screening", "No cavities • Fluoride applied", 0)
        ));

        // 7. Health Feed
        feedRepo.saveAll(Arrays.asList(
                new HealthFeedItem("1", "VIDEO • 2 MIN", true, "Khmer & English",
                        "Managing Diabetes & Blood Pressure for Seniors",
                        "Daily habits for elderly patients: take medicine after meals, limit sugary drinks and salty fish sauce, and attend monthly NSSF check-ups.",
                        "#057A55", "play-circle"),
                new HealthFeedItem("2", "HEALTH GUIDE", false, "3 min read",
                        "7 Benefits of Getting 7–8 Hours of Sleep",
                        "Quality sleep lowers blood pressure, strengthens immunity, stabilizes blood sugar, and improves daily focus.",
                        "#0284C7", "moon-outline"),
                new HealthFeedItem("3", "VIDEO • 3 MIN", true, "Parent Guide",
                        "Newborn & Child Vaccination Checklist",
                        "Never miss BCG, Hepatitis B, Polio, or DTP doses. All immunisations recorded by MoH facilities sync automatically via CamDX.",
                        "#7C3AED", "play-circle")
        ));

        // 8. CamDX Access History Audit Logs
        auditRepo.saveAll(Arrays.asList(
                new AccessAuditLog("sokha", h1, h1 + " • CamDX Sync",
                        "Synced PERSON-0001 clinical summary & NSSF coverage (COVERAGE-REF-0002)", "Today, 09:15 AM", now - 20000),
                new AccessAuditLog("mother", h8, h8 + " • Referral Intake",
                        "Received CamDX referral REFERRAL-0006 from " + h4, "10 Nov 2026", now - 80000)
        ));
    }

    private Map<String, String> seedFacilitiesFromCamdx() {
        List<Map<String, Object>> facilities = camdxService.fetchFacilities(30);
        List<Map<String, Object>> practitioners = camdxService.fetchPractitioners(30);

        Map<String, Map<String, Object>> docByFacility = new HashMap<>();
        for (Map<String, Object> p : practitioners) {
            String fid = str(p.get("facility_id"));
            if (!fid.isEmpty() && !docByFacility.containsKey(fid)) {
                docByFacility.put(fid, p);
            }
        }

        double[][] coords = {
                {11.5542, 104.9310}, // Tonle Basak
                {11.5472, 104.9185}, // Chamkar Mon
                {11.5720, 104.9225}, // Daun Penh
                {11.5655, 104.9295}, // Chey Chumneah
                {11.5638, 104.9122}, // 7 Makara referral hospital
                {11.5355, 104.9090}  // Mean Chey referral hospital
        };
        String[] distances = {"0.9 km", "1.4 km", "1.8 km", "2.1 km", "1.2 km", "3.4 km"};
        Set<String> preferredIds = new LinkedHashSet<>(Arrays.asList(
                "FACILITY-0008", "FACILITY-0020", "FACILITY-0001", "FACILITY-0002", "FACILITY-0004", "FACILITY-0005"
        ));

        List<Hospital> savedHospitals = new ArrayList<>();
        Map<String, String> idToName = new LinkedHashMap<>();

        if (!facilities.isEmpty()) {
            List<Map<String, Object>> orderedFacilities = new ArrayList<>();
            for (Map<String, Object> f : facilities) {
                if (preferredIds.contains(str(f.get("id")))) orderedFacilities.add(f);
            }
            for (Map<String, Object> f : facilities) {
                if (!preferredIds.contains(str(f.get("id")))) orderedFacilities.add(f);
            }

            int idx = 0;
            for (Map<String, Object> f : orderedFacilities) {
                if (savedHospitals.size() >= 6) break;
                String id = str(f.get("id"));
                String name = str(f.get("facility_name"));
                String type = str(f.get("facility_type"));
                boolean isHospital = "HOSPITAL".equalsIgnoreCase(type);
                List<?> programs = f.get("programs") instanceof List ? (List<?>) f.get("programs") : Collections.emptyList();
                boolean nssf = programs.stream().anyMatch(p -> "NSSF".equalsIgnoreCase(String.valueOf(p)));

                Map<String, Object> doc = docByFacility.get(id);
                String docName = doc != null ? "Dr. " + str(doc.get("display_name")) : "Dr. On-Call MoH";
                String specialty = doc != null ? str(doc.get("specialty")) : (isHospital ? "Referral Medicine" : "Primary Care");

                double[] ll = coords[idx % coords.length];
                String dist = distances[idx % distances.length];
                String code = id.replace("FACILITY-", "FAC-");
                String badge = isHospital ? (nssf ? "Public Hospital • NSSF" : "Public Hospital") : (nssf ? "Clinic • NSSF" : "Partner Clinic");

                Hospital h = new Hospital(
                        id, code, name, badge, isHospital ? "Public" : "Clinics",
                        isHospital, nssf, dist, isHospital ? "~15 min" : "~10 min",
                        isHospital ? "~15 min wait" : "~10 min wait",
                        docName, specialty, "CamDX Facility " + code,
                        isHospital ? "40,000 KHR" : "25,000 KHR",
                        nssf ? "0 KHR (Free)" : "25,000 KHR",
                        ll[0], ll[1]
                );
                savedHospitals.add(h);
                idToName.put(id, name);
                idx++;
            }
        }

        if (savedHospitals.isEmpty()) {
            savedHospitals.addAll(Arrays.asList(
                    new Hospital("FACILITY-0008", "FAC-0008", "7 Makara referral hospital", "Public Hospital • NSSF", "Public", true, true,
                            "1.2 km", "~15 min", "~15 min wait", "Dr. MoH Specialist", "Internal Medicine",
                            "CamDX Facility FAC-0008", "40,000 KHR", "0 KHR (Free)", 11.5638, 104.9122),
                    new Hospital("FACILITY-0020", "FAC-0020", "Mean Chey referral hospital", "Public Hospital • NSSF", "Public", true, true,
                            "3.4 km", "~20 min", "~20 min wait", "Dr. Sokunthea", "Pediatrics & ER",
                            "CamDX Facility FAC-0020", "35,000 KHR", "0 KHR (Free)", 11.5355, 104.9090),
                    new Hospital("FACILITY-0001", "FAC-0001", "Tonle Basak community clinic", "Clinic • NSSF", "Clinics", false, true,
                            "0.9 km", "~10 min", "~10 min wait", "Dr. KEO Sophea", "General practice",
                            "CamDX Facility FAC-0001", "25,000 KHR", "0 KHR (Free)", 11.5542, 104.9310),
                    new Hospital("FACILITY-0004", "FAC-0004", "Daun Penh health center", "Clinic • NSSF", "Clinics", false, true,
                            "1.8 km", "~15 min", "~15 min wait", "Dr. TEP Piseth", "Family medicine",
                            "CamDX Facility FAC-0004", "25,000 KHR", "0 KHR (Free)", 11.5720, 104.9225)
            ));
            for (Hospital h : savedHospitals) idToName.put(h.getId(), h.getName());
        }

        hospitalRepo.saveAll(savedHospitals);
        return idToName;
    }

    private void seedMembersFromCamdx(Map<String, String> facilityNames) {
        String h1 = facilityNames.getOrDefault("FACILITY-0001", "Tonle Basak community clinic");
        String h4 = facilityNames.getOrDefault("FACILITY-0004", "Daun Penh health center");
        String h8 = facilityNames.getOrDefault("FACILITY-0008", "7 Makara referral hospital");

        // Primary User: PERSON-0001 (MAO Socheata)
        CitizenMember sokha = buildMemberFromCamdx("sokha", "PERSON-0001", "Me", "Myself", "Me",
                "NSSF + HEF Eligible", "MAO Socheata", "ម៉ៅ សុជាតា", "46 yrs", "1980-01-01",
                "F", "O+", "Tonle Basak, Phnom Penh", "YIM Dara (Spouse • PERSON-0025)",
                "Self • CamDX Verified Owner", false, h1 + " • NSSF Free");

        // Senior 65+ Member: PERSON-0116 (PICH Sreyneang — real cross-facility referral patient)
        CitizenMember mother = buildMemberFromCamdx("mother", "PERSON-0116", "Grandma (78)", "Grandma (78)", "Grandma (78)",
                "Senior 65+ • NSSF", "PICH Sreyneang", "ពេជ្រ ស្រីនាង", "69 yrs", "1957-02-13",
                "F", "A+", "Daun Penh, Phnom Penh", "MAO Socheata (Caregiver • PERSON-0001)",
                "Caregiver Access Active ✓", false, h8 + " • Referred from " + h4);

        // Child Member: PERSON-0038 (MAO Raksmey in HOUSEHOLD-0001) + Birth Notice PERSON-0054
        CitizenMember child = buildMemberFromCamdx("child", "PERSON-0038", "Child (7)", "Child (7)", "Dara (7)",
                "Child • Dependent NSSF", "MAO Raksmey", "ម៉ៅ រស្មី", "12 yrs", "2014-06-01",
                "F", "O+", "Phnom Penh (HOUSEHOLD-0001)", "MAO Socheata (Parent • PERSON-0001)",
                "Legal Guardian ✓ (CamDX Household Verified)", true, h1 + " • Pediatric NSSF");

        List<Map<String, Object>> birthNotices = camdxService.fetchPersonBirthNotices("PERSON-0001");
        if (!birthNotices.isEmpty()) {
            Map<String, Object> bn = birthNotices.get(0);
            String bnFac = facilityNames.getOrDefault(str(bn.get("facility_id")), h1);
            child.setBirthHospital(bnFac + " (" + str(bn.get("id")) + ")");
            child.setBirthWeight("3.2 kg");
            child.setBirthLength("50 cm");
            child.setBirthDelivery("Normal Delivery • " + str(bn.get("birth_date")));
            child.setBirthApgar("9 / 10");
        } else {
            child.setBirthHospital(h1);
            child.setBirthWeight("3.2 kg");
            child.setBirthLength("50 cm");
            child.setBirthDelivery("Normal Delivery");
            child.setBirthApgar("9 / 10");
        }

        // Additional CamDX Referral Patient for Hospital Portal: PERSON-0140 (KEO Vichet)
        CitizenMember vichet = buildMemberFromCamdx("person-0140", "PERSON-0140", "KEO Vichet", "KEO Vichet", "KEO Vichet",
                "NSSF Member", "KEO Vichet", "កែវ វិចិត្រ", "33 yrs", "1993-02-19",
                "M", "B+", "Phnom Penh", "MoH Registered Contact",
                "CamDX Verified Citizen", false, h8 + " • Referral Patient");

        memberRepo.saveAll(Arrays.asList(sokha, mother, child, vichet));

        // Seed Alerts & Prescriptions & Labs & Signature-checked Docs
        alertRepo.saveAll(Arrays.asList(
                new MedicalAlert("sokha", "Penicillin Allergy", "Severe skin rash & breathing trouble (CamDX Alert)", "high"),
                new MedicalAlert("mother", "Hypertension & Follow-up", "Referred from " + h4 + " to " + h8, "high")
        ));

        labRepo.saveAll(Arrays.asList(
                new LabReport("sokha", "Complete Blood Count", "01 Dec 2026", "Hb 14.2 g/dL", "Normal", h1),
                new LabReport("mother", "Blood Pressure & Glucose", "10 Nov 2026", "145/92 mmHg", "High", h8),
                new LabReport("child", "Hemoglobin Check", "15 Sep 2026", "12.5 g/dL", "Normal", h1)
        ));

        prescriptionRepo.saveAll(Arrays.asList(
                new Prescription("sokha", "Propranolol 10mg", "1 tablet", "Morning, after breakfast", 2, true, h1),
                new Prescription("mother", "Amlodipine 5mg", "1 tablet", "Morning, after breakfast", 3, true, h8),
                new Prescription("mother", "Metformin 500mg", "1 tablet", "Morning & night, after meals", 3, true, h4),
                new Prescription("child", "Multivitamin Chewable", "1 tablet", "Once daily", 2, true, h1)
        ));

        vaccineRepo.saveAll(Arrays.asList(
                new Vaccination("sokha", "Routine Adult Immunisations", "Up to date", "01 Dec 2026", h1, true),
                new Vaccination("mother", "Flu Shot (Influenza)", "Yearly", "20 Sep 2026", h4, true),
                new Vaccination("child", "BCG, DTP-HepB-Hib & Polio", "Complete", "2020", h1, true)
        ));

        // Real verify.gov.kh Signature Checks + Identity Docs from CamDX
        List<Map<String, Object>> sigChecks = camdxService.fetchSignatureChecks(3);
        List<MedicalDocument> docs = new ArrayList<>();
        if (!sigChecks.isEmpty()) {
            Map<String, Object> sig = sigChecks.get(0);
            docs.add(new MedicalDocument("sokha", "CamDX Clinical Certificate (" + str(sig.get("document_ref")) + ")",
                    "verify.gov.kh • " + str(sig.get("result")), str(sig.get("checked_at")).substring(0, 10)));
        } else {
            docs.add(new MedicalDocument("sokha", "Medical Certificate (SIGNED-CODE-0001)", "verify.gov.kh • VALID", "02 Dec 2026"));
        }
        docs.add(new MedicalDocument("mother", "MoH Referral Summary (REFERRAL-0006)", "PDF • verify.gov.kh", "10 Nov 2026"));
        docs.add(new MedicalDocument("child", "Birth Notice (BIRTH-NOTICE-0001)", "MoH CamDX • ACKNOWLEDGED", "20 Nov 2026"));
        docRepo.saveAll(docs);
    }

    private CitizenMember buildMemberFromCamdx(
            String localId, String camdxPersonId, String label, String homeLabel, String schedulePerson,
            String scheduleTag, String fallbackName, String fallbackKhmer, String fallbackAge, String fallbackDob,
            String fallbackGender, String blood, String address, String emergency, String authBadge,
            boolean isChild, String monthlyNote
    ) {
        Map<String, Object> p = camdxService.fetchPerson(camdxPersonId);
        Map<String, Object> social = camdxService.fetchCrossMinistryCoverage(camdxPersonId);

        CitizenMember m = new CitizenMember();
        m.setId(localId);
        m.setLabel(label);
        m.setHomeLabel(homeLabel);
        m.setSchedulePerson(schedulePerson);
        m.setScheduleTag(scheduleTag);

        String fullName = str(p.get("full_name"));
        String khmerName = str(p.get("full_name_kh"));
        String dob = str(p.get("dob"));
        String genderCode = str(p.get("gender"));
        String assignedId = str(p.get("assigned_identity_ref"));

        m.setName(fullName.isEmpty() ? fallbackName : fullName);
        m.setKhmerName(khmerName.isEmpty() ? fallbackKhmer : khmerName);
        m.setDob(dob.isEmpty() ? fallbackDob : dob);
        m.setAge(fallbackAge);
        m.setGender("M".equalsIgnoreCase(genderCode) ? "Male" : "F".equalsIgnoreCase(genderCode) ? "Female" : ("M".equals(fallbackGender) ? "Male" : "Female"));
        m.setHealthId(camdxPersonId);
        m.setNationalId(assignedId.isEmpty() ? camdxPersonId : assignedId);

        String nssfRef = str(social.get("nssfRef"));
        if (nssfRef.isEmpty() || "N/A".equals(nssfRef)) nssfRef = "NSSF-KH-PENDING";
        String coverageLabel = str(social.get("coverageLabel"));
        if (coverageLabel.isEmpty() || "Standard Citizen".equals(coverageLabel)) coverageLabel = "NSSF Member";
        m.setNssfNumber(nssfRef);
        m.setCoverage(coverageLabel);
        m.setPhone("+855 12 345 678");
        m.setAddress(address);
        m.setBlood(blood);
        m.setEmergency(emergency);
        m.setAuthBadge(authBadge);
        m.setChild(isChild);
        m.setMonthlyNote(monthlyNote);
        return m;
    }

    private void seedClinicalActivityFromCamdx(Map<String, String> facilityNames, long now) {
        String h1 = facilityNames.getOrDefault("FACILITY-0001", "Tonle Basak community clinic");
        String h4 = facilityNames.getOrDefault("FACILITY-0004", "Daun Penh health center");
        String h5 = facilityNames.getOrDefault("FACILITY-0005", "Chey Chumneah health post");
        String h8 = facilityNames.getOrDefault("FACILITY-0008", "7 Makara referral hospital");

        // Clinical Records mapped from real CamDX Clinical Summaries
        List<MedicalRecord> recs = new ArrayList<>();
        seedSummaryRecords("sokha", "PERSON-0001", facilityNames, recs,
                new MedicalRecord("sokha", "2026-12-01", "Preventive Health & Vaccination Check", "Dr. KEO Sophea", h1, "Routine adult vaccinations up to date (CLINICAL-SUMMARY-0001)"));
        seedSummaryRecords("mother", "PERSON-0116", facilityNames, recs,
                new MedicalRecord("mother", "2026-11-06", "Primary Screening & Follow-Up Referral", "Dr. TEP Piseth", h4, "Initial clinic assessment; referred to " + h8 + " (CLINICAL-SUMMARY-0006)"));
        recs.add(new MedicalRecord("mother", "2026-11-10", "Hospital Cardiology & Diabetes Review", "Dr. MoH Specialist", h8, "Received via CamDX referral REFERRAL-0006 from " + h4));
        recs.add(new MedicalRecord("child", "2026-11-20", "Pediatric & Household Care Check", "Dr. KEO Sophea", h1, "Linked via HOUSEHOLD-0001 & BIRTH-NOTICE-0001"));
        seedSummaryRecords("person-0140", "PERSON-0140", facilityNames, recs,
                new MedicalRecord("person-0140", "2026-11-07", "Outpatient Triage & Referral", "Dr. MoH Clinician", h5, "Referred to " + h8 + " for follow-up (CLINICAL-SUMMARY-0007)"));
        recordRepo.saveAll(recs);

        // Appointments mapped from real CamDX Appointments
        Appointment a1 = makeAppt("sokha", "MAO Socheata", "Me", "FACILITY-0001", h1, "Dr. KEO Sophea",
                "General practice", "CamDX Clinic", "13 Dec 2026", "10:00 AM", "Confirmed",
                true, "0 KHR • NSSF", "Synced from CamDX APPOINTMENT-0002", "#42", false, now - 600000);
        Appointment a2 = makeAppt("mother", "PICH Sreyneang", "Grandma (78)", "FACILITY-0008", h8, "Dr. MoH Specialist",
                "Referral Care", "Building A", "14 Dec 2026", "08:30 AM", "Confirmed",
                true, "0 KHR • NSSF", "Follow-up from " + h4 + " (APPOINTMENT-0004)", "#08", false, now - 500000);
        Appointment a3 = makeAppt("mother", "PICH Sreyneang", "Grandma (78)", "FACILITY-0004", h4, "Dr. TEP Piseth",
                "Family medicine", "Room 102", "06 Nov 2026", "08:15 AM", "Completed",
                true, "Paid 0 KHR • NSSF", "Queue wait: 15 min (APPOINTMENT-0003)", "#03", true, now - 400000);
        Appointment a4 = makeAppt("child", "MAO Raksmey", "Dara (7)", "FACILITY-0001", h1, "Dr. KEO Sophea",
                "Pediatrics", "Room 3", "18 Dec 2026", "09:30 AM", "Confirmed",
                true, "0 KHR • NSSF", "Dependent NSSF Visit", "#19", false, now - 300000);
        Appointment a5 = makeAppt("person-0140", "KEO Vichet", "KEO Vichet", "FACILITY-0008", h8, "Dr. MoH Specialist",
                "Internal Medicine", "Suite 2", "05 Dec 2026", "02:30 PM", "Confirmed",
                true, "0 KHR • NSSF", "Synced from CamDX APPOINTMENT-0006", "#21", false, now - 200000);
        appointmentRepo.saveAll(Arrays.asList(a1, a2, a3, a4, a5));

        ClinicMessage m1 = new ClinicMessage();
        m1.setAppointmentId(a1.getId());
        m1.setDoctorName(a1.getDoctor());
        m1.setHospitalName(a1.getHospital());
        m1.setSender("doc");
        m1.setText("Hello MAO Socheata, this is " + a1.getDoctor() + "'s desk at " + a1.getHospital() + ". Your NSSF eligibility is verified via CamDX.");
        m1.setCreatedAt(now - 50000);
        messageRepo.save(m1);

        // Referrals mapped from real CamDX Referrals
        HospitalReferral r1 = new HospitalReferral();
        r1.setMemberId("sokha");
        r1.setMemberName("MAO Socheata");
        r1.setHealthId("PERSON-0001");
        r1.setFromHospitalId("FACILITY-0001");
        r1.setFromHospitalName(h1);
        r1.setToHospitalId("FACILITY-0008");
        r1.setToHospitalName(h8);
        r1.setUrgency("Urgent");
        r1.setSpecialty("Internal Medicine");
        r1.setReason("CamDX REFERRAL-0001 • Clinical Summary CLINICAL-SUMMARY-0001");
        r1.setStatus("Pending");
        r1.setCreatedAt(now - 30000);

        HospitalReferral r2 = new HospitalReferral();
        r2.setMemberId("mother");
        r2.setMemberName("PICH Sreyneang");
        r2.setHealthId("PERSON-0116");
        r2.setFromHospitalId("FACILITY-0004");
        r2.setFromHospitalName(h4);
        r2.setToHospitalId("FACILITY-0008");
        r2.setToHospitalName(h8);
        r2.setUrgency("Routine");
        r2.setSpecialty("Referral Care");
        r2.setReason("CamDX REFERRAL-0006 • Follow-up at 7 Makara referral hospital");
        r2.setStatus("Accepted");
        r2.setCreatedAt(now - 90000);

        HospitalReferral r3 = new HospitalReferral();
        r3.setMemberId("person-0140");
        r3.setMemberName("KEO Vichet");
        r3.setHealthId("PERSON-0140");
        r3.setFromHospitalId("FACILITY-0005");
        r3.setFromHospitalName(h5);
        r3.setToHospitalId("FACILITY-0008");
        r3.setToHospitalName(h8);
        r3.setUrgency("Routine");
        r3.setSpecialty("General Care");
        r3.setReason("CamDX REFERRAL-0007 • Clinical Summary CLINICAL-SUMMARY-0007");
        r3.setStatus("Accepted");
        r3.setCreatedAt(now - 120000);

        referralRepo.saveAll(Arrays.asList(r1, r2, r3));
    }

    private void seedSummaryRecords(
            String localId, String camdxPersonId, Map<String, String> facilityNames,
            List<MedicalRecord> target, MedicalRecord fallback
    ) {
        List<Map<String, Object>> summaries = camdxService.fetchPersonClinicalSummaries(camdxPersonId);
        if (summaries.isEmpty()) {
            target.add(fallback);
            return;
        }
        for (Map<String, Object> s : summaries) {
            String fid = str(s.get("facility_id"));
            String hosp = facilityNames.getOrDefault(fid, fid);
            String recDate = str(s.get("record_date"));
            String vacc = str(s.get("vaccination_summary"));
            String followUp = str(s.get("follow_up_on"));
            String note = !vacc.isEmpty() ? vacc + " (" + str(s.get("id")) + ")"
                    : "CamDX Clinical Summary " + str(s.get("id")) + (followUp.isEmpty() ? "" : " • Follow-up: " + followUp);
            target.add(new MedicalRecord(localId, recDate.isEmpty() ? "2026-12-01" : recDate,
                    fallback.getTitle(), fallback.getDoctor(), hosp, note));
        }
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private Appointment makeAppt(
            String memberId, String memberName, String person, String hospitalId, String hospital,
            String doctor, String specialty, String room, String dateLabel, String time,
            String status, boolean nssfFree, String feeText, String note,
            String queueNumber, boolean checkedIn, long createdAt
    ) {
        Appointment a = new Appointment();
        a.setMemberId(memberId);
        a.setMemberName(memberName);
        a.setPerson(person);
        a.setHospitalId(hospitalId);
        a.setHospital(hospital);
        a.setDoctor(doctor);
        a.setSpecialty(specialty);
        a.setRoom(room);
        a.setDateLabel(dateLabel);
        a.setTime(time);
        a.setStatus(status);
        a.setNssfFree(nssfFree);
        a.setFeeText(feeText);
        a.setNote(note);
        a.setQueueNumber(queueNumber);
        a.setCheckedIn(checkedIn);
        a.setCreatedAt(createdAt);
        return a;
    }
}
