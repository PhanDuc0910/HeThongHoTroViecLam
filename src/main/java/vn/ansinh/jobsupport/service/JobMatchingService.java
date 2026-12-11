package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import vn.ansinh.jobsupport.config.MatchingProperties;
import vn.ansinh.jobsupport.dto.MatchingDtos.AutoFilterResultDto;
import vn.ansinh.jobsupport.dto.MatchingDtos.MatchBreakdownDto;
import vn.ansinh.jobsupport.entity.JobPosting;
import vn.ansinh.jobsupport.entity.JobSeekerProfile;
import vn.ansinh.jobsupport.entity.JobSkill;
import vn.ansinh.jobsupport.entity.SeekerSkill;
import vn.ansinh.jobsupport.entity.enums.EducationLevel;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class JobMatchingService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private final MatchingProperties props;

    public JobMatchingService(MatchingProperties props) {
        this.props = props;
    }

    public MatchBreakdownDto evaluate(JobSeekerProfile seeker, JobPosting job) {
        // 1. Tính điểm kỹ năng (45%)
        Set<Long> seekerSkillIds = seeker.getSkills() == null
                ? Set.of()
                : seeker.getSkills().stream()
                        .map(SeekerSkill::getSkill)
                        .filter(Objects::nonNull)
                        .map(s -> s.getId())
                        .collect(Collectors.toSet());

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        List<Long> missingSkillIds = new ArrayList<>();

        double skillScore;
        Set<JobSkill> jobSkills = job.getRequiredSkills() != null ? job.getRequiredSkills() : Set.of();
        if (jobSkills.isEmpty()) {
            skillScore = 100.0;
        } else {
            double totalWeight = 0.0;
            double earnedWeight = 0.0;
            for (JobSkill js : jobSkills) {
                if (js.getSkill() == null) continue;
                double w = js.isRequired() ? 2.0 : 1.0;
                totalWeight += w;
                if (seekerSkillIds.contains(js.getSkill().getId())) {
                    earnedWeight += w;
                    matchedSkills.add(js.getSkill().getName());
                } else {
                    missingSkills.add(js.getSkill().getName());
                    missingSkillIds.add(js.getSkill().getId());
                }
            }
            skillScore = totalWeight > 0 ? (earnedWeight / totalWeight) * 100.0 : 100.0;
        }

        // 2. Tính điểm khoảng cách địa lý bằng công thức Haversine (30%)
        Double distanceKm = computeDistanceKm(
                seeker.getLatitude(), seeker.getLongitude(),
                job.getLatitude(), job.getLongitude()
        );
        double desiredRadius = (seeker.getDesiredRadiusKm() != null && seeker.getDesiredRadiusKm() > 3.0)
                ? seeker.getDesiredRadiusKm()
                : props.getDefaultRadiusKm();
        double distanceScore = computeDistanceScore(distanceKm, desiredRadius, seeker.getProvince(), job.getProvince());

        // 3. Tính điểm mức lương kỳ vọng (25%)
        double salaryScore = computeSalaryScore(
                seeker.getExpectedSalaryMin(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.isSalaryNegotiable()
        );

        double weightSum = props.getSkillWeight() + props.getDistanceWeight() + props.getSalaryWeight();
        double totalScore = ((props.getSkillWeight() * skillScore)
                + (props.getDistanceWeight() * distanceScore)
                + (props.getSalaryWeight() * salaryScore)) / (weightSum > 0 ? weightSum : 1.0);

        double roundedTotal = round1(totalScore);
        double roundedSkill = round1(skillScore);
        double roundedDist = round1(distanceScore);
        double roundedSal = round1(salaryScore);
        Double roundedKm = distanceKm != null ? round1(distanceKm) : null;

        // 4. Đánh giá tiêu chí lọc ứng viên tự động của Doanh nghiệp
        AutoFilterResultDto autoFilter = evaluateAutoFilter(seeker, job, roundedKm, roundedTotal);

        // 5. Tạo câu giải thích ngắn gọn, dễ hiểu cho lao động phổ thông
        String explanation = buildExplanation(matchedSkills.size(), jobSkills.size(), roundedKm, roundedSal, missingSkills);

        return new MatchBreakdownDto(
                roundedTotal,
                roundedSkill,
                roundedDist,
                roundedSal,
                roundedKm,
                matchedSkills,
                missingSkills,
                missingSkillIds,
                autoFilter,
                explanation
        );
    }

    public Double computeDistanceKm(Double lat1, Double lng1, Double lat2, Double lng2) {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) {
            return null;
        }
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    public double computeDistanceScore(Double distanceKm, double desiredRadiusKm, String seekerProvince, String jobProvince) {
        if (distanceKm == null) {
            if (seekerProvince != null && jobProvince != null
                    && seekerProvince.trim().equalsIgnoreCase(jobProvince.trim())) {
                return 65.0;
            }
            return 20.0;
        }
        double dMax = Math.max(5.0, desiredRadiusKm);
        if (distanceKm <= 3.0) {
            return 100.0;
        }
        if (distanceKm <= dMax) {
            return 100.0 - 40.0 * ((distanceKm - 3.0) / (dMax - 3.0));
        }
        double outerBound = Math.max(50.0, dMax + 25.0);
        if (distanceKm <= outerBound) {
            return 60.0 - 50.0 * ((distanceKm - dMax) / (outerBound - dMax));
        }
        return Math.max(0.0, 10.0 - (distanceKm - outerBound) * 0.2);
    }

    public double computeSalaryScore(Long expectedMin, Long jobMin, Long jobMax, boolean negotiable) {
        if (negotiable || (jobMin == null && jobMax == null)) {
            return 75.0;
        }
        if (expectedMin == null || expectedMin <= 0) {
            return 85.0;
        }
        long effectiveMin = jobMin != null ? jobMin : jobMax;
        long effectiveMax = jobMax != null ? jobMax : jobMin;
        if (effectiveMax < effectiveMin) {
            long tmp = effectiveMin;
            effectiveMin = effectiveMax;
            effectiveMax = tmp;
        }

        if (effectiveMin >= expectedMin) {
            return 100.0;
        }
        if (effectiveMax >= expectedMin) {
            double span = Math.max(1.0, (double) (effectiveMax - effectiveMin));
            return 85.0 + 15.0 * ((effectiveMax - expectedMin) / span);
        }
        double ratio = Math.max(0.0, (double) effectiveMax / (double) expectedMin);
        return Math.max(0.0, 85.0 * Math.pow(ratio, 1.5));
    }

    public AutoFilterResultDto evaluateAutoFilter(JobSeekerProfile seeker, JobPosting job, Double distanceKm, double totalScore) {
        List<String> failed = new ArrayList<>();

        int seekerExp = seeker.getExperienceMonths() != null ? seeker.getExperienceMonths() : 0;
        int minExp = job.isNoExperienceRequired() ? 0 : (job.getMinExperienceMonths() != null ? job.getMinExperienceMonths() : 0);
        if (seekerExp < minExp) {
            failed.add("Kinh nghiệm hiện có (" + seekerExp + " tháng) thấp hơn yêu cầu (" + minExp + " tháng)");
        }

        EducationLevel seekerEdu = seeker.getEducationLevel() != null ? seeker.getEducationLevel() : EducationLevel.NONE;
        EducationLevel minEdu = job.getMinEducationLevel() != null ? job.getMinEducationLevel() : EducationLevel.NONE;
        if (seekerEdu.getRank() < minEdu.getRank()) {
            failed.add("Trình độ học vấn chưa đạt mức tối thiểu (" + minEdu.getLabel() + ")");
        }

        if (job.getAutoFilterMaxDistanceKm() != null && job.getAutoFilterMaxDistanceKm() > 0 && distanceKm != null) {
            if (distanceKm > job.getAutoFilterMaxDistanceKm()) {
                failed.add("Khoảng cách " + distanceKm + " km vượt giới hạn " + job.getAutoFilterMaxDistanceKm() + " km");
            }
        }

        if (job.getAutoFilterMinMatchScore() != null && job.getAutoFilterMinMatchScore() > 0) {
            if (totalScore < job.getAutoFilterMinMatchScore()) {
                failed.add("Điểm phù hợp (" + totalScore + "%) thấp hơn ngưỡng lọc (" + job.getAutoFilterMinMatchScore() + "%)");
            }
        }

        if (job.isRequireVerifiedUnemployment() && seeker.getVerificationStatus() != VerificationStatus.VERIFIED) {
            failed.add("Tin tuyển dụng yêu cầu hồ sơ đã xác minh tình trạng thất nghiệp");
        }

        if (failed.isEmpty()) {
            return new AutoFilterResultDto(true, "Đạt đủ tiêu chí lọc tự động", List.of());
        }
        return new AutoFilterResultDto(false, "Chưa đạt: " + String.join("; ", failed), failed);
    }

    private String buildExplanation(int matchedCount, int totalSkills, Double distanceKm, double salaryScore, List<String> missingSkills) {
        StringBuilder sb = new StringBuilder();
        if (totalSkills == 0) {
            sb.append("Không yêu cầu kỹ năng đặc thù");
        } else {
            sb.append("Đáp ứng ").append(matchedCount).append("/").append(totalSkills).append(" kỹ năng");
        }
        if (distanceKm != null) {
            sb.append(" • Cách nhà ").append(distanceKm).append(" km");
        }
        if (salaryScore >= 85.0) {
            sb.append(" • Mức lương đạt kỳ vọng");
        } else if (salaryScore >= 60.0) {
            sb.append(" • Lương gần mức kỳ vọng");
        } else {
            sb.append(" • Lương thấp hơn kỳ vọng");
        }
        if (!missingSkills.isEmpty()) {
            sb.append(" • Cần bổ sung: ").append(String.join(", ", missingSkills));
        }
        return sb.toString();
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
