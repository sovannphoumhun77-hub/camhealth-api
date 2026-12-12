package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Entity
public class Vaccination {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String memberId;
    private String name;
    private String dose;
    private String date;
    private String place;
    private boolean done;

    public Vaccination() {}

    public Vaccination(String memberId, String name, String dose, String date, String place, boolean done) {
        this.memberId = memberId;
        this.name = name;
        this.dose = dose;
        this.date = date;
        this.place = place;
        this.done = done;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public boolean isDone() { return done; }
    public void setDone(boolean done) { this.done = done; }
}
