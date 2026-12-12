package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
public class UserAccount {
    @Id
    private String email;
    private String password;
    private String fullName;
    private String nationalId;
    private String nssfNumber;
    private String phone;
    private boolean camdxVerified;
    private String primaryMemberId;

    public UserAccount() {}

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getNationalId() { return nationalId; }
    public void setNationalId(String nationalId) { this.nationalId = nationalId; }
    public String getNssfNumber() { return nssfNumber; }
    public void setNssfNumber(String nssfNumber) { this.nssfNumber = nssfNumber; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isCamdxVerified() { return camdxVerified; }
    public void setCamdxVerified(boolean camdxVerified) { this.camdxVerified = camdxVerified; }
    public String getPrimaryMemberId() { return primaryMemberId; }
    public void setPrimaryMemberId(String primaryMemberId) { this.primaryMemberId = primaryMemberId; }
}
