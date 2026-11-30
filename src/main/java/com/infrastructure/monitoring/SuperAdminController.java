
package com.infrastructure.monitoring;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;

@RestController
@RequestMapping("/api/super-admin")
public class SuperAdminController {

    private final UserRepository userRepository;
    private final IssueRepository issueRepository;

    private final Path uploadDirectory =
            Paths.get("uploads").toAbsolutePath().normalize();

    public SuperAdminController(
            UserRepository userRepository,
            IssueRepository issueRepository) {
        this.userRepository = userRepository;
        this.issueRepository = issueRepository;
    }

    // Delete the uploaded photo associated with a complaint
    private void deleteComplaintPhoto(Issue issue) {

        String photoPath = issue.getPhotoPath();

        if (photoPath == null || photoPath.isBlank()) {
            return;
        }

        try {
            String fileName = Paths.get(photoPath)
                    .getFileName()
                    .toString();

            Path photo = uploadDirectory.resolve(fileName).normalize();

            if (photo.startsWith(uploadDirectory)) {
                Files.deleteIfExists(photo);
            }

        } catch (IOException | RuntimeException e) {
            throw new RuntimeException(
                    "Unable to delete complaint photo.", e);
        }
    }

    // View all pending department administrators
    @GetMapping("/pending-admins")
    public List<AdminDetails> getPendingAdmins() {

        return userRepository.findByRoleAndApprovedFalse("ADMIN")
                .stream()
                .map(admin -> new AdminDetails(
                        admin.getId(),
                        admin.getFullName(),
                        admin.getEmail(),
                        admin.getMobileNumber(),
                        admin.getDepartment(),
                        admin.getDistrict()
                ))
                .toList();
    }

    // Approve a department administrator
    @PutMapping("/admins/{id}/approve")
    public ResponseEntity<?> approveAdmin(@PathVariable Long id) {

        AppUser admin = userRepository.findById(id).orElse(null);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Department admin not found."));
        }

        if (admin.isApproved()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "This admin is already approved."));
        }

        admin.setApproved(true);
        userRepository.save(admin);

        return ResponseEntity.ok(
                Map.of("message", "Department admin approved successfully."));
    }

    // View all department administrators and their performance
    @GetMapping("/all-admins")
    public List<AdminPerformance> getAllAdmins() {

        return userRepository.findAll()
                .stream()
                .filter(admin -> "ADMIN".equals(admin.getRole()))
                .map(admin -> {

                    long resolvedCount =
                            issueRepository.countByResolvedByAdminIdAndStatus(
                                    admin.getId(), "Resolved");

                    String accountStatus = admin.isApproved()
                            ? "Approved"
                            : "Pending";

                    return new AdminPerformance(
                            admin.getId(),
                            admin.getFullName(),
                            admin.getEmail(),
                            admin.getMobileNumber(),
                            admin.getDepartment(),
                            admin.getDistrict(),
                            accountStatus,
                            resolvedCount
                    );
                })
                .toList();
    }

    // Check whether every complaint has a matching approved department admin
    @GetMapping("/complaint-assignment-status")
    public List<ComplaintAssignment> getComplaintAssignmentStatus() {

        return issueRepository.findAll()
                .stream()
                .map(issue -> {

                    boolean assigned =
                            issue.getDepartmentId() != null
                            && userRepository
                                    .existsByRoleAndApprovedTrueAndDepartmentIdAndDistrict(
                                            "ADMIN",
                                            issue.getDepartmentId(),
                                            issue.getDistrict()
                                    );

                    return new ComplaintAssignment(
                            issue.getId(),
                            issue.getCategory(),
                            issue.getDepartment(),
                            issue.getDistrict(),
                            assigned ? "Assigned" : "Unassigned"
                    );
                })
                .toList();
    }

    // Delete one department administrator
    @DeleteMapping("/admins/{id}")
    public ResponseEntity<?> deleteAdmin(@PathVariable Long id) {

        AppUser admin = userRepository.findById(id).orElse(null);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Department admin not found."));
        }

        userRepository.delete(admin);

        return ResponseEntity.ok(
                Map.of("message", "Department administrator deleted successfully."));
    }

    // Delete one complaint and its uploaded photo
    @DeleteMapping("/issues/{id}")
    public ResponseEntity<?> deleteComplaint(@PathVariable Long id) {

        Issue issue = issueRepository.findById(id).orElse(null);

        if (issue == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Complaint not found."));
        }

        deleteComplaintPhoto(issue);
        issueRepository.delete(issue);

        return ResponseEntity.ok(
                Map.of("message", "Complaint and its photo deleted successfully."));
    }

    // Delete all complaints and their uploaded photos
    @DeleteMapping("/issues")
    public ResponseEntity<?> deleteAllComplaints() {

        List<Issue> issues = issueRepository.findAll();

        for (Issue issue : issues) {
            deleteComplaintPhoto(issue);
        }

        issueRepository.deleteAll();

        return ResponseEntity.ok(
                Map.of("message",
                        "All complaints and associated photos deleted successfully."));
    }

    public record AdminDetails(
            Long id,
            String fullName,
            String email,
            String mobileNumber,
            String department,
            String district) {
    }

    public record AdminPerformance(
            Long id,
            String fullName,
            String email,
            String mobileNumber,
            String department,
            String district,
            String accountStatus,
            long resolvedComplaints) {
    }

    public record ComplaintAssignment(
            Long complaintId,
            String category,
            String department,
            String district,
            String assignmentStatus) {
    }
}
