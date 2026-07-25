package com.exam.service;

import com.exam.model.Student;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    public void sendRegistrationApprovalEmail(Student student) {
        System.out.println("\n\n=======================================================");
        System.out.println("📧 MOCK EMAIL NOTIFICATION: REGISTRATION APPROVED");
        System.out.println("=======================================================");
        System.out.println("To: " + student.getEmail());
        System.out.println("Subject: Your Account has been Verified! 🎉\n");
        System.out.println("Hello " + student.getName() + ",\n");
        System.out.println("Great news! Your registration has been reviewed and approved by the admin.");
        System.out.println("You can now log in to the Online Exam System using your credentials.\n");
        System.out.println("Best of luck with your exams!");
        System.out.println("=======================================================\n\n");
    }

    public void sendResultEmail(Student student, String examTitle, int score, int totalMarks, double percentage, String grade) {
        System.out.println("\n\n=======================================================");
        System.out.println("📧 MOCK EMAIL NOTIFICATION: EXAM RESULTS");
        System.out.println("=======================================================");
        System.out.println("To: " + student.getEmail());
        System.out.println("Subject: Results Published for " + examTitle + " 📊\n");
        System.out.println("Hello " + student.getName() + ",\n");
        System.out.println("Your exam has been graded! Here is your performance summary:");
        System.out.println("Exam: " + examTitle);
        System.out.println("Score: " + score + " / " + totalMarks);
        System.out.println("Percentage: " + String.format("%.1f", percentage) + "%");
        System.out.println("Grade: " + grade + "\n");
        if(grade.equals("F") || grade.equals("F (CHEATING)")) {
            System.out.println("Unfortunately, you did not pass this exam. Please reach out to your coordinator.");
        } else {
            System.out.println("Excellent work! Keep it up.");
        }
        System.out.println("=======================================================\n\n");
    }
}
