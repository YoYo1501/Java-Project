package com.judgeapp;

import java.util.Scanner;

// Problem 2: Fibonacci Numbers - Wrong Answer
class SampleFibWA {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        long a = 0, b = 1;
        for (int i = 0; i < n; i++) {
            long temp = a + b;
            a = b;
            b = temp;
        }
        System.out.println(a); // BUG: off by one
    }
}
