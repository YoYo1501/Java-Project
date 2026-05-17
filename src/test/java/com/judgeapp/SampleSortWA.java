package com.judgeapp;

import java.util.Scanner;
import java.util.Arrays;

// Problem 3: Sort Array - Wrong Answer
class SampleSortWA {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) {
            arr[i] = sc.nextInt();
        }
        Arrays.sort(arr);
        // BUG: Print in reverse
        for (int i = n - 1; i >= 0; i--) {
            if (i < n - 1) System.out.print(" ");
            System.out.print(arr[i]);
        }
        System.out.println();
    }
}
