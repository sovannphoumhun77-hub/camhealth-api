package kh.gov.moh.camhealth.service;

import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class MemberProfileAssembler {

    private final AppointmentRepository appointmentRepo;
    private final MedicalAlertRepository alertRepo;
    private final MedicalRecordRepository recordRepo;
    private final VaccinationRepository vaccineRepo;
    private final LabReportRepository labRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final MedicalDocumentRepository docRepo;
    private final MedicalBillRepository billRepo;
    private final ChildMetricItemRepository childMetricRepo;
    private final DataEfOpenApiService dataEfService;

    public MemberProfileAssembler(
            AppointmentRepository appointmentRepo,
            MedicalAlertRepository alertRepo,
            MedicalRecordRepository recordRepo,
            VaccinationRepository vaccineRepo,
            LabReportRepository labRepo,
            PrescriptionRepository prescriptionRepo,
            MedicalDocumentRepository docRepo,
            MedicalBillRepository billRepo,
            ChildMetricItemRepository childMetricRepo,
            DataEfOpenApiService dataEfService
    ) {
        this.appointmentRepo = appointmentRepo;
        this.alertRepo = alertRepo;
        this.recordRepo = recordRepo;
        this.vaccineRepo = vaccineRepo;
        this.labRepo = labRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.docRepo = docRepo;
        this.billRepo = billRepo;
        this.childMetricRepo = childMetricRepo;
        this.dataEfService = dataEfService;
    }

    public Map<String, Object> toProfileMap(CitizenMember m) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", m.getId());
        dto.put("label", m.getLabel());
        dto.put("homeLabel", m.getHomeLabel());
        dto.put("schedulePerson", m.getSchedulePerson());
        dto.put("scheduleTag", m.getScheduleTag());
        dto.put("name", m.getName());
        dto.put("khmer", m.getKhmerName());
        dto.put("age", m.getAge());
        dto.put("gender", m.getGender());
        dto.put("dob", m.getDob());
        dto.put("healthId", m.getHealthId());
        dto.put("nationalId", m.getNationalId());
        dto.put("nssfNumber", m.getNssfNumber());
        dto.put("phone", m.getPhone());
        dto.put("address", m.getAddress());
        dto.put("blood", m.getBlood());
        dto.put("coverage", m.getCoverage());
        dto.put("emergency", m.getEmergency());
        dto.put("authBadge", m.getAuthBadge());
        dto.put("isChild", m.isChild());
        dto.put("monthlyNote", m.getMonthlyNote());

        List<MedicalRecord> records = recordRepo.findByMemberIdOrderByIdDesc(m.getId());
        List<Vaccination> vaccines = vaccineRepo.findByMemberId(m.getId());
        List<LabReport> labs = labRepo.findByMemberIdOrderByIdDesc(m.getId());
        List<Prescription> meds = prescriptionRepo.findByMemberIdOrderByIdDesc(m.getId());

        dto.put("alerts", alertRepo.findByMemberId(m.getId()));
        dto.put("records", records);
        dto.put("vaccines", vaccines);
        dto.put("labs", labs);
        dto.put("meds", meds);
        dto.put("docs", docRepo.findByMemberId(m.getId()));

        Set<String> visitedHospitals = new LinkedHashSet<>();
        List<Map<String, Object>> sicknessTimeline = new ArrayList<>();
        for (MedicalRecord r : records) {
            if (r.getHospital() != null) visitedHospitals.add(r.getHospital());
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("type", "Diagnosis");
            ev.put("date", r.getDate());
            ev.put("hospital", r.getHospital());
            ev.put("doctor", r.getDoctor());
            ev.put("title", r.getTitle());
            ev.put("detail", r.getNote());
            sicknessTimeline.add(ev);
        }
        for (LabReport l : labs) {
            if (l.getHospital() != null) visitedHospitals.add(l.getHospital());
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("type", "Lab");
            ev.put("date", l.getDate());
            ev.put("hospital", l.getHospital());
            ev.put("doctor", l.getStatus() + " Result");
            ev.put("title", l.getName() + " (" + l.getResult() + ")");
            ev.put("detail", "Status: " + l.getStatus());
            sicknessTimeline.add(ev);
        }
        for (Prescription p : meds) {
            if (p.getHospital() != null) visitedHospitals.add(p.getHospital());
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("type", "Medication");
            ev.put("date", "Active Rx");
            ev.put("hospital", p.getHospital());
            ev.put("doctor", p.getDose());
            ev.put("title", p.getName());
            ev.put("detail", p.getSchedule() + " • " + p.getRefills() + " refills left");
            sicknessTimeline.add(ev);
        }
        for (Appointment a : appointmentRepo.findByMemberIdOrderByIdDesc(m.getId())) {
            if (a.getHospital() != null) visitedHospitals.add(a.getHospital());
        }
        dto.put("visitedHospitals", new ArrayList<>(visitedHospitals));
        dto.put("sicknessTimeline", sicknessTimeline);

        Map<String, Object> fx = dataEfService.getUsdExchangeRate();
        double usdRate = fx.get("rate") instanceof Number ? ((Number) fx.get("rate")).doubleValue() : 4073.0;
        List<Map<String, Object>> bills = new ArrayList<>();
        for (MedicalBill b : billRepo.findByMemberId(m.getId())) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", b.getId());
            row.put("memberId", b.getMemberId());
            row.put("description", b.getDescription());
            row.put("hospital", b.getHospital());
            row.put("date", b.getDate());
            row.put("amount", b.getAmount());
            row.put("amountUsd", dataEfService.formatKhrToUsd(b.getAmount(), usdRate));
            row.put("usdRate", usdRate);
            row.put("paid", b.isPaid());
            row.put("khqrRef", b.getKhqrRef());
            bills.add(row);
        }
        dto.put("bills", bills);

        List<Map<String, Object>> appts = new ArrayList<>();
        for (Appointment a : appointmentRepo.findByMemberIdOrderByIdDesc(m.getId())) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", String.valueOf(a.getId()));
            item.put("doctor", a.getDoctor());
            item.put("dept", a.getSpecialty());
            item.put("hospital", a.getHospital() + (a.isNssfFree() ? " (NSSF)" : ""));
            item.put("time", a.getDateLabel() + ", " + a.getTime());
            item.put("status", a.getStatus());
            appts.add(item);
        }
        dto.put("appointments", appts);

        if (m.isChild()) {
            Map<String, String> birth = new LinkedHashMap<>();
            birth.put("weight", m.getBirthWeight());
            birth.put("length", m.getBirthLength());
            birth.put("hospital", m.getBirthHospital());
            birth.put("delivery", m.getBirthDelivery());
            birth.put("apgar", m.getBirthApgar());
            dto.put("birth", birth);

            List<Map<String, Object>> growth = new ArrayList<>();
            for (ChildMetricItem g : childMetricRepo.findByMemberIdAndKind(m.getId(), "growth")) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("metric", g.getLabelOrDate());
                row.put("value", g.getTitleOrValue());
                row.put("percentile", g.getDetailOrResult());
                row.put("pct", g.getPct());
                growth.add(row);
            }
            dto.put("growth", growth);

            dto.put("schoolHealth", toCheckList(childMetricRepo.findByMemberIdAndKind(m.getId(), "schoolHealth")));
            dto.put("schoolDental", toCheckList(childMetricRepo.findByMemberIdAndKind(m.getId(), "schoolDental")));
        }

        return dto;
    }

    private List<Map<String, String>> toCheckList(List<ChildMetricItem> items) {
        List<Map<String, String>> list = new ArrayList<>();
        for (ChildMetricItem item : items) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("date", item.getLabelOrDate());
            row.put("check", item.getTitleOrValue());
            row.put("result", item.getDetailOrResult());
            list.add(row);
        }
        return list;
    }
}
