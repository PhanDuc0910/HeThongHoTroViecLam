package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ansinh.jobsupport.entity.JobPosting;
import vn.ansinh.jobsupport.entity.enums.JobStatus;

import java.util.List;
import java.util.Optional;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {

    @Query("""
            SELECT DISTINCT j FROM JobPosting j
            LEFT JOIN FETCH j.employer e
            LEFT JOIN FETCH e.user
            LEFT JOIN FETCH j.industry
            LEFT JOIN FETCH j.requiredSkills js
            LEFT JOIN FETCH js.skill
            WHERE j.id = :id
            """)
    Optional<JobPosting> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT j FROM JobPosting j
            LEFT JOIN FETCH j.employer e
            LEFT JOIN FETCH e.user
            LEFT JOIN FETCH j.industry
            LEFT JOIN FETCH j.requiredSkills js
            LEFT JOIN FETCH js.skill
            WHERE j.status = :status
            ORDER BY j.createdAt DESC
            """)
    List<JobPosting> findAllDetailedByStatus(@Param("status") JobStatus status);

    @Query("""
            SELECT DISTINCT j FROM JobPosting j
            LEFT JOIN FETCH j.employer e
            LEFT JOIN FETCH e.user
            LEFT JOIN FETCH j.industry
            LEFT JOIN FETCH j.requiredSkills js
            LEFT JOIN FETCH js.skill
            WHERE j.employer.id = :employerId
            ORDER BY j.createdAt DESC
            """)
    List<JobPosting> findAllDetailedByEmployerId(@Param("employerId") Long employerId);

    @Query("""
            SELECT DISTINCT j FROM JobPosting j
            LEFT JOIN FETCH j.employer e
            LEFT JOIN FETCH e.user
            LEFT JOIN FETCH j.industry
            LEFT JOIN FETCH j.requiredSkills js
            LEFT JOIN FETCH js.skill
            ORDER BY j.createdAt DESC
            """)
    List<JobPosting> findAllDetailed();

    long countByStatus(JobStatus status);
}
