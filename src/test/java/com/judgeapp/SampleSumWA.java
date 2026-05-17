package com.judgeapp;

import java.util.Scanner;

// Problem 1: Sum of Two Numbers - Wrong Answer
class SampleSumWA {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int a = sc.nextInt();
        int b = sc.nextInt();
        System.out.println(a - b); // BUG: should be a + b
    }
}
