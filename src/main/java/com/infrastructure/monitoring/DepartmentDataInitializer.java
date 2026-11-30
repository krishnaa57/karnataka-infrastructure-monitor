
package com.infrastructure.monitoring;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class DepartmentDataInitializer implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final IssueRepository issueRepository;

    public DepartmentDataInitializer(
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            IssueRepository issueRepository) {

        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.issueRepository = issueRepository;
    }

    @Override
    public void run(String... args) {

        // Step 1: Create the standard departments if they do not exist.
        String[] departments = {
                "Road Department",
                "Electricity Department",
                "Water Supply Department",
                "Drainage Department",
                "Parks and Gardens Department",
                "Public Works Department",
                "Municipal Administration Department",
                "Other Department"
        };

        for (String name : departments) {
            findOrCreateDepartment(name);
        }

        // Step 2: Migrate existing Admin accounts.
        int migratedAdmins = 0;

        for (AppUser admin : userRepository.findAll()) {

            if (!"ADMIN".equals(admin.getRole())) {
                continue;
            }

            Department department = resolveDepartment(
                    admin.getDepartmentId(),
                    admin.getDepartment()
            );

            if (department != null) {
                admin.setDepartmentId(department.getId());
                admin.setDepartment(department.getName());

                userRepository.save(admin);
                migratedAdmins++;
            }
        }

        // Step 3: Migrate existing complaints.
        int migratedIssues = 0;

        for (Issue issue : issueRepository.findAll()) {

            Department department = resolveDepartment(
                    issue.getDepartmentId(),
                    issue.getDepartment()
            );

            if (department != null) {
                issue.setDepartmentId(department.getId());
                issue.setDepartment(department.getName());

                issueRepository.save(issue);
                migratedIssues++;
            }
        }

        System.out.println("------------------------------------");
        System.out.println("DEPARTMENT MIGRATION COMPLETED");
        System.out.println("Admins migrated: " + migratedAdmins);
        System.out.println("Complaints migrated: " + migratedIssues);
        System.out.println("------------------------------------");
    }

    private Department resolveDepartment(
            Long departmentId,
            String oldDepartmentName) {

        // If a valid department ID already exists, use it.
        if (departmentId != null) {

            Department existing = departmentRepository
                    .findById(departmentId)
                    .orElse(null);

            if (existing != null) {
                return existing;
            }
        }

        // If there is no usable ID, migrate using the old name.
        if (oldDepartmentName == null ||
                oldDepartmentName.isBlank()) {
            return null;
        }

        String canonicalName =
                getCanonicalDepartmentName(oldDepartmentName);

        return findOrCreateDepartment(canonicalName);
    }

    private Department findOrCreateDepartment(String name) {

        return departmentRepository
                .findByNameIgnoreCase(name)
                .orElseGet(() ->
                        departmentRepository.save(
                                new Department(name)
                        )
                );
    }

    // Converts old department names into the standard names.
    private String getCanonicalDepartmentName(String oldName) {

        String normalized = oldName.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase();

        Map<String, String> aliases = Map.ofEntries(
                Map.entry("roads and highways", "Road Department"),
                Map.entry("road department", "Road Department"),

                Map.entry("electricity", "Electricity Department"),
                Map.entry("electricity department", "Electricity Department"),

                Map.entry("water supply", "Water Supply Department"),
                Map.entry("water supply department", "Water Supply Department"),

                Map.entry("drainage", "Drainage Department"),
                Map.entry("drainage department", "Drainage Department"),

                Map.entry("parks and gardens", "Parks and Gardens Department"),
                Map.entry("parks and gardens department", "Parks and Gardens Department"),

                Map.entry("public works", "Public Works Department"),
                Map.entry("public works department", "Public Works Department"),

                Map.entry("municipal administration", "Municipal Administration Department"),
                Map.entry("municipal department", "Municipal Administration Department"),
                Map.entry("municipal administration department", "Municipal Administration Department"),

                Map.entry("other", "Other Department"),
                Map.entry("other department", "Other Department")
        );

        // Unknown department names are preserved instead of discarded.
        return aliases.getOrDefault(normalized, oldName.trim());
    }
}
