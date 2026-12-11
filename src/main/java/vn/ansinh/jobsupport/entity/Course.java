package vn.ansinh.jobsupport.entity;

import jakarta.persistence.*;
import vn.ansinh.jobsupport.entity.enums.CourseFormat;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "provider_name", nullable = false, length = 200)
    private String providerName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CourseFormat format = CourseFormat.OFFLINE;

    @Column(length = 100)
    private String province;

    @Column(length = 255)
    private String address;

    @Column(name = "duration_weeks", nullable = false)
    private Integer durationWeeks = 4;

    @Column(name = "tuition_fee", nullable = false)
    private Long tuitionFee = 0L;

    @Column(name = "is_bhtn_supported", nullable = false)
    private boolean bhtnSupported = true;

    @Column(name = "registration_url", length = 500)
    private String registrationUrl;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "course_skills",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> skills = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (format == null) format = CourseFormat.OFFLINE;
        if (durationWeeks == null) durationWeeks = 4;
        if (tuitionFee == null) tuitionFee = 0L;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public CourseFormat getFormat() { return format; }
    public void setFormat(CourseFormat format) { this.format = format; }
    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Integer getDurationWeeks() { return durationWeeks; }
    public void setDurationWeeks(Integer durationWeeks) { this.durationWeeks = durationWeeks; }
    public Long getTuitionFee() { return tuitionFee; }
    public void setTuitionFee(Long tuitionFee) { this.tuitionFee = tuitionFee; }
    public boolean isBhtnSupported() { return bhtnSupported; }
    public void setBhtnSupported(boolean bhtnSupported) { this.bhtnSupported = bhtnSupported; }
    public String getRegistrationUrl() { return registrationUrl; }
    public void setRegistrationUrl(String registrationUrl) { this.registrationUrl = registrationUrl; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Set<Skill> getSkills() { return skills; }
    public void setSkills(Set<Skill> skills) { this.skills = skills; }
}
