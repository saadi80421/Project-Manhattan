
package com.example;

import java.util.Scanner;

import com.example.audio.AudioXOREncryption;
import com.example.images.ImageXOREncryption;
import com.example.text.CaesarCipher;
import com.example.text.RailFenceCipher;
import com.example.text.VigenereCipher;

public class Main {

    static Scanner input = new Scanner(System.in);

    // Get valid number
    public static int getNumber(String message, int min, int max) {

        while (true) {

            System.out.print(message);
            String value = input.nextLine();

            try {

                int number = Integer.parseInt(value);

                if (number >= min && number <= max) {
                    return number;
                }

                System.out.println(
                        "Invalid input! Enter a number between "
                        + min + " and " + max + ".");

            } catch (NumberFormatException e) {

                System.out.println(
                        "Invalid input! Numbers only.");
            }
        }
    }

    // Get non-empty text
    public static String getText() {

        while (true) {

            System.out.print("Enter your text: ");
            String text = input.nextLine();

            if (!text.trim().isEmpty()) {
                return text;
            }

            System.out.println(
                    "Invalid input! Text cannot be empty.");
        }
    }

    // Get Vigenere keyword
    public static String getKeyword() {

        while (true) {

            System.out.print("Enter your keyword: ");
            String key = input.nextLine();

            if (VigenereCipher.validateKey(key)) {
                return key;
            }

            System.out.println(
                    "Invalid input! English letters only.");
        }
    }

    // Text encryption menu
    public static void textMenu() {

        boolean running = true;

        while (running) {

            System.out.println("\n===== TEXT ENCRYPTION =====");
            System.out.println("1. Caesar Cipher");
            System.out.println("2. Vigenere Cipher");
            System.out.println("3. Rail Fence Cipher");
            System.out.println("4. Back to Main Menu");

            int choice = getNumber("Choose cipher: ", 1, 4);

            if (choice == 4) {
                running = false;
                continue;
            }

            String text = getText();

            String result = "";

            if (choice == 1) {

                int key = getNumber(
                        "Enter numeric key (0-25): ", 0, 25);

                int operation = getNumber(
                        "1. Encrypt\n2. Decrypt\nChoose: ", 1, 2);

                if (operation == 1) {
                    result = CaesarCipher.encrypt(text, key);
                } else {
                    result = CaesarCipher.decrypt(text, key);
                }

            } else if (choice == 2) {

                String key = getKeyword();

                int operation = getNumber(
                        "1. Encrypt\n2. Decrypt\nChoose: ", 1, 2);

                if (operation == 1) {
                    result = VigenereCipher.encrypt(text, key);
                } else {
                    result = VigenereCipher.decrypt(text, key);
                }

            } else if (choice == 3) {

                int rails = getNumber(
                        "Enter number of rails: ", 1,
                        Integer.MAX_VALUE);

                int operation = getNumber(
                        "1. Encrypt\n2. Decrypt\nChoose: ", 1, 2);

                if (operation == 1) {
                    result = RailFenceCipher.encrypt(text, rails);
                } else {
                    result = RailFenceCipher.decrypt(text, rails);
                }
            }

            System.out.println("\nResult: " + result);
        }
    }

    // Image encryption and decryption menu
    public static void imageMenu() {

        boolean running = true;

        while (running) {

            System.out.println("\n===== IMAGE STEGANOGRAPHY =====");
            System.out.println("1. Encrypt Secret Text in Image");
            System.out.println("2. Decrypt Secret Text from Image");
            System.out.println("3. Back to Main Menu");

            int choice = getNumber(
                    "Choose operation: ", 1, 3);

            if (choice == 3) {
                running = false;
                continue;
            }

            try {

                if (choice == 1) {

                    // Encryption
                    System.out.println("\n===== ENCRYPTION =====");

                    System.out.print("Enter original image path: ");
                    String imagePath = input.nextLine();

                    System.out.print("Enter secret message: ");
                    String message = input.nextLine();

                    while (message.trim().isEmpty()) {
                        System.out.println(
                                "Invalid input! Message cannot be empty.");

                        System.out.print("Enter secret message: ");
                        message = input.nextLine();
                    }

                    System.out.print("Enter secret key: ");
                    String key = input.nextLine();

                    while (key.isEmpty()) {
                        System.out.println(
                                "Invalid input! Key cannot be empty.");

                        System.out.print("Enter secret key: ");
                        key = input.nextLine();
                    }

                    System.out.print(
                            "Enter output image path: ");

                    String outputPath = input.nextLine();

                    if (outputPath.trim().isEmpty()) {
                        outputPath = "encrypted_message.png";
                    }

                    if (!outputPath.toLowerCase().endsWith(".png")) {
                        outputPath += ".png";
                    }

                    ImageXOREncryption.encryptText(
                            imagePath,
                            message,
                            key,
                            outputPath
                    );

                    System.out.println(
                            "\nSecret message encrypted and hidden successfully!");

                    System.out.println(
                            "Encrypted image saved at: " + outputPath);
                }

                else if (choice == 2) {

                    // Decryption
                    System.out.println("\n===== DECRYPTION =====");

                    System.out.print(
                            "Enter encrypted image path: ");

                    String imagePath = input.nextLine();

                    System.out.print("Enter secret key: ");
                    String key = input.nextLine();

                    while (key.isEmpty()) {
                        System.out.println(
                                "Invalid input! Key cannot be empty.");

                        System.out.print("Enter secret key: ");
                        key = input.nextLine();
                    }

                    String decryptedMessage =
                            ImageXOREncryption.decryptText(
                                    imagePath, key);

                    System.out.println(
                            "\nRecovered Secret Message:");

                    System.out.println(decryptedMessage);
                }

            } catch (Exception e) {

                System.out.println(
                        "\nOperation failed: " + e.getMessage());
            }
        }
    }


