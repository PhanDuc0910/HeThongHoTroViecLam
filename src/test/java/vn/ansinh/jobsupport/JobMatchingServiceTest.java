package vn.ansinh.jobsupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.ansinh.jobsupport.config.MatchingProperties;
import vn.ansinh.jobsupport.dto.MatchingDtos.MatchBreakdownDto;
import vn.ansinh.jobsupport.entity.*;
import vn.ansinh.jobsupport.entity.enums.EducationLevel;
import vn.ansinh.jobsupport.entity.enums.ProficiencyLevel;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;
import vn.ansinh.jobsupport.service.JobMatchingService;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class JobMatchingServiceTest {

    private JobMatchingService matchingService;

    @BeforeEach
    void setUp() {
        MatchingProperties props = new MatchingProperties();
        props.setSkillWeight(0.45);
        props.setDistanceWeight(0.30);
        props.setSalaryWeight(0.25);
        matchingService = new JobMatchingService(props);
    }

    @Test
    void evaluate_highMatchAndMissingSkills() {
        Skill skPack = skill(1L, "Đóng gói hàng hóa");
        Skill skForklift = skill(2L, "Lái xe nâng");
        Skill skSafety = skill(3L, "An toàn lao động");

        JobSeekerProfile seeker = new JobSeekerProfile();
        seeker.setId(1L);
        seeker.setProvince("Hà Nội");
        seeker.setLatitude(21.0338); // Cầu Giấy
        seeker.setLongitude(105.7941);
        seeker.setDesiredRadiusKm(15.0);
        seeker.setExpectedSalaryMin(8_500_000L);
        seeker.setEducationLevel(EducationLevel.HIGH_SCHOOL);
        seeker.setExperienceMonths(24);
        seeker.setVerificationStatus(VerificationStatus.VERIFIED);
        seeker.setSkills(new HashSet<>(Set.of(
                new SeekerSkill(seeker, skPack, ProficiencyLevel.ADVANCED),
                new SeekerSkill(seeker, skSafety, ProficiencyLevel.BASIC)
        )));

        JobPosting job = new JobPosting();
        job.setId(10L);
        job.setProvince("Hà Nội");
        job.setLatitude(21.0368); // Cầu Giấy (~0.4km away)
        job.setLongitude(105.7832);
        job.setSalaryMin(9_000_000L);
        job.setSalaryMax(12_000_000L);
        job.setNoExperienceRequired(false);
        job.setMinExperienceMonths(12);
        job.setMinEducationLevel(EducationLevel.SECONDARY);
        job.setAutoFilterMaxDistanceKm(10.0);
        job.setAutoFilterMinMatchScore(60);
        job.setRequireVerifiedUnemployment(true);
        job.setRequiredSkills(new HashSet<>(Set.of(
                new JobSkill(job, skPack, true),      // weight 2 (matched)
                new JobSkill(job, skForklift, true),  // weight 2 (missing)
                new JobSkill(job, skSafety, false)    // weight 1 (matched)
        )));

        MatchBreakdownDto result = matchingService.evaluate(seeker, job);

        // Skill: (2+1)/(2+2+1) = 60%, Distance: <3km => 100%, Salary: 9M >= 8.5M => 100%
        // Total: 0.45*60 + 0.30*100 + 0.25*100 = 27 + 30 + 25 = 82.0
        assertThat(result.skillScore()).isEqualTo(60.0);
        assertThat(result.distanceScore()).isEqualTo(100.0);
        assertThat(result.salaryScore()).isEqualTo(100.0);
        assertThat(result.totalScore()).isEqualTo(82.0);
        assertThat(result.distanceKm()).isLessThan(3.0);
        assertThat(result.matchedSkills()).containsExactlyInAnyOrder("Đóng gói hàng hóa", "An toàn lao động");
        assertThat(result.missingSkills()).containsExactly("Lái xe nâng");
        assertThat(result.autoFilter().passed()).isTrue();
    }

    @Test
    void evaluate_autoFilterFailsWhenTooFarOrLowEducation() {
        JobSeekerProfile seeker = new JobSeekerProfile();
        seeker.setId(2L);
        seeker.setProvince("TP. Hồ Chí Minh");
        seeker.setLatitude(10.7769);
        seeker.setLongitude(106.7009);
        seeker.setEducationLevel(EducationLevel.PRIMARY);
        seeker.setExperienceMonths(0);
        seeker.setVerificationStatus(VerificationStatus.PENDING);

        JobPosting job = new JobPosting();
        job.setId(20L);
        job.setProvince("Hà Nội");
        job.setLatitude(21.0285);
        job.setLongitude(105.8542);
        job.setNoExperienceRequired(false);
        job.setMinExperienceMonths(6);
        job.setMinEducationLevel(EducationLevel.HIGH_SCHOOL);
        job.setAutoFilterMaxDistanceKm(20.0);
        job.setRequireVerifiedUnemployment(true);

        MatchBreakdownDto result = matchingService.evaluate(seeker, job);
        assertThat(result.distanceKm()).isGreaterThan(1000.0);
        assertThat(result.autoFilter().passed()).isFalse();
        assertThat(result.autoFilter().failedReasons()).hasSizeGreaterThanOrEqualTo(4);
    }

    private Skill skill(Long id, String name) {
        Skill s = new Skill();
        s.setId(id);
        s.setName(name);
        s.setCategory("Kho vận");
        return s;
    }
}
