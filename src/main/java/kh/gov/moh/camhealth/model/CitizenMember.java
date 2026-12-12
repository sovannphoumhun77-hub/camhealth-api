package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
public class CitizenMember {
    @Id
    private String id; // sokha | mother | child
    private String label; // Me | Grandma (78) | Child (7)
    private String homeLabel; // Myself | Grandma (78) | Child (7)
    private String schedulePerson; // Me | Grandma (78) | Dara (7)
    private String scheduleTag;
    private String name;
    private String khmerName;
    private String age;
    private String gender;
    private String dob;
    private String healthId;
    private String nationalId;
    private String nssfNumber;
    private String phone;
    private String address;
    private String blood;
    private String coverage;
    private String emergency;
    private String authBadge;
    private boolean isChild;
    private String monthlyNote;

    // Optional child birth info
    private String birthWeight;
    private String birthLength;
    private String birthHospital;
    private String birthDelivery;
    private String birthApgar;

    public CitizenMember() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getHomeLabel() { return homeLabel; }
    public void setHomeLabel(String homeLabel) { this.homeLabel = homeLabel; }
    public String getSchedulePerson() { return schedulePerson; }
    public void setSchedulePerson(String schedulePerson) { this.schedulePerson = schedulePerson; }
    public String getScheduleTag() { return scheduleTag; }
    public void setScheduleTag(String scheduleTag) { this.scheduleTag = scheduleTag; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getKhmerName() { return khmerName; }
    public void setKhmerName(String khmerName) { this.khmerName = khmerName; }
    public String getAge() { return age; }
    public void setAge(String age) { this.age = age; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getDob() { return dob; }
    public void setDob(String dob) { this.dob = dob; }
    public String getHealthId() { return healthId; }
    public void setHealthId(String healthId) { this.healthId = healthId; }
    public String getNationalId() { return nationalId; }
    public void setNationalId(String nationalId) { this.nationalId = nationalId; }
    public String getNssfNumber() { return nssfNumber; }
    public void setNssfNumber(String nssfNumber) { this.nssfNumber = nssfNumber; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getBlood() { return blood; }
    public void setBlood(String blood) { this.blood = blood; }
    public String getCoverage() { return coverage; }
    public void setCoverage(String coverage) { this.coverage = coverage; }
    public String getEmergency() { return emergency; }
    public void setEmergency(String emergency) { this.emergency = emergency; }
    public String getAuthBadge() { return authBadge; }
    public void setAuthBadge(String authBadge) { this.authBadge = authBadge; }
    public boolean isChild() { return isChild; }
    public void setChild(boolean child) { isChild = child; }
    public String getMonthlyNote() { return monthlyNote; }
    public void setMonthlyNote(String monthlyNote) { this.monthlyNote = monthlyNote; }
    public String getBirthWeight() { return birthWeight; }
    public void setBirthWeight(String birthWeight) { this.birthWeight = birthWeight; }
    public String getBirthLength() { return birthLength; }
    public void setBirthLength(String birthLength) { this.birthLength = birthLength; }
    public String getBirthHospital() { return birthHospital; }
    public void setBirthHospital(String birthHospital) { this.birthHospital = birthHospital; }
    public String getBirthDelivery() { return birthDelivery; }
    public void setBirthDelivery(String birthDelivery) { this.birthDelivery = birthDelivery; }
    public String getBirthApgar() { return birthApgar; }
    public void setBirthApgar(String birthApgar) { this.birthApgar = birthApgar; }
}
