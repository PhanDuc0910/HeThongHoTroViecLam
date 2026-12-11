package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ansinh.jobsupport.entity.Interview;

import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findByApplicationIdOrderByScheduledAtDesc(Long applicationId);

    @Query("""
            SELECT i FROM Interview i
            JOIN FETCH i.application a
            JOIN FETCH a.job j
            JOIN FETCH j.employer e
            JOIN FETCH a.seeker s
            JOIN FETCH s.user
            WHERE s.id = :seekerId
            ORDER BY i.scheduledAt DESC
            """)
    List<Interview> findAllBySeekerId(@Param("seekerId") Long seekerId);

    @Query("""
            SELECT i FROM Interview i
            JOIN FETCH i.application a
            JOIN FETCH a.job j
            JOIN FETCH j.employer e
            JOIN FETCH a.seeker s
            JOIN FETCH s.user
            WHERE e.id = :employerId
            ORDER BY i.scheduledAt DESC
            """)
    List<Interview> findAllByEmployerId(@Param("employerId") Long employerId);
}
