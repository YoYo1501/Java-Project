package com.judgeapp;

import java.util.Scanner;

// Problem 1: Sum of Two Numbers - Time Limit Exceeded
class SampleSumTLE {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int a = sc.nextInt();
        int b = sc.nextInt();
        // Simulate slow operation
        for (long i = 0; i < 1_000_000_000L; i++) {
            Math.sqrt(i);
        }
        System.out.println(a + b);
    }
}
