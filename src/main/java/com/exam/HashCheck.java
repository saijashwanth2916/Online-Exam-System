package com.exam;
import com.exam.util.PasswordUtil;
public class HashCheck {
    public static void main(String[] args) {
        System.out.println("admin123 -> " + PasswordUtil.hash("admin123"));
    }
}
