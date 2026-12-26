package com.duhan.ams.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false, length = 20)
    private String accountStatus = "PENDING_APPROVAL"; // PENDING_APPROVAL | APPROVED | REJECTED

    @Column(length = 120)
    private String fullName;

    @Column(length = 40)
    private String phone;

    @Column(length = 20)
    private String requestedFloor;

    @Column(length = 30)
    private String requestedUnit;

    private Integer occupantsCount = 1;

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String e) { this.email = e; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String p) { this.passwordHash = p; }
    public String getRole() { return role; }
    public void setRole(String r) { this.role = r; }
    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRequestedFloor() { return requestedFloor; }
    public void setRequestedFloor(String requestedFloor) { this.requestedFloor = requestedFloor; }
    public String getRequestedUnit() { return requestedUnit; }
    public void setRequestedUnit(String requestedUnit) { this.requestedUnit = requestedUnit; }
    public Integer getOccupantsCount() { return occupantsCount; }
    public void setOccupantsCount(Integer occupantsCount) { this.occupantsCount = occupantsCount; }
}
