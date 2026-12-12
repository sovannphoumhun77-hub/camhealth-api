package kh.gov.moh.camhealth.controller;

import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import kh.gov.moh.camhealth.service.DataEfOpenApiService;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final CitizenMemberRepository memberRepo;
    private final AppointmentRepository appointmentRepo;
    private final PrescriptionRepository prescriptionRepo;
    private final HealthFeedItemRepository feedRepo;
    private final HospitalRepository hospitalRepo;
    private final DataEfOpenApiService dataEfService;

    public DashboardController(
            CitizenMemberRepository memberRepo,
            AppointmentRepository appointmentRepo,
            PrescriptionRepository prescriptionRepo,
            HealthFeedItemRepository feedRepo,
            HospitalRepository hospitalRepo,
            DataEfOpenApiService dataEfService
    ) {
        this.memberRepo = memberRepo;
        this.appointmentRepo = appointmentRepo;
        this.prescriptionRepo = prescriptionRepo;
        this.feedRepo = feedRepo;
        this.hospitalRepo = hospitalRepo;
        this.dataEfService = dataEfService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> getDashboard() {
        CitizenMember primary = memberRepo.findById("sokha").orElse(null);

        Map<String, Object> personCards = new LinkedHashMap<>();
        for (CitizenMember m : memberRepo.findAll()) {
            List<Appointment> activeAppts = appointmentRepo.findByMemberIdOrderByIdDesc(m.getId()).stream()
                    .filter(a -> "Confirmed".equals(a.getStatus()) || "Doctor Updated".equals(a.getStatus()))
                    .collect(Collectors.toList());
            List<Prescription> meds = prescriptionRepo.findByMemberIdOrderByIdDesc(m.getId());

            Map<String, Object> card = new LinkedHashMap<>();
            card.put("memberKey", m.getId());
            if (!activeAppts.isEmpty()) {
                Appointment next = activeAppts.get(0);
                String tagPrefix = m.getId().equals("mother") ? "MONTHLY DIABETES VISIT"
                        : m.getId().equals("child") ? "CHILD VACCINE" : "NEXT VISIT";
                card.put("visitTag", tagPrefix + (next.isNssfFree() ? " • NSSF FREE" : ""));
                card.put("visitTitle", next.getDateLabel() + ", " + next.getTime());
                card.put("visitSub", next.getDoctor() + " • " + next.getHospital() + " (" + next.getSpecialty() + ")");
                card.put("queueBadge", m.getId().equals("mother")
                        ? "Senior 65+ " + next.getQueueNumber()
                        : (next.isCheckedIn() ? "Checked In " + next.getQueueNumber() : "Queue " + next.getQueueNumber()));
            } else {
                card.put("visitTag", "NO UPCOMING VISIT");
                card.put("visitTitle", "Book an Appointment");
                card.put("visitSub", "Choose an NSSF-verified MoH hospital");
                card.put("queueBadge", "Available");
            }

            if (m.getId().equals("child")) {
                card.put("medTitle", "Child Growth & Vaccines");
                card.put("medSub", "2/3 vaccines completed • On track");
            } else if (!meds.isEmpty()) {
                Prescription p = meds.get(0);
                card.put("medTitle", meds.size() > 1 ? meds.get(0).getName() + " & " + meds.get(1).getName() : p.getName());
                card.put("medSub", p.isRefillRequested()
                        ? "Refill requested • Synced to MoH Hub"
                        : p.getRefills() + " refills left • Covered by NSSF");
            } else {
                card.put("medTitle", "No active prescriptions");
                card.put("medSub", "Synced with MoH Pharmacy");
            }

            personCards.put(m.getHomeLabel(), card);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("userName", primary != null ? toTitleCase(primary.getName()) : "Chan Bopha");
        res.put("nssfActive", true);
        res.put("personDashboard", personCards);
        res.put("healthFeed", feedRepo.findAll());
        res.put("environment", dataEfService.getEnvironmentSummary("Phnom Penh"));
        res.put("exchangeRate", dataEfService.getUsdExchangeRate());
        return res;
    }

    @GetMapping("/health-feed")
    public List<HealthFeedItem> getHealthFeed() {
        return feedRepo.findAll();
    }

    @PostMapping("/ai/chat")
    public Map<String, Object> chat(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "").trim();
        String lower = message.toLowerCase();

        String reply;
        if (lower.contains("sleep") || lower.contains("rest")) {
            reply = "Good sleep (7–8 hours) helps regulate blood pressure and blood sugar. Try keeping a fixed bedtime, avoiding caffeine after 2 PM, and putting screens away 30 minutes before sleeping.";
        } else if (lower.contains("blood") || lower.contains("diet") || lower.contains("food") || lower.contains("bp")) {
            reply = "Low-sodium Cambodian meal ideas:\n• Breakfast: Rice porridge (បបរស) with steamed fish and ginger, low salt.\n• Lunch: Stir-fried morning glory with garlic and grilled chicken breast.\n• Dinner: Sour fish soup (សម្លម្ជូរ) with plenty of vegetables and brown rice.";
        } else if (lower.contains("khmer") || lower.contains("translat")) {
            reply = "Khmer translation:\n\"លេបថ្នាំ ១ គ្រាប់ រៀងរាល់ព្រឹក បន្ទាប់ពីញ៉ាំអាហាររួច\" (Take 1 tablet every morning after breakfast). Ask anytime if you want your prescription instructions translated!";
        } else if (lower.contains("nssf") || lower.contains("hospital") || lower.contains("clinic")) {
            List<Hospital> nssfHospitals = hospitalRepo.findAll().stream()
                    .filter(Hospital::isNssfFree)
                    .collect(Collectors.toList());
            String names = nssfHospitals.stream()
                    .map(h -> h.getName() + " (" + h.getWaitTime() + ")")
                    .collect(Collectors.joining(", "));
            reply = "Live MoH Hub NSSF Hospitals accepting free visits right now: " + names
                    + ". Open the Hospitals tab on CamHealth to view live distance, wait time, and book an appointment.";
        } else if (lower.contains("aqi") || lower.contains("air") || lower.contains("weather") || lower.contains("uv") || lower.contains("outdoor")) {
            Map<String, Object> env = dataEfService.getEnvironmentSummary("Phnom Penh");
            reply = "Live DataEF Phnom Penh Health Weather (data.mef.gov.kh):\n"
                    + "• Temp: " + env.get("tempC") + "°C (" + env.get("condition") + "), Humidity: " + env.get("humidity") + "%\n"
                    + "• UV Index: " + env.get("uvIndex") + " | PM2.5: " + env.get("pm25") + " µg/m³ (" + env.get("aqiStatus") + ")\n"
                    + "Advice: " + env.get("advisory");
        } else if (lower.contains("rate") || lower.contains("usd") || lower.contains("khr") || lower.contains("exchange")) {
            Map<String, Object> fx = dataEfService.getUsdExchangeRate();
            reply = "Official NBC Exchange Rate from DataEF (data.mef.gov.kh): 1 USD = "
                    + fx.get("rate") + " KHR (valid " + fx.get("validDate") + "). Used automatically on your KHQR medical bills.";
        } else if (lower.contains("heart") || lower.contains("health")) {
            reply = "For heart health: aim for 30 minutes of brisk walking daily, reduce salty fish sauce and processed foods, drink 1.5–2L of water, and take prescribed medications on schedule. Consult a verified MoH doctor on CamHealth for medical diagnoses.";
        } else {
            reply = "Thanks for asking CamHealth AI! I am connected to the MoH Central Hub and can help with wellness tips, Khmer/English medical translation, blood pressure diet plans, and finding NSSF-verified hospitals. For personal diagnosis, please consult a verified MoH doctor.";
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("reply", reply);
        res.put("source", "MoH CamHealth AI Hub");
        return res;
    }

    private String toTitleCase(String input) {
        if (input == null || input.isEmpty()) return "Chan Bopha";
        String[] parts = input.toLowerCase().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
            }
        }
        return sb.toString();
    }
}
