package com.judgeapp;

import java.util.Scanner;

// Problem 2: Fibonacci Numbers - Correct Solution
class SampleFibAC {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        if (n <= 2) {
            System.out.println(1);
            return;
        }
        long a = 1, b = 1;
        for (int i = 3; i <= n; i++) {
            long temp = a + b;
            a = b;
            b = temp;
        }
        System.out.println(b);
    }
}
