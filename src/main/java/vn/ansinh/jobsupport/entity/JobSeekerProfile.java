package vn.ansinh.jobsupport.entity;

import jakarta.persistence.*;
import vn.ansinh.jobsupport.entity.enums.EducationLevel;
import vn.ansinh.jobsupport.entity.enums.Gender;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "job_seeker_profiles")
public class JobSeekerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "cccd_number", unique = true, length = 20)
    private String cccdNumber;

    @Column(name = "vneid_verified", nullable = false)
    private boolean vneidVerified = false;

    @Column(name = "vneid_verified_at")
    private LocalDateTime vneidVerifiedAt;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Gender gender;

    @Column(length = 100)
    private String province;

    @Column(length = 100)
    private String district;

    @Column(length = 100)
    private String ward;

    @Column(name = "address_detail", length = 255)
    private String addressDetail;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_level", nullable = false, length = 30)
    private EducationLevel educationLevel = EducationLevel.HIGH_SCHOOL;

    @Column(name = "experience_months", nullable = false)
    private Integer experienceMonths = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "desired_industry_id")
    private Industry desiredIndustry;

    @Column(name = "desired_job_title", length = 200)
    private String desiredJobTitle;

    @Column(name = "expected_salary_min")
    private Long expectedSalaryMin;

    @Column(name = "desired_radius_km", nullable = false)
    private Double desiredRadiusKm = 15.0;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "work_history_json", columnDefinition = "TEXT")
    private String workHistoryJson;

    @Column(name = "unemployment_start_date")
    private LocalDate unemploymentStartDate;

    @Column(name = "unemployment_reason", length = 500)
    private String unemploymentReason;

    @Column(name = "receiving_bhtn", nullable = false)
    private boolean receivingBhtn = false;

    @Column(name = "unemployment_proof_url", length = 500)
    private String unemploymentProofUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private VerificationStatus verificationStatus = VerificationStatus.UNSUBMITTED;

    @Column(name = "verification_note", length = 500)
    private String verificationNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by")
    private User verifiedBy;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "is_seeking_job", nullable = false)
    private boolean seekingJob = true;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "seekerProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<SeekerSkill> skills = new HashSet<>();

    @PrePersist
    @PreUpdate
    protected void onSave() {
        updatedAt = LocalDateTime.now();
        if (educationLevel == null) educationLevel = EducationLevel.HIGH_SCHOOL;
        if (experienceMonths == null) experienceMonths = 0;
        if (desiredRadiusKm == null || desiredRadiusKm <= 0) desiredRadiusKm = 15.0;
        if (verificationStatus == null) verificationStatus = VerificationStatus.UNSUBMITTED;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getCccdNumber() { return cccdNumber; }
    public void setCccdNumber(String cccdNumber) { this.cccdNumber = cccdNumber; }
    public boolean isVneidVerified() { return vneidVerified; }
    public void setVneidVerified(boolean vneidVerified) { this.vneidVerified = vneidVerified; }
    public LocalDateTime getVneidVerifiedAt() { return vneidVerifiedAt; }
    public void setVneidVerifiedAt(LocalDateTime vneidVerifiedAt) { this.vneidVerifiedAt = vneidVerifiedAt; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }
    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getWard() { return ward; }
    public void setWard(String ward) { this.ward = ward; }
    public String getAddressDetail() { return addressDetail; }
    public void setAddressDetail(String addressDetail) { this.addressDetail = addressDetail; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public EducationLevel getEducationLevel() { return educationLevel; }
    public void setEducationLevel(EducationLevel educationLevel) { this.educationLevel = educationLevel; }
    public Integer getExperienceMonths() { return experienceMonths; }
    public void setExperienceMonths(Integer experienceMonths) { this.experienceMonths = experienceMonths; }
    public Industry getDesiredIndustry() { return desiredIndustry; }
    public void setDesiredIndustry(Industry desiredIndustry) { this.desiredIndustry = desiredIndustry; }
    public String getDesiredJobTitle() { return desiredJobTitle; }
    public void setDesiredJobTitle(String desiredJobTitle) { this.desiredJobTitle = desiredJobTitle; }
    public Long getExpectedSalaryMin() { return expectedSalaryMin; }
    public void setExpectedSalaryMin(Long expectedSalaryMin) { this.expectedSalaryMin = expectedSalaryMin; }
    public Double getDesiredRadiusKm() { return desiredRadiusKm; }
    public void setDesiredRadiusKm(Double desiredRadiusKm) { this.desiredRadiusKm = desiredRadiusKm; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getWorkHistoryJson() { return workHistoryJson; }
    public void setWorkHistoryJson(String workHistoryJson) { this.workHistoryJson = workHistoryJson; }
    public LocalDate getUnemploymentStartDate() { return unemploymentStartDate; }
    public void setUnemploymentStartDate(LocalDate unemploymentStartDate) { this.unemploymentStartDate = unemploymentStartDate; }
    public String getUnemploymentReason() { return unemploymentReason; }
    public void setUnemploymentReason(String unemploymentReason) { this.unemploymentReason = unemploymentReason; }
    public boolean isReceivingBhtn() { return receivingBhtn; }
    public void setReceivingBhtn(boolean receivingBhtn) { this.receivingBhtn = receivingBhtn; }
    public String getUnemploymentProofUrl() { return unemploymentProofUrl; }
    public void setUnemploymentProofUrl(String unemploymentProofUrl) { this.unemploymentProofUrl = unemploymentProofUrl; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getVerificationNote() { return verificationNote; }
    public void setVerificationNote(String verificationNote) { this.verificationNote = verificationNote; }
    public User getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(User verifiedBy) { this.verifiedBy = verifiedBy; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public boolean isSeekingJob() { return seekingJob; }
    public void setSeekingJob(boolean seekingJob) { this.seekingJob = seekingJob; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Set<SeekerSkill> getSkills() { return skills; }
    public void setSkills(Set<SeekerSkill> skills) { this.skills = skills; }
}
