package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.ansinh.jobsupport.entity.User;
import vn.ansinh.jobsupport.entity.enums.AccountStatus;
import vn.ansinh.jobsupport.entity.enums.Role;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    List<User> findByRoleOrderByCreatedAtDesc(Role role);
    List<User> findByRoleAndStatusOrderByCreatedAtDesc(Role role, AccountStatus status);
    List<User> findAllByOrderByCreatedAtDesc();
    long countByRole(Role role);
    long countByRoleAndStatus(Role role, AccountStatus status);
}
