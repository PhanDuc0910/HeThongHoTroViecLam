package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.ansinh.jobsupport.entity.Industry;

import java.util.List;
import java.util.Optional;

public interface IndustryRepository extends JpaRepository<Industry, Long> {
    Optional<Industry> findByCode(String code);
    List<Industry> findAllByOrderByNameAsc();
}
