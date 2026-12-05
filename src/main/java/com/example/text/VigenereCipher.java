
package com.example.text;

import java.util.Scanner;

public class VigenereCipher {

    // Validate keyword
    public static boolean validateKey(String key) {

        if (key.isEmpty()) {
            return false;
        }

        for (int i = 0; i < key.length(); i++) {

            char ch = key.charAt(i);

            if (!((ch >= 'A' && ch <= 'Z') ||
                  (ch >= 'a' && ch <= 'z'))) {
                return false;
            }
        }

        return true;
    }

    // Encryption method
    public static String encrypt(String text, String key) {

        String result = "";
        int keyIndex = 0;

        for (int i = 0; i < text.length(); i++) {

            char ch = text.charAt(i);

            if ((ch >= 'A' && ch <= 'Z') ||
                (ch >= 'a' && ch <= 'z')) {

                int shift = Character.toUpperCase(
                        key.charAt(keyIndex % key.length())) - 'A';

                char base = (ch >= 'A' && ch <= 'Z')
                        ? 'A' : 'a';

                char encrypted = (char)
                        ((ch - base + shift) % 26 + base);

                result += encrypted;
                keyIndex++;
            }
            else {

                result += ch;
            }
        }

        return result;
    }

    // Decryption method
    public static String decrypt(String text, String key) {

        String result = "";
        int keyIndex = 0;

        for (int i = 0; i < text.length(); i++) {

            char ch = text.charAt(i);

            if ((ch >= 'A' && ch <= 'Z') ||
                (ch >= 'a' && ch <= 'z')) {

                int shift = Character.toUpperCase(
                        key.charAt(keyIndex % key.length())) - 'A';

                char base = (ch >= 'A' && ch <= 'Z')
                        ? 'A' : 'a';

                char decrypted = (char)
                        ((ch - base - shift + 26) % 26 + base);

                result += decrypted;
                keyIndex++;
            }
            else {

                result += ch;
            }
        }

        return result;
    }

    // Main method
    public static void main(String[] args) {

        Scanner input = new Scanner(System.in);

        System.out.println("===== VIGENERE CIPHER =====");

        System.out.print("Enter your text: ");
        String text = input.nextLine();

        System.out.print("Enter keyword: ");
        String key = input.nextLine();

        if (!validateKey(key)) {

            System.out.println(
                    "Invalid key! Enter English letters only.");

        }
        else {

            System.out.println("\n1. Encrypt");
            System.out.println("2. Decrypt");

            System.out.print("Choose operation: ");
            int choice = input.nextInt();

            if (choice == 1) {

                System.out.println("Encrypted Text: "
                        + encrypt(text, key));

            }
            else if (choice == 2) {

                System.out.println("Decrypted Text: "
                        + decrypt(text, key));

            }
            else {

                System.out.println("Invalid choice!");
            }
        }

        input.close();
    }
}
