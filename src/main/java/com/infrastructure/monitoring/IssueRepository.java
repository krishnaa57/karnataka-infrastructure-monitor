
package com.infrastructure.monitoring;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    // Find complaints using centralized department ID and district
    List<Issue> findByDepartmentIdAndDistrict(
            Long departmentId,
            String district
    );

    // Find all complaints belonging to a department
    List<Issue> findByDepartmentId(Long departmentId);

    // Existing methods retained for compatibility
    List<Issue> findByDepartmentAndDistrict(
            String department,
            String district
    );

    List<Issue> findByDepartment(String department);

    // Find complaints submitted by a particular citizen
    List<Issue> findByCitizenId(Long citizenId);

    // Count complaints resolved by an admin
    long countByResolvedByAdminIdAndStatus(
            Long adminId,
            String status
    );
}
