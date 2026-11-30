
package com.infrastructure.monitoring;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByMobileNumber(String mobileNumber);

    List<AppUser> findByRoleAndApprovedFalse(String role);

    // Check approved Admin using centralized department ID and district
    boolean existsByRoleAndApprovedTrueAndDepartmentIdAndDistrict(
            String role,
            Long departmentId,
            String district
    );

    // Existing method retained for compatibility
    boolean existsByRoleAndApprovedTrueAndDepartmentAndDistrict(
            String role,
            String department,
            String district
    );
}
