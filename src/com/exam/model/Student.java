package com.exam.model;

public class Student {
    private int id;
    private String name;
    private String email;
    private String rollNo;
    private int branchId;
    private boolean verified;

    public Student() {}

    public Student(int id, String name, String email, String rollNo, int branchId, boolean verified) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.rollNo = rollNo;
        this.branchId = branchId;
        this.verified = verified;
    }

    // ── getters / setters ──────────────────────────────────────────────
    public int     getId()       { return id; }
    public String  getName()     { return name; }
    public String  getEmail()    { return email; }
    public String  getRollNo()   { return rollNo; }
    public int     getBranchId() { return branchId; }
    public boolean isVerified()  { return verified; }

    public void setId(int id)             { this.id = id; }
    public void setName(String name)      { this.name = name; }
    public void setEmail(String email)    { this.email = email; }
    public void setRollNo(String rollNo)  { this.rollNo = rollNo; }
    public void setBranchId(int bid)      { this.branchId = bid; }
    public void setVerified(boolean v)    { this.verified = v; }

    @Override
    public String toString() {
        return String.format("Student[%d] %s | %s | Branch:%d | Verified:%b",
                id, name, rollNo, branchId, verified);
    }
}
