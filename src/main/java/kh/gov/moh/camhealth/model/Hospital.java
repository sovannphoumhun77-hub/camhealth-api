package kh.gov.moh.camhealth.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
public class Hospital {
    @Id
    private String id;
    private String code;
    private String name;
    private String badge;
    private String category; // Public | Clinics
    private boolean hasEr;
    private boolean nssfFree;
    private String distance;
    private String waitTime;
    private String waitEst;
    private String doctor;
    private String specialty;
    private String room;
    private String regularFee;
    private String finalFee;
    private double lat;
    private double lng;
    private int availableBeds;
    private String referralStatus; // OPEN | BUSY | ER_ONLY
    private String nodeMode;       // SHARED_PORTAL | DEDICATED_SERVER
    private String nodeUrl;        // e.g. http://localhost:8081
    @JsonIgnore
    private String spokeKey;       // Bakong-style Hospital API key
    private boolean nodeOnline;
    private String lastSyncLabel;

    public Hospital() {}

    public Hospital(String id, String code, String name, String badge, String category, boolean hasEr,
                    boolean nssfFree, String distance, String waitTime, String waitEst, String doctor,
                    String specialty, String room, String regularFee, String finalFee, double lat, double lng) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.badge = badge;
        this.category = category;
        this.hasEr = hasEr;
        this.nssfFree = nssfFree;
        this.distance = distance;
        this.waitTime = waitTime;
        this.waitEst = waitEst;
        this.doctor = doctor;
        this.specialty = specialty;
        this.room = room;
        this.regularFee = regularFee;
        this.finalFee = finalFee;
        this.lat = lat;
        this.lng = lng;
        this.availableBeds = hasEr ? 18 : 6;
        this.referralStatus = "OPEN";
        this.nodeMode = "SHARED_PORTAL";
        this.spokeKey = "CAMHEALTH-SPOKE-" + code;
        this.nodeOnline = true;
        this.lastSyncLabel = "Shared MoH Portal";
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBadge() { return badge; }
    public void setBadge(String badge) { this.badge = badge; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public boolean isHasEr() { return hasEr; }
    public void setHasEr(boolean hasEr) { this.hasEr = hasEr; }
    public boolean isNssfFree() { return nssfFree; }
    public void setNssfFree(boolean nssfFree) { this.nssfFree = nssfFree; }
    public String getDistance() { return distance; }
    public void setDistance(String distance) { this.distance = distance; }
    public String getWaitTime() { return waitTime; }
    public void setWaitTime(String waitTime) { this.waitTime = waitTime; }
    public String getWaitEst() { return waitEst; }
    public void setWaitEst(String waitEst) { this.waitEst = waitEst; }
    public String getDoctor() { return doctor; }
    public void setDoctor(String doctor) { this.doctor = doctor; }
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public String getRegularFee() { return regularFee; }
    public void setRegularFee(String regularFee) { this.regularFee = regularFee; }
    public String getFinalFee() { return finalFee; }
    public void setFinalFee(String finalFee) { this.finalFee = finalFee; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public int getAvailableBeds() { return availableBeds; }
    public void setAvailableBeds(int availableBeds) { this.availableBeds = availableBeds; }
    public String getReferralStatus() { return referralStatus; }
    public void setReferralStatus(String referralStatus) { this.referralStatus = referralStatus; }
    public String getNodeMode() { return nodeMode; }
    public void setNodeMode(String nodeMode) { this.nodeMode = nodeMode; }
    public String getNodeUrl() { return nodeUrl; }
    public void setNodeUrl(String nodeUrl) { this.nodeUrl = nodeUrl; }
    public String getSpokeKey() { return spokeKey; }
    public void setSpokeKey(String spokeKey) { this.spokeKey = spokeKey; }
    public boolean isNodeOnline() { return nodeOnline; }
    public void setNodeOnline(boolean nodeOnline) { this.nodeOnline = nodeOnline; }
    public String getLastSyncLabel() { return lastSyncLabel; }
    public void setLastSyncLabel(String lastSyncLabel) { this.lastSyncLabel = lastSyncLabel; }
}
