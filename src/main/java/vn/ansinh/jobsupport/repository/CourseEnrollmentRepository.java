package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.ansinh.jobsupport.entity.CourseEnrollment;

import java.util.List;

public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {
    boolean existsByCourseIdAndSeekerId(Long courseId, Long seekerId);
    List<CourseEnrollment> findBySeekerIdOrderByEnrolledAtDesc(Long seekerId);
}
