package com.exam.model;

public class Coordinator {
    private int id;
    private String name;
    private String email;
    private int branchId;

    public Coordinator() {}

    public Coordinator(int id, String name, String email, int branchId) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.branchId = branchId;
    }

    public int    getId()       { return id; }
    public String getName()     { return name; }
    public String getEmail()    { return email; }
    public int    getBranchId() { return branchId; }

    @Override
    public String toString() {
        return String.format("Coordinator[%d] %s <%s> Branch:%d", id, name, email, branchId);
    }
}
