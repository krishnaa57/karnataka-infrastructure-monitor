
package com.infrastructure.monitoring;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.Objects;
import java.util.Set;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/issues")
public class IssueController {

    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final IssueStatusHistoryRepository historyRepository;
    private final DepartmentRepository departmentRepository;

    // Use the same absolute folder configured in WebConfig.java
    private final Path uploadDirectory = Paths.get(
            System.getenv().getOrDefault("UPLOAD_DIR", "uploads")
    ).toAbsolutePath().normalize();

    public IssueController(
            IssueRepository issueRepository,
            UserRepository userRepository,
            IssueStatusHistoryRepository historyRepository,
            DepartmentRepository departmentRepository) {

        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
        this.historyRepository = historyRepository;
        this.departmentRepository = departmentRepository;
    }

    private AppUser getLoggedInUser(Authentication authentication) {

        if (authentication == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Please log in.");
        }

        return userRepository.findByEmail(
                authentication.getName().trim().toLowerCase()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "User not found."));
    }

    // Validate department ID and synchronize the department name.
    private void assignDepartment(Issue issue) {

        if (issue.getDepartmentId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a valid department.");
        }

        Department department = departmentRepository
                .findById(issue.getDepartmentId())
                .filter(Department::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected department is invalid or inactive."));

        issue.setDepartmentId(department.getId());
        issue.setDepartment(department.getName());
    }

    private void recordStatus(
            Issue issue,
            String previousStatus,
            String newStatus,
            AppUser user) {

        historyRepository.save(new IssueStatusHistory(
                issue.getId(),
                previousStatus,
                newStatus,
                user.getId(),
                user.getFullName()
        ));
    }

    private String savePhoto(MultipartFile photo) {

        if (photo == null || photo.isEmpty()) {
            return null;
        }

        if (photo.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Photo size must be less than 5 MB");
        }

        String contentType = photo.getContentType();

        if (contentType == null ||
                !(contentType.equals("image/jpeg") ||
                  contentType.equals("image/png") ||
                  contentType.equals("image/webp"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only JPG, PNG and WEBP photos are allowed");
        }

        String originalName = photo.getOriginalFilename();

        if (originalName == null || !originalName.contains(".")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid photo filename");
        }

        String extension = originalName.substring(
                originalName.lastIndexOf(".")).toLowerCase();

        if (!(extension.equals(".jpg") ||
              extension.equals(".jpeg") ||
              extension.equals(".png") ||
              extension.equals(".webp"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid photo extension");
        }

        try {
            Files.createDirectories(uploadDirectory);

            String fileName = UUID.randomUUID() + extension;
            Path destination = uploadDirectory.resolve(fileName);

            Files.copy(
                    photo.getInputStream(),
                    destination,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
            );

            return "/uploads/" + fileName;

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save photo");
        }
    }

    // Citizen submits complaint with photo
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public Issue reportIssueWithPhoto(
            @RequestPart("issue") Issue issue,
            @RequestPart(value = "photo", required = false)
                    MultipartFile photo,
            Authentication authentication) {

        AppUser user = getLoggedInUser(authentication);

        if (!"CITIZEN".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only citizens can submit complaints.");
        }

        assignDepartment(issue);

        issue.setId(null);
        issue.setCitizenId(user.getId());
        issue.setState("Karnataka");
        issue.setStatus("Reported");

        if (photo != null && !photo.isEmpty()) {
            issue.setPhotoPath(savePhoto(photo));
        }

        Issue savedIssue = issueRepository.save(issue);

        historyRepository.save(new IssueStatusHistory(
                savedIssue.getId(),
                null,
                "Reported",
                null,
                "Citizen"
        ));

        return savedIssue;
    }

    // JSON complaint submission
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public Issue reportIssue(
            @RequestBody Issue issue,
            Authentication authentication) {

        AppUser user = getLoggedInUser(authentication);

        if (!"CITIZEN".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only citizens can submit complaints.");
        }

        assignDepartment(issue);

        issue.setId(null);
        issue.setCitizenId(user.getId());
        issue.setState("Karnataka");
        issue.setStatus("Reported");

        Issue savedIssue = issueRepository.save(issue);

        historyRepository.save(new IssueStatusHistory(
                savedIssue.getId(),
                null,
                "Reported",
                null,
                "Citizen"
        ));

        return savedIssue;
    }

    // Citizens see their own complaints.
    // Admins see department ID + district complaints.
    // Super Admin sees all complaints.
    @GetMapping
    public List<Issue> getAllIssues(Authentication authentication) {

        AppUser user = getLoggedInUser(authentication);

        if ("SUPER_ADMIN".equals(user.getRole())) {
            return issueRepository.findAll();
        }

        if ("ADMIN".equals(user.getRole())) {
            return issueRepository.findByDepartmentIdAndDistrict(
                    user.getDepartmentId(),
                    user.getDistrict()
            );
        }

        if ("CITIZEN".equals(user.getRole())) {
            return issueRepository.findByCitizenId(user.getId());
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Access denied.");
    }

    // View one complaint with ownership checks
    @GetMapping("/{id}")
    public Issue getIssueById(
            @PathVariable Long id,
            Authentication authentication) {

        AppUser user = getLoggedInUser(authentication);

        Issue issue = issueRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Complaint not found."));

        boolean allowed =
                "SUPER_ADMIN".equals(user.getRole())
                || ("ADMIN".equals(user.getRole())
                    && Objects.equals(
                            issue.getDepartmentId(),
                            user.getDepartmentId())
                    && Objects.equals(
                            issue.getDistrict(),
                            user.getDistrict()))
                || ("CITIZEN".equals(user.getRole())
                    && Objects.equals(
                            issue.getCitizenId(),
                            user.getId()));

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot view this complaint.");
        }

        return issue;
    }

    // View status history of a complaint
    @GetMapping("/{id}/history")
    public List<IssueStatusHistory> getIssueHistory(
            @PathVariable Long id,
            Authentication authentication) {

        getIssueById(id, authentication);

        return historyRepository
                .findByIssueIdOrderByChangedAtAsc(id);
    }

    // Admin updates status, priority and response
    @PutMapping("/{id}")
    @Transactional
    public Issue updateIssue(
            @PathVariable Long id,
            @RequestBody Issue updatedIssue,
            Authentication authentication) {

        AppUser user = getLoggedInUser(authentication);

        Issue issue = issueRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Complaint not found."));

        boolean isSuperAdmin =
                "SUPER_ADMIN".equals(user.getRole());

        boolean isMatchingAdmin =
                "ADMIN".equals(user.getRole())
                && Objects.equals(
                        issue.getDepartmentId(),
                        user.getDepartmentId())
                && Objects.equals(
                        issue.getDistrict(),
                        user.getDistrict());

        if (!isSuperAdmin && !isMatchingAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot update this complaint.");
        }

        String previousStatus = issue.getStatus();

        if (updatedIssue.getStatus() != null) {

            Set<String> allowedStatuses = Set.of(
                    "Reported",
                    "Under Review",
                    "In Progress",
                    "Resolved"
            );

            if (!allowedStatuses.contains(updatedIssue.getStatus())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid complaint status.");
            }

            issue.setStatus(updatedIssue.getStatus());
        }

        if (updatedIssue.getPriority() != null) {
            issue.setPriority(updatedIssue.getPriority());
        }

        if (updatedIssue.getAdminResponse() != null &&
                !updatedIssue.getAdminResponse().isBlank()) {

            issue.setAdminResponse(updatedIssue.getAdminResponse());
            issue.setRespondedByAdminId(user.getId());
            issue.setRespondedByAdminName(user.getFullName());
            issue.setResponseDate(LocalDateTime.now());
        }

        if ("Resolved".equalsIgnoreCase(issue.getStatus())) {
            issue.setStatus("Resolved");
            issue.setResolvedByAdminId(user.getId());
            issue.setResolvedByAdminName(user.getFullName());

            if (!"Resolved".equalsIgnoreCase(previousStatus)) {
                issue.setResolvedAt(LocalDateTime.now());
            }
        } else {
            issue.setResolvedByAdminId(null);
            issue.setResolvedByAdminName(null);
            issue.setResolvedAt(null);
        }

        Issue savedIssue = issueRepository.save(issue);

        if (!Objects.equals(previousStatus, savedIssue.getStatus())) {
            recordStatus(
                    savedIssue,
                    previousStatus,
                    savedIssue.getStatus(),
                    user
            );
        }

        return savedIssue;
    }

    // Only Super Admin can delete a complaint
    @DeleteMapping("/{id}")
    @Transactional
    public String deleteIssue(
            @PathVariable Long id,
            Authentication authentication) {

        AppUser user = getLoggedInUser(authentication);

        if (!"SUPER_ADMIN".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only Super Admin can delete complaints.");
        }

        if (!issueRepository.existsById(id)) {
            return "Issue not found";
        }

        historyRepository.deleteAll(
                historyRepository.findByIssueIdOrderByChangedAtAsc(id));

        issueRepository.deleteById(id);

        return "Issue deleted successfully";
    }
}
