package com.exam.util;

import java.util.Scanner;

public class ConsoleUtil {

    private static final Scanner sc = new Scanner(System.in);

    private ConsoleUtil() {}

    public static String prompt(String message) {
        System.out.print(message);
        return sc.nextLine().trim();
    }

    public static int promptInt(String message) {
        while (true) {
            System.out.print(message);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("  ✗ Please enter a valid number.");
            }
        }
    }

    public static void separator() {
        System.out.println("─".repeat(60));
    }

    public static void header(String title) {
        System.out.println();
        separator();
        System.out.println("  " + title);
        separator();
    }
}
