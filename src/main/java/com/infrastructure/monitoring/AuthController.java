
package com.infrastructure.monitoring;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public record RegisterRequest(
            String fullName,
            String email,
            String mobileNumber,
            String password,
            String confirmPassword,
            Long departmentId,
            String department,
            String district) {
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in."));
        }

        AppUser user = userRepository
                .findByEmail(authentication.getName())
                .orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "User not found."));
        }

        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "fullName", user.getFullName(),
                "role", user.getRole()
        ));
    }

    private ResponseEntity<?> validate(RegisterRequest request) {

        if (request.fullName() == null ||
                request.fullName().isBlank() ||
                request.email() == null ||
                request.email().isBlank() ||
                request.mobileNumber() == null ||
                !request.mobileNumber().matches("[6-9][0-9]{9}") ||
                request.password() == null ||
                request.password().length() < 8 ||
                !request.password().equals(request.confirmPassword())) {

            return ResponseEntity.badRequest().body(Map.of(
                    "message",
                    "Check your details. Enter a valid Indian mobile number, a password of at least 8 characters, and matching passwords."
            ));
        }

        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Email is already registered."
            ));
        }

        if (userRepository.existsByMobileNumber(request.mobileNumber())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Mobile number is already registered."
            ));
        }

        return null;
    }

    @PostMapping("/register/citizen")
    public ResponseEntity<?> registerCitizen(
            @RequestBody RegisterRequest request) {

        ResponseEntity<?> error = validate(request);
        if (error != null) return error;

        AppUser user = new AppUser();

        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setMobileNumber(request.mobileNumber());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole("CITIZEN");
        user.setApproved(true);

        userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Citizen account created successfully."
        ));
    }

    @PostMapping("/register/admin")
    public ResponseEntity<?> registerAdmin(
            @RequestBody RegisterRequest request) {

        ResponseEntity<?> error = validate(request);
        if (error != null) return error;

        if (request.departmentId() == null ||
                request.district() == null ||
                request.district().isBlank()) {

            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Department and district are required."
            ));
        }

        Department department = departmentRepository
                .findById(request.departmentId())
                .filter(Department::isActive)
                .orElse(null);

        if (department == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Please select a valid active department."
            ));
        }

        AppUser user = new AppUser();

        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setMobileNumber(request.mobileNumber());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole("ADMIN");

        // Save both the internal ID and readable department name
        user.setDepartmentId(department.getId());
        user.setDepartment(department.getName());

        user.setDistrict(request.district());
        user.setApproved(false);

        userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message",
                "Admin registration submitted. Awaiting Super Admin approval."
        ));
    }
}
