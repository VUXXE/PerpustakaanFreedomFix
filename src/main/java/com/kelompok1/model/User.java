package com.kelompok1.model;

public class User {
    public static final String[] VISITOR_CATEGORIES = {
        "Mahasiswa", "Peneliti", "Wartawan", "Akademisi", "Umum"
    };

    private int userId;
    private String memberCode;
    private String username;
    private String passwordHash;
    private String fullName;
    private String email;
    private String phone;
    private String role;
    private String status;
    private String address;
    private String visitorCategory = "Umum";
    private String createdAt;

    public User() {}

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    
    public String getMemberCode() { return memberCode; }
    public void setMemberCode(String memberCode) { this.memberCode = memberCode; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getVisitorCategory() {
        return visitorCategory == null || visitorCategory.isBlank() ? "Umum" : visitorCategory;
    }
    public void setVisitorCategory(String visitorCategory) {
        this.visitorCategory = (visitorCategory == null || visitorCategory.isBlank()) ? "Umum" : visitorCategory;
    }
    
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
