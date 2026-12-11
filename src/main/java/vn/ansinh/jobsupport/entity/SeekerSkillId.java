package vn.ansinh.jobsupport.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class SeekerSkillId implements Serializable {

    @Column(name = "seeker_profile_id")
    private Long seekerProfileId;

    @Column(name = "skill_id")
    private Long skillId;

    public SeekerSkillId() {}

    public SeekerSkillId(Long seekerProfileId, Long skillId) {
        this.seekerProfileId = seekerProfileId;
        this.skillId = skillId;
    }

    public Long getSeekerProfileId() { return seekerProfileId; }
    public void setSeekerProfileId(Long seekerProfileId) { this.seekerProfileId = seekerProfileId; }
    public Long getSkillId() { return skillId; }
    public void setSkillId(Long skillId) { this.skillId = skillId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SeekerSkillId that)) return false;
        return Objects.equals(seekerProfileId, that.seekerProfileId) && Objects.equals(skillId, that.skillId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(seekerProfileId, skillId);
    }
}
