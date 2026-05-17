package com.judgeapp;

import java.util.Scanner;

// Problem 2: Fibonacci Numbers - Time Limit Exceeded
class SampleFibTLE {
    static long fib(int n) {
        if (n <= 1) return 1;
        return fib(n - 1) + fib(n - 2); // SLOW: O(2^n)
    }
    
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        System.out.println(fib(n));
    }
}
