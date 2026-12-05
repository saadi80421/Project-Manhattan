
package com.example.text;

import java.util.Scanner;

public class CaesarCipher {

    public static String encrypt(String text, int key) {

        String result = "";
        key = Math.floorMod(key, 26);

        for (int i = 0; i < text.length(); i++) {

            char ch = text.charAt(i);

            if (ch >= 'A' && ch <= 'Z') {
                ch = (char) ((ch - 'A' + key) % 26 + 'A');
            }
            else if (ch >= 'a' && ch <= 'z') {
                ch = (char) ((ch - 'a' + key) % 26 + 'a');
            }

            result += ch;
        }

        return result;
    }

    public static String decrypt(String text, int key) {

        return encrypt(text, -key);
    }

    public static void main(String[] args) {

        Scanner input = new Scanner(System.in);

        System.out.println("===== CAESAR CIPHER =====");

        System.out.print("Enter your text: ");
        String text = input.nextLine();

        System.out.print("Enter numeric key: ");
        int key = input.nextInt();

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

        input.close();
    }
}
