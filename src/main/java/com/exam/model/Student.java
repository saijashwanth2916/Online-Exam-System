package com.exam.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

public class Student {
    private int id;
    private String name;
    private String email;
    private String rollNo;
    private int branchId;
    private boolean verified;
    private String password; // Added for registration DTO support
    private String registrationNote; // Optional note submitted during registration

    public Student() {}

    public Student(int id, String name, String email, String rollNo, int branchId, boolean verified, String registrationNote) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.rollNo = rollNo;
        this.branchId = branchId;
        this.verified = verified;
        this.registrationNote = registrationNote;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRollNo() { return rollNo; }
    public void setRollNo(String rollNo) { this.rollNo = rollNo; }
    public int getBranchId() { return branchId; }
    public void setBranchId(int branchId) { this.branchId = branchId; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRegistrationNote() { return registrationNote; }
    public void setRegistrationNote(String registrationNote) { this.registrationNote = registrationNote; }

    @Override
    public String toString() {
        return String.format("Student[%d] %s | %s | Branch:%d | Verified:%b | Note:%s",
                id, name, rollNo, branchId, verified, registrationNote);
    }
}
