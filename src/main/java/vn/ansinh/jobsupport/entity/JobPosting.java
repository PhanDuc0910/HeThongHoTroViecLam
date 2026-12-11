package vn.ansinh.jobsupport.entity;

import jakarta.persistence.*;
import vn.ansinh.jobsupport.entity.enums.EducationLevel;
import vn.ansinh.jobsupport.entity.enums.EmploymentType;
import vn.ansinh.jobsupport.entity.enums.JobStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "job_postings")
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employer_id", nullable = false)
    private EmployerProfile employer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "industry_id")
    private Industry industry;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String requirements;

    @Column(columnDefinition = "TEXT")
    private String benefits;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 30)
    private EmploymentType employmentType = EmploymentType.FULL_TIME;

    @Column(name = "salary_min")
    private Long salaryMin;

    @Column(name = "salary_max")
    private Long salaryMax;

    @Column(name = "salary_negotiable", nullable = false)
    private boolean salaryNegotiable = false;

    @Column(name = "positions_count", nullable = false)
    private Integer positionsCount = 1;

    @Column(nullable = false, length = 100)
    private String province;

    @Column(length = 100)
    private String district;

    @Column(name = "work_address", nullable = false, length = 255)
    private String workAddress;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "no_experience_required", nullable = false)
    private boolean noExperienceRequired = true;

    @Column(name = "min_experience_months", nullable = false)
    private Integer minExperienceMonths = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "min_education_level", nullable = false, length = 30)
    private EducationLevel minEducationLevel = EducationLevel.NONE;

    @Column(name = "auto_filter_max_distance_km")
    private Double autoFilterMaxDistanceKm;

    @Column(name = "auto_filter_min_match_score")
    private Integer autoFilterMinMatchScore;

    @Column(name = "require_verified_unemployment", nullable = false)
    private boolean requireVerifiedUnemployment = false;

    @Column(name = "deadline")
    private LocalDate deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private JobStatus status = JobStatus.PENDING_APPROVAL;

    @Column(name = "moderation_note", length = 500)
    private String moderationNote;

    @Column(name = "scam_warning_flags", length = 500)
    private String scamWarningFlags;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderated_by")
    private User moderatedBy;

    @Column(name = "moderated_at")
    private LocalDateTime moderatedAt;

    @Column(name = "views_count", nullable = false)
    private Integer viewsCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<JobSkill> requiredSkills = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (employmentType == null) employmentType = EmploymentType.FULL_TIME;
        if (positionsCount == null || positionsCount < 1) positionsCount = 1;
        if (minExperienceMonths == null) minExperienceMonths = 0;
        if (minEducationLevel == null) minEducationLevel = EducationLevel.NONE;
        if (status == null) status = JobStatus.PENDING_APPROVAL;
        if (viewsCount == null) viewsCount = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public EmployerProfile getEmployer() { return employer; }
    public void setEmployer(EmployerProfile employer) { this.employer = employer; }
    public Industry getIndustry() { return industry; }
    public void setIndustry(Industry industry) { this.industry = industry; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRequirements() { return requirements; }
    public void setRequirements(String requirements) { this.requirements = requirements; }
    public String getBenefits() { return benefits; }
    public void setBenefits(String benefits) { this.benefits = benefits; }
    public EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(EmploymentType employmentType) { this.employmentType = employmentType; }
    public Long getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Long salaryMin) { this.salaryMin = salaryMin; }
    public Long getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Long salaryMax) { this.salaryMax = salaryMax; }
    public boolean isSalaryNegotiable() { return salaryNegotiable; }
    public void setSalaryNegotiable(boolean salaryNegotiable) { this.salaryNegotiable = salaryNegotiable; }
    public Integer getPositionsCount() { return positionsCount; }
    public void setPositionsCount(Integer positionsCount) { this.positionsCount = positionsCount; }
    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getWorkAddress() { return workAddress; }
    public void setWorkAddress(String workAddress) { this.workAddress = workAddress; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public boolean isNoExperienceRequired() { return noExperienceRequired; }
    public void setNoExperienceRequired(boolean noExperienceRequired) { this.noExperienceRequired = noExperienceRequired; }
    public Integer getMinExperienceMonths() { return minExperienceMonths; }
    public void setMinExperienceMonths(Integer minExperienceMonths) { this.minExperienceMonths = minExperienceMonths; }
    public EducationLevel getMinEducationLevel() { return minEducationLevel; }
    public void setMinEducationLevel(EducationLevel minEducationLevel) { this.minEducationLevel = minEducationLevel; }
    public Double getAutoFilterMaxDistanceKm() { return autoFilterMaxDistanceKm; }
    public void setAutoFilterMaxDistanceKm(Double autoFilterMaxDistanceKm) { this.autoFilterMaxDistanceKm = autoFilterMaxDistanceKm; }
    public Integer getAutoFilterMinMatchScore() { return autoFilterMinMatchScore; }
    public void setAutoFilterMinMatchScore(Integer autoFilterMinMatchScore) { this.autoFilterMinMatchScore = autoFilterMinMatchScore; }
    public boolean isRequireVerifiedUnemployment() { return requireVerifiedUnemployment; }
    public void setRequireVerifiedUnemployment(boolean requireVerifiedUnemployment) { this.requireVerifiedUnemployment = requireVerifiedUnemployment; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public String getModerationNote() { return moderationNote; }
    public void setModerationNote(String moderationNote) { this.moderationNote = moderationNote; }
    public String getScamWarningFlags() { return scamWarningFlags; }
    public void setScamWarningFlags(String scamWarningFlags) { this.scamWarningFlags = scamWarningFlags; }
    public User getModeratedBy() { return moderatedBy; }
    public void setModeratedBy(User moderatedBy) { this.moderatedBy = moderatedBy; }
    public LocalDateTime getModeratedAt() { return moderatedAt; }
    public void setModeratedAt(LocalDateTime moderatedAt) { this.moderatedAt = moderatedAt; }
    public Integer getViewsCount() { return viewsCount; }
    public void setViewsCount(Integer viewsCount) { this.viewsCount = viewsCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Set<JobSkill> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(Set<JobSkill> requiredSkills) { this.requiredSkills = requiredSkills; }
}
