package kh.gov.moh.camhealth.controller;

import kh.gov.moh.camhealth.model.*;
import kh.gov.moh.camhealth.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentRepository appointmentRepo;
    private final HospitalRepository hospitalRepo;
    private final CitizenMemberRepository memberRepo;
    private final ClinicMessageRepository messageRepo;
    private final AccessAuditLogRepository auditRepo;
    private final AtomicInteger queueSeq = new AtomicInteger(43);

    public AppointmentController(
            AppointmentRepository appointmentRepo,
            HospitalRepository hospitalRepo,
            CitizenMemberRepository memberRepo,
            ClinicMessageRepository messageRepo,
            AccessAuditLogRepository auditRepo
    ) {
        this.appointmentRepo = appointmentRepo;
        this.hospitalRepo = hospitalRepo;
        this.memberRepo = memberRepo;
        this.messageRepo = messageRepo;
        this.auditRepo = auditRepo;
    }

    @GetMapping
    public List<Appointment> listAppointments(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) String person,
            @RequestParam(required = false) String hospitalId
    ) {
        List<Appointment> all = appointmentRepo.findAllByOrderByIdDesc();
        if (memberId != null && !memberId.isEmpty()) {
            all = appointmentRepo.findByMemberIdOrderByIdDesc(memberId);
        } else if (hospitalId != null && !hospitalId.isEmpty() && !hospitalId.equalsIgnoreCase("ALL")) {
            all = appointmentRepo.findByHospitalIdOrderByIdDesc(hospitalId);
        }
        if (person != null && !person.isEmpty()) {
            List<Appointment> filtered = new ArrayList<>();
            for (Appointment a : all) {
                if (person.equalsIgnoreCase(a.getPerson())) filtered.add(a);
            }
            return filtered;
        }
        return all;
    }

    @PostMapping
    public Appointment createAppointment(@RequestBody Map<String, String> body) {
        String person = body.getOrDefault("person", "Me");
        String memberId = body.getOrDefault("memberId", "");
        CitizenMember member = memberRepo.findById(memberId).orElseGet(() ->
                memberRepo.findAll().stream()
                        .filter(m -> person.equalsIgnoreCase(m.getSchedulePerson()) || person.equalsIgnoreCase(m.getLabel()))
                        .findFirst()
                        .orElse(memberRepo.findById("sokha").orElse(null))
        );

        String hospitalId = body.getOrDefault("hospitalId", "");
        Hospital hospital = (!hospitalId.isEmpty() ? hospitalRepo.findById(hospitalId) : Optional.<Hospital>empty())
                .orElseGet(() -> hospitalRepo.findAll().stream()
                        .filter(h -> h.getName().equalsIgnoreCase(body.getOrDefault("hospital", "")))
                        .findFirst()
                        .orElseGet(() -> hospitalRepo.findAll().stream().findFirst().orElse(null)));

        Appointment appt = new Appointment();
        appt.setMemberId(member != null ? member.getId() : "sokha");
        appt.setMemberName(member != null ? member.getName() : "CHAN BOPHA");
        appt.setPerson(member != null ? member.getSchedulePerson() : person);

        if (hospital != null) {
            appt.setHospitalId(hospital.getId());
            appt.setHospital(hospital.getName());
            appt.setDoctor(hospital.getDoctor());
            appt.setSpecialty(hospital.getSpecialty());
            appt.setRoom(hospital.getRoom());
            appt.setNssfFree(hospital.isNssfFree());
            appt.setFeeText(hospital.isNssfFree() ? "0 KHR • NSSF" : hospital.getFinalFee());
        } else {
            appt.setHospitalId("1");
            appt.setHospital(body.getOrDefault("hospital", "Calmette Hospital"));
            appt.setDoctor(body.getOrDefault("doctor", "Dr. Chan Dara"));
            appt.setSpecialty(body.getOrDefault("specialty", "General Care"));
            appt.setRoom("Main Clinic");
            appt.setNssfFree(true);
            appt.setFeeText("0 KHR • NSSF");
        }

        appt.setDateLabel(body.getOrDefault("dateLabel", "Tue, 15 Dec"));
        appt.setTime(body.getOrDefault("time", "08:30 AM"));
        appt.setStatus("Confirmed");
        String note = body.getOrDefault("note", "").trim();
        appt.setNote(note.isEmpty() ? null : note);
        appt.setQueueNumber("#" + queueSeq.getAndIncrement());
        appt.setCheckedIn(false);
        appt.setCreatedAt(System.currentTimeMillis());

        Appointment saved = appointmentRepo.save(appt);

        auditRepo.save(new AccessAuditLog(
                saved.getMemberId(),
                saved.getHospital(),
                saved.getHospital() + " • Booking Hub",
                "Appointment " + saved.getQueueNumber() + " booked & NSSF synced via MoH Hub",
                "Just now",
                System.currentTimeMillis()
        ));

        return saved;
    }

    @PatchMapping("/{id}/check-in")
    public ResponseEntity<Appointment> toggleCheckIn(@PathVariable Long id, @RequestBody(required = false) Map<String, Boolean> body) {
        return appointmentRepo.findById(id).map(appt -> {
            boolean nextVal = (body != null && body.containsKey("checkedIn"))
                    ? Boolean.TRUE.equals(body.get("checkedIn"))
                    : !appt.isCheckedIn();
            appt.setCheckedIn(nextVal);
            return ResponseEntity.ok(appointmentRepo.save(appt));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Appointment> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return appointmentRepo.findById(id).map(appt -> {
            if (body.containsKey("status") && !body.get("status").trim().isEmpty()) {
                appt.setStatus(body.get("status").trim());
            }
            if (body.containsKey("dateLabel") && !body.get("dateLabel").trim().isEmpty()) {
                appt.setDateLabel(body.get("dateLabel").trim());
            }
            if (body.containsKey("time") && !body.get("time").trim().isEmpty()) {
                appt.setTime(body.get("time").trim());
            }
            if (body.containsKey("note")) {
                appt.setNote(body.get("note"));
            }
            Appointment saved = appointmentRepo.save(appt);

            auditRepo.save(new AccessAuditLog(
                    saved.getMemberId(),
                    saved.getHospital(),
                    saved.getHospital() + " • Clinic Desk",
                    "Updated appointment " + saved.getQueueNumber() + " status to " + saved.getStatus(),
                    "Just now",
                    System.currentTimeMillis()
            ));

            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/messages")
    public List<ClinicMessage> getMessages(@PathVariable Long id) {
        List<ClinicMessage> list = messageRepo.findByAppointmentIdOrderByCreatedAtAsc(id);
        if (list.isEmpty()) {
            Appointment appt = appointmentRepo.findById(id).orElse(null);
            if (appt != null) {
                ClinicMessage welcome = new ClinicMessage();
                welcome.setAppointmentId(id);
                welcome.setDoctorName(appt.getDoctor());
                welcome.setHospitalName(appt.getHospital());
                welcome.setSender("doc");
                welcome.setText("Hello, this is " + appt.getDoctor() + "'s desk at " + appt.getHospital() + ". How can we assist you?");
                welcome.setCreatedAt(System.currentTimeMillis());
                messageRepo.save(welcome);
                return Collections.singletonList(welcome);
            }
        }
        return list;
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<List<ClinicMessage>> postMessage(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String text = body.getOrDefault("text", "").trim();
        if (text.isEmpty()) return ResponseEntity.badRequest().build();
        String sender = body.getOrDefault("sender", "me");

        return appointmentRepo.findById(id).map(appt -> {
            ClinicMessage msg = new ClinicMessage();
            msg.setAppointmentId(id);
            msg.setDoctorName(appt.getDoctor());
            msg.setHospitalName(appt.getHospital());
            msg.setSender(sender);
            msg.setText(text);
            msg.setCreatedAt(System.currentTimeMillis());
            messageRepo.save(msg);

            if ("me".equals(sender)) {
                ClinicMessage ack = new ClinicMessage();
                ack.setAppointmentId(id);
                ack.setDoctorName(appt.getDoctor());
                ack.setHospitalName(appt.getHospital());
                ack.setSender("doc");
                ack.setText("Received at " + appt.getHospital() + " Portal (" + appt.getDoctor() + "'s desk). A nurse will respond shortly.");
                ack.setCreatedAt(System.currentTimeMillis() + 1);
                messageRepo.save(ack);
            }

            return ResponseEntity.ok(messageRepo.findByAppointmentIdOrderByCreatedAtAsc(id));
        }).orElse(ResponseEntity.notFound().build());
    }
}
