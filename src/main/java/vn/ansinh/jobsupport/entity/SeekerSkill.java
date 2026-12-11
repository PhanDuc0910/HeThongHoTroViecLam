package vn.ansinh.jobsupport.entity;

import jakarta.persistence.*;
import vn.ansinh.jobsupport.entity.enums.ProficiencyLevel;

@Entity
@Table(name = "seeker_skills")
public class SeekerSkill {

    @EmbeddedId
    private SeekerSkillId id = new SeekerSkillId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("seekerProfileId")
    @JoinColumn(name = "seeker_profile_id")
    private JobSeekerProfile seekerProfile;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("skillId")
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "proficiency_level", nullable = false, length = 20)
    private ProficiencyLevel proficiencyLevel = ProficiencyLevel.BASIC;

    public SeekerSkill() {}

    public SeekerSkill(JobSeekerProfile seekerProfile, Skill skill, ProficiencyLevel level) {
        this.seekerProfile = seekerProfile;
        this.skill = skill;
        this.proficiencyLevel = level != null ? level : ProficiencyLevel.BASIC;
        this.id = new SeekerSkillId(seekerProfile.getId(), skill.getId());
    }

    public SeekerSkillId getId() { return id; }
    public void setId(SeekerSkillId id) { this.id = id; }
    public JobSeekerProfile getSeekerProfile() { return seekerProfile; }
    public void setSeekerProfile(JobSeekerProfile seekerProfile) { this.seekerProfile = seekerProfile; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public ProficiencyLevel getProficiencyLevel() { return proficiencyLevel; }
    public void setProficiencyLevel(ProficiencyLevel proficiencyLevel) { this.proficiencyLevel = proficiencyLevel; }
}
