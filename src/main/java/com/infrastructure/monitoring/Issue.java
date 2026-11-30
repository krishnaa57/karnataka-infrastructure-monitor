
package com.infrastructure.monitoring;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Issue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long citizenId;
    private String category;
    private String description;

    private String state;
    private String district;
    private String city;
    private String location;

    @Column(name = "issue_status")
    private String status = "Reported";

    private String priority = "Medium";

    // Existing department name retained for compatibility
    private String department;

    // New centralized department ID
    @Column(name = "department_id")
    private Long departmentId;

    private Double latitude;
    private Double longitude;

    @Column(length = 500)
    private String photoPath;

    @Column(length = 2000)
    private String adminResponse;

    private Long respondedByAdminId;
    private String respondedByAdminName;
    private LocalDateTime responseDate;

    private Long resolvedByAdminId;
    private String resolvedByAdminName;
    private LocalDateTime resolvedAt;

    public Issue() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCitizenId() { return citizenId; }
    public void setCitizenId(Long citizenId) { this.citizenId = citizenId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public String getAdminResponse() { return adminResponse; }
    public void setAdminResponse(String adminResponse) { this.adminResponse = adminResponse; }

    public Long getRespondedByAdminId() { return respondedByAdminId; }
    public void setRespondedByAdminId(Long id) { this.respondedByAdminId = id; }

    public String getRespondedByAdminName() { return respondedByAdminName; }
    public void setRespondedByAdminName(String name) { this.respondedByAdminName = name; }

    public LocalDateTime getResponseDate() { return responseDate; }
    public void setResponseDate(LocalDateTime date) { this.responseDate = date; }

    public Long getResolvedByAdminId() { return resolvedByAdminId; }
    public void setResolvedByAdminId(Long id) { this.resolvedByAdminId = id; }

    public String getResolvedByAdminName() { return resolvedByAdminName; }
    public void setResolvedByAdminName(String name) { this.resolvedByAdminName = name; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime date) { this.resolvedAt = date; }
}
