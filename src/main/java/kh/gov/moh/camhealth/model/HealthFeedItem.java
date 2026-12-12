package kh.gov.moh.camhealth.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
public class HealthFeedItem {
    @Id
    private String id;
    private String tag;
    private boolean isVideo;
    private String duration;
    private String title;
    @Column(length = 1000)
    private String summary;
    private String accent;
    private String icon;

    public HealthFeedItem() {}

    public HealthFeedItem(String id, String tag, boolean isVideo, String duration, String title, String summary, String accent, String icon) {
        this.id = id;
        this.tag = tag;
        this.isVideo = isVideo;
        this.duration = duration;
        this.title = title;
        this.summary = summary;
        this.accent = accent;
        this.icon = icon;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }
    public boolean isVideo() { return isVideo; }
    public void setVideo(boolean video) { isVideo = video; }
    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getAccent() { return accent; }
    public void setAccent(String accent) { this.accent = accent; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
}
