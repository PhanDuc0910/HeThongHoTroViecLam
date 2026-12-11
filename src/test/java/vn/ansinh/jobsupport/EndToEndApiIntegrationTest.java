package vn.ansinh.jobsupport;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.ansinh.jobsupport.entity.*;
import vn.ansinh.jobsupport.entity.enums.*;
import vn.ansinh.jobsupport.repository.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static java.util.Map.entry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EndToEndApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private IndustryRepository industryRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Industry industry;
    private Skill skillPack;
    private Skill skillForklift;

    @BeforeEach
    void initBaseData() {
        if (userRepository.findByEmailIgnoreCase("admin@test.vn").isEmpty()) {
            User admin = new User();
            admin.setEmail("admin@test.vn");
            admin.setPhone("0900000001");
            admin.setFullName("Admin Test");
            admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
            admin.setRole(Role.ADMIN);
            admin.setStatus(AccountStatus.ACTIVE);
            userRepository.save(admin);
        }
        industry = industryRepository.findByCode("KHO_TEST").orElseGet(() -> {
            Industry i = new Industry();
            i.setCode("KHO_TEST");
            i.setName("Kho vận Test");
            return industryRepository.save(i);
        });
        skillPack = skillRepository.findByNameIgnoreCase("Đóng gói Test").orElseGet(() -> {
            Skill s = new Skill();
            s.setName("Đóng gói Test");
            s.setCategory("Kho vận");
            return skillRepository.save(s);
        });
        skillForklift = skillRepository.findByNameIgnoreCase("Xe nâng Test").orElseGet(() -> {
            Skill s = new Skill();
            s.setName("Xe nâng Test");
            s.setCategory("Kho vận");
            return skillRepository.save(s);
        });
        if (courseRepository.count() == 0) {
            Course c = new Course();
            c.setTitle("Khóa học Lái xe nâng miễn phí BHTN");
            c.setProviderName("Trung tâm DVVL Hà Nội");
            c.setFormat(CourseFormat.OFFLINE);
            c.setProvince("Hà Nội");
            c.setDurationWeeks(4);
            c.setTuitionFee(0L);
            c.setBhtnSupported(true);
            c.setActive(true);
            c.setSkills(Set.of(skillForklift));
            courseRepository.save(c);
        }
    }

    @Test
    void fullWorkflowAcrossSeekerEmployerAndAdmin() throws Exception {
        // 1. Admin login
        String adminToken = loginAndGetToken("admin@test.vn", "Admin@123");

        // 2. Register Employer
        MvcResult empReg = mockMvc.perform(post("/api/v1/auth/register/employer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                entry("fullName", "HR Công ty Demo"),
                                entry("email", "emp1@test.vn"),
                                entry("phone", "0911111111"),
                                entry("password", "123456"),
                                entry("companyName", "Công ty Kho Vận Test"),
                                entry("taxCode", "0109998881"),
                                entry("industryId", industry.getId()),
                                entry("province", "Hà Nội"),
                                entry("district", "Cầu Giấy"),
                                entry("addressDetail", "Số 1 Xuân Thủy"),
                                entry("latitude", 21.0368),
                                entry("longitude", 105.7832)
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String empToken = readJson(empReg).path("data").path("token").asText();

        // Unverified employer cannot post jobs -> 403
        mockMvc.perform(post("/api/v1/employer/jobs")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Nhân viên kho",
                                "description", "Mô tả chi tiết công việc kho hàng tại Hà Nội.",
                                "province", "Hà Nội",
                                "workAddress", "Cầu Giấy, Hà Nội"
                        ))))
                .andExpect(status().isForbidden());

        // 3. Admin verifies employer
        MvcResult empListRes = mockMvc.perform(get("/api/v1/admin/employers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        long employerProfileId = readJson(empListRes).path("data").get(0).path("id").asLong();

        mockMvc.perform(patch("/api/v1/admin/employers/" + employerProfileId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("approved", true, "note", "Hợp lệ"))))
                .andExpect(status().isOk());

        // 4. Employer creates job (requires skillPack + skillForklift)
        MvcResult jobCreateRes = mockMvc.perform(post("/api/v1/employer/jobs")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                entry("title", "Nhân viên Kho & Xe nâng Cầu Giấy"),
                                entry("industryId", industry.getId()),
                                entry("description", "Công việc ổn định, đóng BHXH đầy đủ tại kho Cầu Giấy."),
                                entry("salaryMin", 9000000),
                                entry("salaryMax", 12000000),
                                entry("province", "Hà Nội"),
                                entry("district", "Cầu Giấy"),
                                entry("workAddress", "Số 1 Xuân Thủy, Cầu Giấy"),
                                entry("latitude", 21.0368),
                                entry("longitude", 105.7832),
                                entry("noExperienceRequired", true),
                                entry("skills", List.of(
                                        Map.of("skillId", skillPack.getId(), "required", true),
                                        Map.of("skillId", skillForklift.getId(), "required", true)
                                ))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long jobId = readJson(jobCreateRes).path("data").path("id").asLong();

        // 5. Admin approves job
        mockMvc.perform(patch("/api/v1/admin/jobs/" + jobId + "/moderate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("approved", true, "reason", "Đạt chuẩn"))))
                .andExpect(status().isOk());

        // 6. Register Job Seeker + RBAC check + VNeID OTP verify + update skills (only skillPack)
        MvcResult seekerReg = mockMvc.perform(post("/api/v1/auth/register/seeker")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Nguyễn Văn Kiểm Thử",
                                "email", "seeker1@test.vn",
                                "phone", "0922222222",
                                "password", "123456",
                                "cccdNumber", "001095099888",
                                "province", "Hà Nội",
                                "district", "Cầu Giấy",
                                "latitude", 21.0338,
                                "longitude", 105.7941
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String seekerToken = readJson(seekerReg).path("data").path("token").asText();

        // RBAC check: Seeker cannot access admin dashboard -> 403
        mockMvc.perform(get("/api/v1/admin/dashboard/stats")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isForbidden());

        // VNeID OTP mock flow
        MvcResult otpReq = mockMvc.perform(post("/api/v1/auth/vneid/request-otp")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("cccdNumber", "001095099888"))))
                .andExpect(status().isOk())
                .andReturn();
        String demoOtp = readJson(otpReq).path("data").path("demoOtp").asText();

        mockMvc.perform(post("/api/v1/auth/vneid/verify-otp")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("cccdNumber", "001095099888", "otpCode", demoOtp))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vneidVerified").value(true));

        // Update seeker profile with only skillPack (missing skillForklift -> triggers course recommendation!)
        mockMvc.perform(put("/api/v1/seeker/profile")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "desiredIndustryId", industry.getId(),
                                "expectedSalaryMin", 8500000,
                                "skills", List.of(Map.of("skillId", skillPack.getId(), "proficiencyLevel", "INTERMEDIATE"))
                        ))))
                .andExpect(status().isOk());

        // 7. Recommended jobs & Course recommendations
        mockMvc.perform(get("/api/v1/seeker/jobs/recommended")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].matching.totalScore").isNumber())
                .andExpect(jsonPath("$.data[0].matching.missingSkills[0]").value("Xe nâng Test"));

        mockMvc.perform(get("/api/v1/seeker/courses/recommended")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Khóa học Lái xe nâng miễn phí BHTN"))
                .andExpect(jsonPath("$.data[0].unlockedJobsCount").value(1));

        // 8. 1-click apply + Employer schedules interview + downloads CV PDF
        MvcResult applyRes = mockMvc.perform(post("/api/v1/seeker/applications")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("jobId", jobId))))
                .andExpect(status().isOk())
                .andReturn();
        long appId = readJson(applyRes).path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/employer/applications/" + appId + "/interview")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scheduledAt", LocalDateTime.now().plusDays(3).toString(),
                                "interviewType", "IN_PERSON",
                                "locationOrLink", "Số 1 Xuân Thủy, Cầu Giấy"
                        ))))
                .andExpect(status().isOk());

        // Download Seeker CV PDF
        MvcResult cvRes = mockMvc.perform(get("/api/v1/seeker/cv/pdf")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(cvRes.getResponse().getContentAsByteArray().length).isGreaterThan(1000);

        // 9. Admin Dashboard Stats + Excel + PDF exports
        mockMvc.perform(get("/api/v1/admin/dashboard/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalApplications").value(1));

        MvcResult excelRes = mockMvc.perform(get("/api/v1/admin/reports/export/excel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(excelRes.getResponse().getContentAsByteArray().length).isGreaterThan(2000);

        MvcResult pdfRes = mockMvc.perform(get("/api/v1/admin/reports/export/pdf")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(pdfRes.getResponse().getContentAsByteArray().length).isGreaterThan(1000);
    }

    private String loginAndGetToken(String identifier, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("identifier", identifier, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return readJson(res).path("data").path("token").asText();
    }

    private JsonNode readJson(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }
}
