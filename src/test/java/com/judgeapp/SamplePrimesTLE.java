package com.judgeapp;

import java.util.Scanner;

// Problem 5: Count Primes - Time Limit Exceeded (Slow - Trial Division)
class SamplePrimesTLE {
    static boolean isPrime(int n) {
        if (n < 2) return false;
        for (int i = 2; i <= n; i++) { // SLOW: trial division
            if (n % i == 0) return false;
        }
        return true;
    }
    
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int count = 0;
        for (int i = 2; i < n; i++) {
            if (isPrime(i)) count++;
        }
        System.out.println(count);
    }
}
