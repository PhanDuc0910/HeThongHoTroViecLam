package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.ansinh.jobsupport.entity.Course;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @Query("SELECT DISTINCT c FROM Course c LEFT JOIN FETCH c.skills WHERE c.active = true ORDER BY c.bhtnSupported DESC, c.createdAt DESC")
    List<Course> findAllActiveWithSkills();

    @Query("SELECT DISTINCT c FROM Course c LEFT JOIN FETCH c.skills ORDER BY c.createdAt DESC")
    List<Course> findAllWithSkills();
}
