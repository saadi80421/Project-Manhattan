
package com.example.text;

import java.util.Scanner;

public class RailFenceCipher {

    // Encryption method
    public static String encrypt(String text, int rails) {

        if (rails == 1 || rails >= text.length()) {
            return text;
        }

        char[][] fence = new char[rails][text.length()];

        int row = 0;
        int direction = 1;

        // Arrange characters in zigzag pattern
        for (int col = 0; col < text.length(); col++) {

            fence[row][col] = text.charAt(col);

            if (row == 0) {
                direction = 1;
            }
            else if (row == rails - 1) {
                direction = -1;
            }

            row += direction;
        }

        String result = "";

        // Read characters row by row
        for (int i = 0; i < rails; i++) {

            for (int j = 0; j < text.length(); j++) {

                if (fence[i][j] != '\0') {
                    result += fence[i][j];
                }
            }
        }

        return result;
    }

    // Decryption method
    public static String decrypt(String text, int rails) {

        if (rails == 1 || rails >= text.length()) {
            return text;
        }

        int length = text.length();

        char[][] fence = new char[rails][length];
        boolean[][] pattern = new boolean[rails][length];

        int row = 0;
        int direction = 1;

        // Mark zigzag positions
        for (int col = 0; col < length; col++) {

            pattern[row][col] = true;

            if (row == 0) {
                direction = 1;
            }
            else if (row == rails - 1) {
                direction = -1;
            }

            row += direction;
        }

        // Fill marked positions
        int index = 0;

        for (int i = 0; i < rails; i++) {

            for (int j = 0; j < length; j++) {

                if (pattern[i][j]) {

                    fence[i][j] = text.charAt(index);
                    index++;
                }
            }
        }

        // Read characters in zigzag order
        String result = "";

        row = 0;
        direction = 1;

        for (int col = 0; col < length; col++) {

            result += fence[row][col];

            if (row == 0) {
                direction = 1;
            }
            else if (row == rails - 1) {
                direction = -1;
            }

            row += direction;
        }

        return result;
    }

    // Main method
    public static void main(String[] args) {

        Scanner input = new Scanner(System.in);

        System.out.println("===== RAIL FENCE CIPHER =====");

        System.out.print("Enter your text: ");
        String text = input.nextLine();

        System.out.print("Enter number of rails: ");
        int rails = input.nextInt();

        if (rails < 1) {

            System.out.println(
                    "Invalid key! Rails must be at least 1.");

        }
        else {

            System.out.println("\n1. Encrypt");
            System.out.println("2. Decrypt");

            System.out.print("Choose operation: ");
            int choice = input.nextInt();

            if (choice == 1) {

                System.out.println("Encrypted Text: "
                        + encrypt(text, rails));

            }
            else if (choice == 2) {

                System.out.println("Decrypted Text: "
                        + decrypt(text, rails));

            }
            else {

                System.out.println("Invalid choice!");
            }
        }

        input.close();
    }
}
