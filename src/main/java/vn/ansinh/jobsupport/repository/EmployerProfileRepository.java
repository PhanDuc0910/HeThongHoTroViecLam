package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ansinh.jobsupport.entity.EmployerProfile;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;

import java.util.List;
import java.util.Optional;

public interface EmployerProfileRepository extends JpaRepository<EmployerProfile, Long> {

    @Query("""
            SELECT e FROM EmployerProfile e
            LEFT JOIN FETCH e.user
            LEFT JOIN FETCH e.industry
            WHERE e.user.id = :userId
            """)
    Optional<EmployerProfile> findDetailedByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT e FROM EmployerProfile e
            LEFT JOIN FETCH e.user
            LEFT JOIN FETCH e.industry
            WHERE e.id = :id
            """)
    Optional<EmployerProfile> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT e FROM EmployerProfile e
            LEFT JOIN FETCH e.user
            LEFT JOIN FETCH e.industry
            ORDER BY e.updatedAt DESC
            """)
    List<EmployerProfile> findAllDetailed();

    boolean existsByTaxCode(String taxCode);
    boolean existsByTaxCodeAndUserIdNot(String taxCode, Long userId);
    long countByVerificationStatus(VerificationStatus status);
}
