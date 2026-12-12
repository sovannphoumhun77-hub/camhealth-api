package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
public class MedicalBill {
    @Id
    private String id;
    private String memberId;
    private String description;
    private String hospital;
    private String date;
    private String amount;
    private boolean paid;
    private String khqrRef;

    public MedicalBill() {}

    public MedicalBill(String id, String memberId, String description, String hospital, String date, String amount, boolean paid) {
        this.id = id;
        this.memberId = memberId;
        this.description = description;
        this.hospital = hospital;
        this.date = date;
        this.amount = amount;
        this.paid = paid;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getHospital() { return hospital; }
    public void setHospital(String hospital) { this.hospital = hospital; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getAmount() { return amount; }
    public void setAmount(String amount) { this.amount = amount; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
    public String getKhqrRef() { return khqrRef; }
    public void setKhqrRef(String khqrRef) { this.khqrRef = khqrRef; }
}
