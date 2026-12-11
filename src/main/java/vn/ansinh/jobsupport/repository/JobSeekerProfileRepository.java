package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ansinh.jobsupport.entity.JobSeekerProfile;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;

import java.util.List;
import java.util.Optional;

public interface JobSeekerProfileRepository extends JpaRepository<JobSeekerProfile, Long> {

    @Query("""
            SELECT DISTINCT p FROM JobSeekerProfile p
            LEFT JOIN FETCH p.user
            LEFT JOIN FETCH p.desiredIndustry
            LEFT JOIN FETCH p.skills ss
            LEFT JOIN FETCH ss.skill
            WHERE p.user.id = :userId
            """)
    Optional<JobSeekerProfile> findDetailedByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT DISTINCT p FROM JobSeekerProfile p
            LEFT JOIN FETCH p.user
            LEFT JOIN FETCH p.desiredIndustry
            LEFT JOIN FETCH p.skills ss
            LEFT JOIN FETCH ss.skill
            WHERE p.id = :id
            """)
    Optional<JobSeekerProfile> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT p FROM JobSeekerProfile p
            LEFT JOIN FETCH p.user
            LEFT JOIN FETCH p.desiredIndustry
            LEFT JOIN FETCH p.skills ss
            LEFT JOIN FETCH ss.skill
            ORDER BY p.updatedAt DESC
            """)
    List<JobSeekerProfile> findAllDetailed();

    @Query("""
            SELECT DISTINCT p FROM JobSeekerProfile p
            LEFT JOIN FETCH p.user
            LEFT JOIN FETCH p.desiredIndustry
            LEFT JOIN FETCH p.skills ss
            LEFT JOIN FETCH ss.skill
            WHERE p.seekingJob = true AND p.user.status = 'ACTIVE'
            ORDER BY p.verificationStatus DESC, p.updatedAt DESC
            """)
    List<JobSeekerProfile> findAllActiveSeeking();

    boolean existsByCccdNumber(String cccdNumber);
    boolean existsByCccdNumberAndUserIdNot(String cccdNumber, Long userId);
    long countByVerificationStatus(VerificationStatus status);
}
