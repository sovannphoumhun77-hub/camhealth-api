package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Entity
public class AccessAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String memberId;
    private String hospitalName;
    private String hospitalTitle;
    private String detail;
    private String timestampLabel;
    private long createdAt;

    public AccessAuditLog() {}

    public AccessAuditLog(String memberId, String hospitalName, String hospitalTitle, String detail, String timestampLabel, long createdAt) {
        this.memberId = memberId;
        this.hospitalName = hospitalName;
        this.hospitalTitle = hospitalTitle;
        this.detail = detail;
        this.timestampLabel = timestampLabel;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public String getHospitalName() { return hospitalName; }
    public void setHospitalName(String hospitalName) { this.hospitalName = hospitalName; }
    public String getHospitalTitle() { return hospitalTitle; }
    public void setHospitalTitle(String hospitalTitle) { this.hospitalTitle = hospitalTitle; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getTimestampLabel() { return timestampLabel; }
    public void setTimestampLabel(String timestampLabel) { this.timestampLabel = timestampLabel; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
