package kh.gov.moh.camhealth.service;

import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;

/**
 * Core MoH Central Hub exchange service shared by both the Shared Web Portal
 * and Dedicated Hospital Spoke Servers (Bakong-style hub-and-spoke).
 */
@Service
public class HubExchangeService {

    private final HospitalRepository hospitalRepo;
    private final CitizenMemberRepository memberRepo;
    private final MedicalRecordRepository recordRepo;
    private final LabReportRepository labRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final VaccinationRepository vaccineRepo;
    private final MedicalAlertRepository alertRepo;
    private final AccessAuditLogRepository auditRepo;
    private final CamdxSandboxService camdxService;
    private final MemberProfileAssembler assembler;
    private final HospitalReferralRepository referralRepo;
    private final AppointmentRepository appointmentRepo;

    public HubExchangeService(
            HospitalRepository hospitalRepo,
            CitizenMemberRepository memberRepo,
            MedicalRecordRepository recordRepo,
            LabReportRepository labRepo,
            PrescriptionRepository prescriptionRepo,
            VaccinationRepository vaccineRepo,
            MedicalAlertRepository alertRepo,
            AccessAuditLogRepository auditRepo,
            CamdxSandboxService camdxService,
            MemberProfileAssembler assembler,
            HospitalReferralRepository referralRepo,
            AppointmentRepository appointmentRepo
    ) {
        this.hospitalRepo = hospitalRepo;
        this.memberRepo = memberRepo;
        this.recordRepo = recordRepo;
        this.labRepo = labRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.vaccineRepo = vaccineRepo;
        this.alertRepo = alertRepo;
        this.auditRepo = auditRepo;
        this.camdxService = camdxService;
        this.assembler = assembler;
        this.referralRepo = referralRepo;
        this.appointmentRepo = appointmentRepo;
    }

