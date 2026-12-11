package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ansinh.jobsupport.entity.Application;
import vn.ansinh.jobsupport.entity.enums.ApplicationStatus;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobIdAndSeekerId(Long jobId, Long seekerId);

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.job j
            JOIN FETCH j.employer e
            JOIN FETCH e.user
            LEFT JOIN FETCH j.industry
            JOIN FETCH a.seeker s
            JOIN FETCH s.user
            WHERE a.id = :id
            """)
    Optional<Application> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.job j
            JOIN FETCH j.employer e
            JOIN FETCH e.user
            LEFT JOIN FETCH j.industry
            JOIN FETCH a.seeker s
            JOIN FETCH s.user
            WHERE a.seeker.id = :seekerId
            ORDER BY a.appliedAt DESC
            """)
    List<Application> findAllDetailedBySeekerId(@Param("seekerId") Long seekerId);

    @Query("""
            SELECT DISTINCT a FROM Application a
            JOIN FETCH a.job j
            JOIN FETCH j.employer e
            JOIN FETCH a.seeker s
            JOIN FETCH s.user
            LEFT JOIN FETCH s.skills ss
            LEFT JOIN FETCH ss.skill
            WHERE a.job.id = :jobId
            ORDER BY a.matchScore DESC, a.appliedAt DESC
            """)
    List<Application> findAllDetailedByJobId(@Param("jobId") Long jobId);

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.job j
            JOIN FETCH j.employer e
            LEFT JOIN FETCH j.industry
            JOIN FETCH a.seeker s
            JOIN FETCH s.user
            ORDER BY a.appliedAt DESC
            """)
    List<Application> findAllDetailed();

    long countByStatus(ApplicationStatus status);
    long countByJobId(Long jobId);

    @Query("SELECT COUNT(DISTINCT a.seeker.id) FROM Application a WHERE a.status = 'ACCEPTED'")
    long countDistinctAcceptedSeekers();
}
