package com.judgeapp;

import java.util.Scanner;

// Problem 4: Check Palindrome - Wrong Answer
class SamplePalindromeWA {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String s = sc.nextLine().trim();
        String rev = new StringBuilder(s).reverse().toString();
        // BUG: Should use equalsIgnoreCase for case-insensitive
        if (s.equals(rev)) {
            System.out.println("YES");
        } else {
            System.out.println("NO");
        }
    }
}
