
package com.example.audio;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32;


public class AudioXOREncryption {

    private static final int MAGIC = 0x53544741;

    // Convert integer into 4 bytes
    public static byte[] intToBytes(int value) {

        return new byte[] {
            (byte) (value >>> 24),
            (byte) (value >>> 16),
            (byte) (value >>> 8),
            (byte) value
        };
    }

    // Convert 4 bytes into integer
    public static int bytesToInt(byte[] data, int offset) {

        return ((data[offset] & 255) << 24)
                | ((data[offset + 1] & 255) << 16)
                | ((data[offset + 2] & 255) << 8)
                | (data[offset + 3] & 255);
    }

    // XOR encryption and decryption
    public static byte[] xorProcess(byte[] data, String key) {

        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length == 0) {
            throw new IllegalArgumentException(
                    "Secret key cannot be empty!");
        }

        byte[] result = new byte[data.length];

        for (int i = 0; i < data.length; i++) {

            result[i] = (byte) (
                    data[i] ^ keyBytes[i % keyBytes.length]);
        }

        return result;
    }

    // Find WAV audio data section
    public static int[] findAudioData(byte[] wav)
            throws Exception {

        if (wav.length < 44 ||
                !new String(wav, 0, 4,
                        StandardCharsets.US_ASCII).equals("RIFF") ||
                !new String(wav, 8, 4,
                        StandardCharsets.US_ASCII).equals("WAVE")) {

            throw new Exception("Invalid WAV audio file!");
        }

        int position = 12;
        boolean pcmFound = false;

        while (position + 8 <= wav.length) {

            String chunk = new String(
                    wav, position, 4, StandardCharsets.US_ASCII);

            long chunkSize = Integer.toUnsignedLong(
                    readLittleEndianInt(wav, position + 4));

            long chunkStart = position + 8;
            long chunkEnd = chunkStart + chunkSize;

            if (chunkEnd > wav.length) {
                throw new Exception("Damaged WAV file!");
            }

            if (chunk.equals("fmt ")) {

                if (chunkSize < 16) {
                    throw new Exception("Invalid WAV format!");
                }

                int format = readLittleEndianShort(
                        wav, (int) chunkStart);

                if (format != 1) {
                    throw new Exception(
                            "Only uncompressed PCM WAV is supported!");
                }

                pcmFound = true;
            }

            if (chunk.equals("data")) {

                if (!pcmFound) {
                    throw new Exception(
                            "WAV format information not found!");
                }

                return new int[] {
                    (int) chunkStart,
                    (int) chunkSize
                };
            }

            position = (int) (chunkEnd + (chunkSize % 2));
        }

        throw new Exception("WAV audio data not found!");
    }

    // Read little-endian integer
    public static int readLittleEndianInt(
            byte[] data, int offset) {

        return (data[offset] & 255)
                | ((data[offset + 1] & 255) << 8)
                | ((data[offset + 2] & 255) << 16)
                | ((data[offset + 3] & 255) << 24);
    }

    // Read little-endian short
    public static int readLittleEndianShort(
            byte[] data, int offset) {

        return (data[offset] & 255)
                | ((data[offset + 1] & 255) << 8);
    }

    // Hide bytes inside audio data using LSB
    public static void hideBytes(
            byte[] wav, int offset, int capacity, byte[] data)
            throws Exception {

        long requiredBits = (long) data.length * 8;

        if (requiredBits > capacity) {
            throw new Exception(
                    "Audio file is too small for this message!");
        }

        int bitPosition = 0;

        for (byte value : data) {

            for (int bit = 7; bit >= 0; bit--) {

                int index = offset + bitPosition;

                int newBit = (value >> bit) & 1;

                wav[index] = (byte) (
                        (wav[index] & 254) | newBit);

                bitPosition++;
            }
        }
    }

    // Extract hidden bytes from audio
    public static byte[] extractBytes(
            byte[] wav, int offset, int capacity, int length)
            throws Exception {

        if (length < 0 || (long) length * 8 > capacity) {
            throw new Exception("Invalid hidden message!");
        }

        byte[] result = new byte[length];

        for (int i = 0; i < length * 8; i++) {

            int index = offset + i;

            int bit = wav[index] & 1;

            result[i / 8] |=
                    (byte) (bit << (7 - (i % 8)));
        }

        return result;
    }

    // Encrypt message and hide it inside WAV
    public static void encryptMessage(
            String audioPath,
            String message,
            String key,
            String outputPath) throws Exception {

        if (key == null || key.isEmpty()) {
            throw new Exception("Secret key cannot be empty!");
        }

        if (message == null || message.isEmpty()) {
            throw new Exception("Message cannot be empty!");
        }

        File file = new File(audioPath);

        if (!file.exists() || !file.isFile()) {
            throw new Exception("Audio file not found!");
        }

        byte[] wav = Files.readAllBytes(file.toPath());

        int[] audioSection = findAudioData(wav);

        int offset = audioSection[0];
        int capacity = audioSection[1];

        byte[] original = message.getBytes(
                StandardCharsets.UTF_8);

        // Calculate message checksum
        CRC32 crc = new CRC32();
        crc.update(original);

        byte[] checksum = intToBytes((int) crc.getValue());

        byte[] completeMessage = new byte[original.length + 4];

        System.arraycopy(
                original, 0, completeMessage, 0, original.length);

        System.arraycopy(
                checksum, 0, completeMessage,
                original.length, 4);

        // XOR encrypt message and checksum
        byte[] encrypted = xorProcess(completeMessage, key);

        // Create header: magic number + encrypted length
        byte[] header = new byte[8];

        System.arraycopy(
                intToBytes(MAGIC), 0, header, 0, 4);

        System.arraycopy(
                intToBytes(encrypted.length), 0, header, 4, 4);

        // Combine header and encrypted message
        byte[] completeData = new byte[header.length
                + encrypted.length];

        System.arraycopy(
                header, 0, completeData, 0, header.length);

        System.arraycopy(
                encrypted, 0, completeData,
                header.length, encrypted.length);

        // Hide data inside audio
        hideBytes(wav, offset, capacity, completeData);

        Files.write(Path.of(outputPath), wav);
    }

    // Extract and decrypt message from WAV
    public static String decryptMessage(
            String audioPath, String key) throws Exception {

        if (key == null || key.isEmpty()) {
            throw new Exception("Secret key cannot be empty!");
        }

        File file = new File(audioPath);

        if (!file.exists() || !file.isFile()) {
            throw new Exception("Audio file not found!");
        }

        byte[] wav = Files.readAllBytes(file.toPath());

        int[] audioSection = findAudioData(wav);

        int offset = audioSection[0];
        int capacity = audioSection[1];

        // Extract header
        byte[] header = extractBytes(
                wav, offset, capacity, 8);

        int magic = bytesToInt(header, 0);
        int length = bytesToInt(header, 4);

        if (magic != MAGIC) {
            throw new Exception(
                    "No hidden message found in this audio!");
        }

        if (length < 4 ||
                64L + (long) length * 8 > capacity) {

            throw new Exception("Invalid hidden message!");
        }

        // Extract encrypted message
        byte[] encrypted = extractBytes(
                wav, offset + 64, capacity - 64, length);

        // Reverse XOR encryption
        byte[] decrypted = xorProcess(encrypted, key);

        byte[] original = Arrays.copyOf(
                decrypted, decrypted.length - 4);

        int storedChecksum = bytesToInt(
                decrypted, decrypted.length - 4);

        CRC32 crc = new CRC32();
        crc.update(original);

        if ((int) crc.getValue() != storedChecksum) {
            throw new Exception(
                    "Wrong key or damaged hidden message!");
        }

        return new String(original, StandardCharsets.UTF_8);
    }
}
