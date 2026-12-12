package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Entity
public class ChildMetricItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String memberId;
    private String kind; // growth | schoolHealth | schoolDental
    private String labelOrDate;
    private String titleOrValue;
    private String detailOrResult;
    private int pct;

    public ChildMetricItem() {}

    public ChildMetricItem(String memberId, String kind, String labelOrDate, String titleOrValue, String detailOrResult, int pct) {
        this.memberId = memberId;
        this.kind = kind;
        this.labelOrDate = labelOrDate;
        this.titleOrValue = titleOrValue;
        this.detailOrResult = detailOrResult;
        this.pct = pct;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getLabelOrDate() { return labelOrDate; }
    public void setLabelOrDate(String labelOrDate) { this.labelOrDate = labelOrDate; }
    public String getTitleOrValue() { return titleOrValue; }
    public void setTitleOrValue(String titleOrValue) { this.titleOrValue = titleOrValue; }
    public String getDetailOrResult() { return detailOrResult; }
    public void setDetailOrResult(String detailOrResult) { this.detailOrResult = detailOrResult; }
    public int getPct() { return pct; }
    public void setPct(int pct) { this.pct = pct; }
}
