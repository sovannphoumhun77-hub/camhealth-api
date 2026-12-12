package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Entity
public class MedicalAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String memberId;
    private String title;
    private String detail;
    private String level; // high | medium

    public MedicalAlert() {}

    public MedicalAlert(String memberId, String title, String detail, String level) {
        this.memberId = memberId;
        this.title = title;
        this.detail = detail;
        this.level = level;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
}
