package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Entity
public class Prescription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String memberId;
    private String name;
    private String dose;
    private String schedule;
    private int refills;
    private boolean active;
    private boolean refillRequested;
    private String hospital;

    public Prescription() {}

    public Prescription(String memberId, String name, String dose, String schedule, int refills, boolean active, String hospital) {
        this.memberId = memberId;
        this.name = name;
        this.dose = dose;
        this.schedule = schedule;
        this.refills = refills;
        this.active = active;
        this.refillRequested = false;
        this.hospital = hospital;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }
    public String getSchedule() { return schedule; }
    public void setSchedule(String schedule) { this.schedule = schedule; }
    public int getRefills() { return refills; }
    public void setRefills(int refills) { this.refills = refills; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isRefillRequested() { return refillRequested; }
    public void setRefillRequested(boolean refillRequested) { this.refillRequested = refillRequested; }
    public String getHospital() { return hospital; }
    public void setHospital(String hospital) { this.hospital = hospital; }
}
