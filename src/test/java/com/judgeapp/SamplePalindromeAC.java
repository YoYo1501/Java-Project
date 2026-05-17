package com.judgeapp;

import java.util.Scanner;

// Problem 4: Check Palindrome - Correct Solution
class SamplePalindromeAC {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String s = sc.nextLine().trim();
        String rev = new StringBuilder(s).reverse().toString();
        if (s.equals(rev)) {
            System.out.println("YES");
        } else {
            System.out.println("NO");
        }
    }
}