    // Audio steganography menu
    public static void audioMenu() {

        boolean running = true;

        while (running) {

            System.out.println("\n===== AUDIO STEGANOGRAPHY =====");

            System.out.println("1. Encrypt Secret Message in Audio");
            System.out.println("2. Decrypt Secret Message from Audio");
            System.out.println("3. Back to Main Menu");

            int choice = getNumber(
                    "Choose operation: ", 1, 3);

            if (choice == 3) {
                running = false;
                continue;
            }

            try {

                if (choice == 1) {

                    System.out.println("\n===== AUDIO ENCRYPTION =====");

                    System.out.print("Enter original WAV path: ");
                    String audioPath = input.nextLine();

                    System.out.print("Enter secret message: ");
                    String message = input.nextLine();

                    while (message.trim().isEmpty()) {

                        System.out.println(
                                "Invalid input! Message cannot be empty.");

                        System.out.print("Enter secret message: ");
                        message = input.nextLine();
                    }

                    System.out.print("Enter secret key: ");
                    String key = input.nextLine();

                    while (key.isEmpty()) {

                        System.out.println(
                                "Invalid input! Key cannot be empty.");

                        System.out.print("Enter secret key: ");
                        key = input.nextLine();
                    }

                    System.out.print(
                            "Enter output WAV path: ");

                    String outputPath = input.nextLine();

                    while (outputPath.trim().isEmpty()) {

                        System.out.println(
                                "Invalid output path!");

                        System.out.print(
                                "Enter output WAV path: ");

                        outputPath = input.nextLine();
                    }

                    if (!outputPath.toLowerCase().endsWith(".wav")) {
                        outputPath += ".wav";
                    }

                    AudioXOREncryption.encryptMessage(
                            audioPath,
                            message,
                            key,
                            outputPath
                    );

                    System.out.println(
                            "\nSecret message hidden successfully!");

                    System.out.println(
                            "Encrypted audio saved at: " + outputPath);
                }

                else if (choice == 2) {

                    System.out.println("\n===== AUDIO DECRYPTION =====");

                    System.out.print(
                            "Enter encrypted WAV path: ");

                    String audioPath = input.nextLine();

                    System.out.print("Enter secret key: ");
                    String key = input.nextLine();

                    while (key.isEmpty()) {

                        System.out.println(
                                "Invalid input! Key cannot be empty.");

                        System.out.print("Enter secret key: ");
                        key = input.nextLine();
                    }

                    String message =
                            AudioXOREncryption.decryptMessage(
                                    audioPath, key);

                    System.out.println(
                            "\nRecovered Secret Message:");

                    System.out.println(message);
                }

            } catch (Exception e) {

                System.out.println(
                        "\nOperation failed: " + e.getMessage());
            }
        }
    }


    // Main menu
    public static void main(String[] args) {

        boolean running = true;

        while (running) {

            System.out.println("\n==================================");
            System.out.println("         PROJECT MANHATTAN");
            System.out.println("==================================");

            System.out.println("1. Text Encryption / Decryption");
            System.out.println("2. Image Encryption / Decryption");
            System.out.println("3. Audio Encryption / Decryption");
            System.out.println("4. Exit");

            int choice = getNumber(
                    "\nEnter your choice: ", 1, 4);

            switch (choice) {

                case 1 -> textMenu();

                case 2 -> imageMenu();

                case 3 -> audioMenu();

                case 4 -> {
                    running = false;
                    System.out.println(
                            "\nThank you for using Project Manhattan!");
                }
            }
        }

        input.close();
    }
}
