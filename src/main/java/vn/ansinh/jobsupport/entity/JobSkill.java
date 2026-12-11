package vn.ansinh.jobsupport.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "job_skills")
public class JobSkill {

    @EmbeddedId
    private JobSkillId id = new JobSkillId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("jobId")
    @JoinColumn(name = "job_id")
    private JobPosting job;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("skillId")
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Column(name = "is_required", nullable = false)
    private boolean required = true;

    public JobSkill() {}

    public JobSkill(JobPosting job, Skill skill, boolean required) {
        this.job = job;
        this.skill = skill;
        this.required = required;
        this.id = new JobSkillId(job.getId(), skill.getId());
    }

    public JobSkillId getId() { return id; }
    public void setId(JobSkillId id) { this.id = id; }
    public JobPosting getJob() { return job; }
    public void setJob(JobPosting job) { this.job = job; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
}
