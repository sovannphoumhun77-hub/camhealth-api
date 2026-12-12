package kh.gov.moh.camhealth.model;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
public class UserSettings {
    @Id
    private String email;
    private String boundPhone;
    private boolean khmerLang;
    private boolean biometricLock;
    private boolean voiceAlerts;
    private boolean largeText;
    private boolean queueAlerts;
    private boolean familyAlerts;

    public UserSettings() {}

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getBoundPhone() { return boundPhone; }
    public void setBoundPhone(String boundPhone) { this.boundPhone = boundPhone; }
    public boolean isKhmerLang() { return khmerLang; }
    public void setKhmerLang(boolean khmerLang) { this.khmerLang = khmerLang; }
    public boolean isBiometricLock() { return biometricLock; }
    public void setBiometricLock(boolean biometricLock) { this.biometricLock = biometricLock; }
    public boolean isVoiceAlerts() { return voiceAlerts; }
    public void setVoiceAlerts(boolean voiceAlerts) { this.voiceAlerts = voiceAlerts; }
    public boolean isLargeText() { return largeText; }
    public void setLargeText(boolean largeText) { this.largeText = largeText; }
    public boolean isQueueAlerts() { return queueAlerts; }
    public void setQueueAlerts(boolean queueAlerts) { this.queueAlerts = queueAlerts; }
    public boolean isFamilyAlerts() { return familyAlerts; }
    public void setFamilyAlerts(boolean familyAlerts) { this.familyAlerts = familyAlerts; }
}