    public Optional<CitizenMember> findOrImportCitizen(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        if (query.isEmpty()) return Optional.empty();
        String qLower = query.toLowerCase();
        String qUpper = query.toUpperCase();

        Optional<CitizenMember> found = memberRepo.findByHealthIdIgnoreCaseOrNationalIdIgnoreCase(query, query);
        if (!found.isPresent()) {
            found = memberRepo.findAll().stream()
                    .filter(m -> m.getId().equalsIgnoreCase(query)
                            || (m.getNssfNumber() != null && m.getNssfNumber().equalsIgnoreCase(query))
                            || (m.getNationalId() != null && m.getNationalId().equalsIgnoreCase(query))
                            || m.getName().toLowerCase().contains(qLower)
                            || (m.getCoverage() != null && m.getCoverage().toLowerCase().contains(qLower) && qLower.length() >= 5))
                    .findFirst();
        }
        if (!found.isPresent()) {
            Map<String, Object> sp = camdxService.getNationalSocialProtectionSummary();
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> nssfList = (List<Map<String, Object>>) sp.getOrDefault("nssfCoverages", Collections.emptyList());
            for (Map<String, Object> item : nssfList) {
                String ref = String.valueOf(item.getOrDefault("program_record_ref", ""));
                String id = String.valueOf(item.getOrDefault("id", ""));
                String pid = String.valueOf(item.getOrDefault("person_id", ""));
                if ((ref.equalsIgnoreCase(query) || id.equalsIgnoreCase(query)) && pid.toUpperCase().startsWith("PERSON-")) {
                    return findOrImportCitizen(pid);
                }
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> idPoorList = (List<Map<String, Object>>) sp.getOrDefault("idPoorCoverages", Collections.emptyList());
            for (Map<String, Object> item : idPoorList) {
                String ref = String.valueOf(item.getOrDefault("program_record_ref", ""));
                String id = String.valueOf(item.getOrDefault("id", ""));
                String hh = String.valueOf(item.getOrDefault("household_id", ""));
                if (ref.equalsIgnoreCase(query) || id.equalsIgnoreCase(query) || hh.equalsIgnoreCase(query)) {
                    String mappedPerson = hh.replaceAll("[^0-9]", "");
                    if (!mappedPerson.isEmpty()) {
                        String candidate = "PERSON-" + String.format("%04d", Integer.parseInt(mappedPerson));
                        Optional<CitizenMember> resolved = findOrImportCitizen(candidate);
                        if (resolved.isPresent()) return resolved;
                    }
                    return findOrImportCitizen("PERSON-0001");
                }
            }
        }
        if (!found.isPresent() && qUpper.startsWith("PERSON-")) {
            found = importPersonLiveFromCamdx(qUpper);
        }
        return found;
    }

    public Optional<Map<String, Object>> lookupCitizenWithAudit(String query, String hospitalName, String actor, String sourceLabel) {
        Optional<CitizenMember> found = findOrImportCitizen(query);
        if (!found.isPresent()) return Optional.empty();

        CitizenMember m = found.get();
        auditRepo.save(new AccessAuditLog(
                m.getId(),
                hospitalName,
                hospitalName + " • " + sourceLabel,
                actor + " retrieved shared MoH profile (" + m.getHealthId() + ") via CamDX",
                "Just now",
                System.currentTimeMillis()
        ));
        return Optional.of(assembler.toProfileMap(m));
    }

    public Optional<CitizenMember> importPersonLiveFromCamdx(String personId) {
        Map<String, Object> p = camdxService.fetchPerson(personId);
        if (p.isEmpty()) return Optional.empty();

        String localId = personId.toLowerCase();
        CitizenMember m = memberRepo.findById(localId).orElse(new CitizenMember());
        m.setId(localId);
        m.setLabel(String.valueOf(p.getOrDefault("first_name_en", personId)));
        m.setHomeLabel(String.valueOf(p.getOrDefault("full_name", personId)));
        m.setSchedulePerson("Me");
        m.setScheduleTag("CamDX Live Citizen");
        m.setName(String.valueOf(p.getOrDefault("full_name", personId)));
        m.setKhmerName(String.valueOf(p.getOrDefault("full_name_kh", m.getName())));
        String dob = String.valueOf(p.getOrDefault("dob", "1992-01-01"));
        m.setDob(dob);
        m.setAge(calculateAgeLabel(dob));
        String g = String.valueOf(p.getOrDefault("gender", "F"));
        m.setGender("M".equalsIgnoreCase(g) ? "Male" : "Female");
        m.setHealthId(personId);
        m.setNationalId(String.valueOf(p.getOrDefault("assigned_identity_ref", personId)));

        Map<String, Object> social = camdxService.fetchCrossMinistryCoverage(personId);
        m.setNssfNumber(String.valueOf(social.getOrDefault("nssfRef", "N/A")));
        m.setCoverage(String.valueOf(social.getOrDefault("coverageLabel", "Standard Citizen")));
        String[] bloodTypes = {"O+", "A+", "B+", "AB+"};
        String[] districts = {"Chamkar Mon, Phnom Penh", "Daun Penh, Phnom Penh", "Toul Kork, Phnom Penh", "Mean Chey, Phnom Penh"};
        int seed = Math.abs(personId.hashCode());
        m.setPhone("+855 12 " + String.format("%03d %03d", 100 + (seed % 899), 100 + ((seed / 7) % 899)));
        m.setAddress(districts[seed % districts.length]);
        m.setBlood(bloodTypes[seed % bloodTypes.length]);
        m.setEmergency("MoH Registered Family Contact");
        m.setAuthBadge("Live CamDX Sync • " + p.getOrDefault("identity_status", "VERIFIED"));
        m.setChild(false);
        CitizenMember saved = memberRepo.save(m);

        String primaryFacility = "Tonle Basak community clinic";
        if (recordRepo.findByMemberIdOrderByIdDesc(saved.getId()).isEmpty()) {
            List<Map<String, Object>> summaries = camdxService.fetchPersonClinicalSummaries(personId);
            for (Map<String, Object> s : summaries) {
                String fid = String.valueOf(s.getOrDefault("facility_id", "FACILITY-0001"));
                String hospName = hospitalRepo.findById(fid).map(Hospital::getName).orElse(fid);
                primaryFacility = hospName;
                String recDate = String.valueOf(s.getOrDefault("record_date", "2026-12-01"));
                String detail = s.get("vaccination_summary") != null
                        ? String.valueOf(s.get("vaccination_summary"))
                        : (s.get("follow_up_on") != null
                                ? "Follow-up scheduled: " + s.get("follow_up_on")
                                : "CamDX Clinical Summary " + s.get("id"));
                recordRepo.save(new MedicalRecord(saved.getId(), recDate, "CamDX Clinical Summary (" + s.get("id") + ")", "MoH Practitioner", hospName, detail));
            }
            List<Map<String, Object>> refs = camdxService.fetchPersonReferrals(personId);
            for (Map<String, Object> r : refs) {
                String fromFid = String.valueOf(r.getOrDefault("from_facility_id", "FACILITY-0001"));
                String toFid = String.valueOf(r.getOrDefault("to_facility_id", "FACILITY-0002"));
                String fromName = hospitalRepo.findById(fromFid).map(Hospital::getName).orElse(fromFid);
                String toName = hospitalRepo.findById(toFid).map(Hospital::getName).orElse(toFid);
                recordRepo.save(new MedicalRecord(
                        saved.getId(),
                        "CamDX Referral",
                        "Prior Referral " + r.getOrDefault("id", "") + " (" + r.getOrDefault("status", "ISSUED") + ")",
                        "MoH Referring Clinician",
                        fromName,
                        "Referred to " + toName + " • Summary " + r.getOrDefault("clinical_summary_id", "")
                ));
            }
        }
        seedBaselineClinicalDataIfMissing(saved.getId(), primaryFacility);
        return Optional.of(saved);
    }

    private String calculateAgeLabel(String dob) {
        try {
            int years = Period.between(LocalDate.parse(dob), LocalDate.now()).getYears();
            return Math.max(0, years) + " yrs";
        } catch (Exception e) {
            return "34 yrs";
        }
    }

    /** Mock baseline clinical vitals/Rx/vaccines in H2 for fields not exposed by the CamDX Sandbox API. */
    private void seedBaselineClinicalDataIfMissing(String memberId, String facilityName) {
        if (labRepo.findByMemberIdOrderByIdDesc(memberId).isEmpty()) {
            labRepo.save(new LabReport(memberId, "Baseline CBC & Glucose Screening", "01 Dec 2026", "Hb 13.8 g/dL • Glucose 98 mg/dL", "Normal", facilityName));
        }
        if (prescriptionRepo.findByMemberIdOrderByIdDesc(memberId).isEmpty()) {
            prescriptionRepo.save(new Prescription(memberId, "Vitamin B Complex / Folic Acid", "1 tablet", "Once daily after breakfast", 2, true, facilityName));
        }
        if (vaccineRepo.findByMemberId(memberId).isEmpty()) {
            vaccineRepo.save(new Vaccination(memberId, "Adult Routine & COVID-19 Booster", "Up to date", "01 Dec 2026", facilityName, true));
        }
        if (alertRepo.findByMemberId(memberId).isEmpty()) {
            alertRepo.save(new MedicalAlert(memberId, "No Known Drug Allergies", "Baseline MoH Hub screening verified at " + facilityName, "low"));
        }
    }

    public HospitalReferral createReferralAndAudit(CitizenMember member, Hospital fromHosp, Hospital toHosp,
                                                   String urgency, String specialty, String reason) {
        HospitalReferral r = new HospitalReferral();
        r.setMemberId(member.getId());
        r.setMemberName(member.getName());
        r.setHealthId(member.getHealthId());
        r.setFromHospitalId(fromHosp.getId());
        r.setFromHospitalName(fromHosp.getName());
        r.setToHospitalId(toHosp.getId());
        r.setToHospitalName(toHosp.getName());
        r.setUrgency(urgency);
        r.setSpecialty(specialty);
        r.setReason(reason);
        r.setStatus("Pending");
        r.setCreatedAt(System.currentTimeMillis());

        HospitalReferral saved = referralRepo.save(r);
        auditRepo.save(new AccessAuditLog(
                member.getId(),
                fromHosp.getName(),
                fromHosp.getName() + " → " + toHosp.getName(),
                "Referred patient (" + saved.getUrgency() + " • " + saved.getSpecialty() + ") via MoH Hub",
                "Just now",
                System.currentTimeMillis()
        ));
        return saved;
    }

    public Optional<HospitalReferral> respondReferralAndAudit(Long id, String status) {
        return referralRepo.findById(id).map(ref -> {
            ref.setStatus(status);
            HospitalReferral saved = referralRepo.save(ref);

            if ("Accepted".equalsIgnoreCase(status)) {
                Hospital target = hospitalRepo.findById(ref.getToHospitalId()).orElse(null);
                CitizenMember member = memberRepo.findById(ref.getMemberId()).orElse(null);
                Appointment appt = new Appointment();
                appt.setMemberId(ref.getMemberId());
                appt.setMemberName(ref.getMemberName());
                appt.setPerson(member != null ? member.getSchedulePerson() : "Me");
                appt.setHospitalId(ref.getToHospitalId());
                appt.setHospital(ref.getToHospitalName());
                appt.setDoctor(target != null ? target.getDoctor() : "On-Call Specialist");
                appt.setSpecialty(ref.getSpecialty());
                appt.setRoom(target != null ? target.getRoom() : "Referral Desk");
                appt.setDateLabel("Tomorrow");
                appt.setTime("09:00 AM");
                appt.setStatus("Confirmed");
                appt.setNssfFree(target == null || target.isNssfFree());
                appt.setFeeText((target == null || target.isNssfFree()) ? "0 KHR • NSSF Referral" : target.getFinalFee());
                appt.setNote("Referred from " + ref.getFromHospitalName() + ": " + ref.getReason());
                appt.setQueueNumber("#R" + ref.getId());
                appt.setCheckedIn(false);
                appt.setCreatedAt(System.currentTimeMillis());
                appointmentRepo.save(appt);
            }

            auditRepo.save(new AccessAuditLog(
                    ref.getMemberId(),
                    ref.getToHospitalName(),
                    ref.getToHospitalName() + " • Referral " + status,
                    "Hospital responded \"" + status + "\" for referral from " + ref.getFromHospitalName(),
                    "Just now",
                    System.currentTimeMillis()
            ));
            return saved;
        });
    }
}
