package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Entity
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String memberId;
    private String memberName;
    private String person; // Me | Grandma (78) | Dara (7)
    private String hospitalId;
    private String hospital;
    private String doctor;
    private String specialty;
    private String room;
    private String dateLabel;
    private String time;
    private String status; // Confirmed | Doctor Updated | Completed | Missed | Cancelled
    private boolean nssfFree;
    private String feeText;
    private String note;
    private String queueNumber;
    private boolean checkedIn;
    private long createdAt;

    public Appointment() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }
    public String getPerson() { return person; }
    public void setPerson(String person) { this.person = person; }
    public String getHospitalId() { return hospitalId; }
    public void setHospitalId(String hospitalId) { this.hospitalId = hospitalId; }
    public String getHospital() { return hospital; }
    public void setHospital(String hospital) { this.hospital = hospital; }
    public String getDoctor() { return doctor; }
    public void setDoctor(String doctor) { this.doctor = doctor; }
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public String getDateLabel() { return dateLabel; }
    public void setDateLabel(String dateLabel) { this.dateLabel = dateLabel; }
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isNssfFree() { return nssfFree; }
    public void setNssfFree(boolean nssfFree) { this.nssfFree = nssfFree; }
    public String getFeeText() { return feeText; }
    public void setFeeText(String feeText) { this.feeText = feeText; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getQueueNumber() { return queueNumber; }
    public void setQueueNumber(String queueNumber) { this.queueNumber = queueNumber; }
    public boolean isCheckedIn() { return checkedIn; }
    public void setCheckedIn(boolean checkedIn) { this.checkedIn = checkedIn; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
