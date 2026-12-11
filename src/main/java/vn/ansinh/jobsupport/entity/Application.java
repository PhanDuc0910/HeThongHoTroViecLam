package vn.ansinh.jobsupport.entity;

import jakarta.persistence.*;
import vn.ansinh.jobsupport.entity.enums.ApplicationStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "applications", uniqueConstraints = {
        @UniqueConstraint(name = "uk_application_job_seeker", columnNames = {"job_id", "seeker_id"})
})
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private JobPosting job;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seeker_id", nullable = false)
    private JobSeekerProfile seeker;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;

    @Column(name = "match_score", nullable = false)
    private Double matchScore = 0.0;

    @Column(name = "skill_score", nullable = false)
    private Double skillScore = 0.0;

    @Column(name = "distance_score", nullable = false)
    private Double distanceScore = 0.0;

    @Column(name = "salary_score", nullable = false)
    private Double salaryScore = 0.0;

    @Column(name = "distance_km")
    private Double distanceKm;

    @Column(name = "auto_filter_passed", nullable = false)
    private boolean autoFilterPassed = true;

    @Column(name = "auto_filter_summary", length = 500)
    private String autoFilterSummary;

    @Column(name = "cover_note", columnDefinition = "TEXT")
    private String coverNote;

    @Column(name = "employer_note", length = 500)
    private String employerNote;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private LocalDateTime appliedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (appliedAt == null) appliedAt = now;
        if (updatedAt == null) updatedAt = now;
        if (status == null) status = ApplicationStatus.SUBMITTED;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public JobPosting getJob() { return job; }
    public void setJob(JobPosting job) { this.job = job; }
    public JobSeekerProfile getSeeker() { return seeker; }
    public void setSeeker(JobSeekerProfile seeker) { this.seeker = seeker; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public Double getMatchScore() { return matchScore; }
    public void setMatchScore(Double matchScore) { this.matchScore = matchScore; }
    public Double getSkillScore() { return skillScore; }
    public void setSkillScore(Double skillScore) { this.skillScore = skillScore; }
    public Double getDistanceScore() { return distanceScore; }
    public void setDistanceScore(Double distanceScore) { this.distanceScore = distanceScore; }
    public Double getSalaryScore() { return salaryScore; }
    public void setSalaryScore(Double salaryScore) { this.salaryScore = salaryScore; }
    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
    public boolean isAutoFilterPassed() { return autoFilterPassed; }
    public void setAutoFilterPassed(boolean autoFilterPassed) { this.autoFilterPassed = autoFilterPassed; }
    public String getAutoFilterSummary() { return autoFilterSummary; }
    public void setAutoFilterSummary(String autoFilterSummary) { this.autoFilterSummary = autoFilterSummary; }
    public String getCoverNote() { return coverNote; }
    public void setCoverNote(String coverNote) { this.coverNote = coverNote; }
    public String getEmployerNote() { return employerNote; }
    public void setEmployerNote(String employerNote) { this.employerNote = employerNote; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
