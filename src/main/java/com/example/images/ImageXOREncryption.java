
package com.example.images;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;

public class ImageXOREncryption {

    private static final int MAGIC = 0x53544731;

    // XOR encryption and decryption
    public static byte[] xorProcess(byte[] data, String key) {

        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[data.length];

        for (int i = 0; i < data.length; i++) {
            result[i] = (byte) (
                    data[i] ^ keyBytes[i % keyBytes.length]);
        }

        return result;
    }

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

    // Hide encrypted message inside image
    public static BufferedImage hideMessage(
            BufferedImage image, byte[] encryptedData)
            throws Exception {

        int width = image.getWidth();
        int height = image.getHeight();

        // Header: magic number + encrypted data length
        byte[] header = new byte[8];

        System.arraycopy(intToBytes(MAGIC), 0, header, 0, 4);
        System.arraycopy(
                intToBytes(encryptedData.length), 0, header, 4, 4);

        long requiredBits = 64L + (long) encryptedData.length * 8;
        long availableBits = (long) width * height;

        if (requiredBits > availableBits) {
            throw new Exception(
                    "Image is too small for this secret message!");
        }

        BufferedImage output = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB);

        // Copy original image
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                output.setRGB(x, y, image.getRGB(x, y));
            }
        }

        // Embed header first, then encrypted message
        int bitPosition = 0;

        for (byte value : header) {
            for (int bit = 7; bit >= 0; bit--) {

                int x = bitPosition % width;
                int y = bitPosition / width;

                int pixel = output.getRGB(x, y);
                int blue = pixel & 255;

                int newBit = (value >> bit) & 1;
                blue = (blue & 254) | newBit;

                output.setRGB(
                        x, y, (pixel & 0xFFFFFF00) | blue);

                bitPosition++;
            }
        }

        for (byte value : encryptedData) {
            for (int bit = 7; bit >= 0; bit--) {

                int x = bitPosition % width;
                int y = bitPosition / width;

                int pixel = output.getRGB(x, y);
                int blue = pixel & 255;

                int newBit = (value >> bit) & 1;
                blue = (blue & 254) | newBit;

                output.setRGB(
                        x, y, (pixel & 0xFFFFFF00) | blue);

                bitPosition++;
            }
        }

        return output;
    }

    // Extract encrypted message from image
    public static byte[] extractMessage(BufferedImage image)
            throws Exception {

        int width = image.getWidth();
        int height = image.getHeight();

        long availableBits = (long) width * height;

        if (availableBits < 64) {
            throw new Exception("Invalid image!");
        }

        byte[] header = new byte[8];

        // Read header from first 64 pixels
        for (int i = 0; i < 64; i++) {

            int x = i % width;
            int y = i / width;

            int pixel = image.getRGB(x, y);
            int bit = pixel & 1;

            header[i / 8] |= (byte) (bit << (7 - (i % 8)));
        }

        int magic = bytesToInt(header, 0);
        int length = bytesToInt(header, 4);

        if (magic != MAGIC) {
            throw new Exception(
                    "No StegoVault message found in this image!");
        }

        if (length < 4 ||
                64L + (long) length * 8 > availableBits) {

            throw new Exception(
                    "Invalid hidden message or damaged image!");
        }

        byte[] encryptedData = new byte[length];

        // Extract encrypted message
        for (int i = 0; i < length * 8; i++) {

            int position = i + 64;

            int x = position % width;
            int y = position / width;

            int pixel = image.getRGB(x, y);
            int bit = pixel & 1;

            encryptedData[i / 8] |=
                    (byte) (bit << (7 - (i % 8)));
        }

        return encryptedData;
    }

    // Encrypt text and hide it inside an image
    public static void encryptText(
            String imagePath,
            String message,
            String key,
            String outputPath) throws Exception {

        if (key == null || key.isEmpty()) {
            throw new Exception("Secret key cannot be empty!");
        }

        BufferedImage image = ImageIO.read(new File(imagePath));

        if (image == null) {
            throw new Exception("Invalid image file!");
        }

        byte[] original = message.getBytes(StandardCharsets.UTF_8);

        // Calculate checksum of original message
        CRC32 crc = new CRC32();
        crc.update(original);

        byte[] checksum = intToBytes((int) crc.getValue());

        byte[] data = new byte[original.length + 4];

        System.arraycopy(original, 0, data, 0, original.length);
        System.arraycopy(checksum, 0, data, original.length, 4);

        // XOR encrypt message and checksum
        byte[] encrypted = xorProcess(data, key);

        BufferedImage result = hideMessage(image, encrypted);

        boolean saved = ImageIO.write(
                result, "png", new File(outputPath));

        if (!saved) {
            throw new Exception("Unable to save PNG image!");
        }
    }

    // Extract and decrypt text from image
    public static String decryptText(
            String imagePath, String key) throws Exception {

        if (key == null || key.isEmpty()) {
            throw new Exception("Secret key cannot be empty!");
        }

        BufferedImage image = ImageIO.read(new File(imagePath));

        if (image == null) {
            throw new Exception("Invalid image file!");
        }

        byte[] encrypted = extractMessage(image);

        // Reverse XOR encryption
        byte[] decrypted = xorProcess(encrypted, key);

        if (decrypted.length < 4) {
            throw new Exception("Invalid hidden message!");
        }

        byte[] message = Arrays.copyOf(
                decrypted, decrypted.length - 4);

        int storedChecksum = bytesToInt(
                decrypted, decrypted.length - 4);

        CRC32 crc = new CRC32();
        crc.update(message);

        if ((int) crc.getValue() != storedChecksum) {
            throw new Exception(
                    "Wrong secret key or damaged hidden message!");
        }

        return new String(message, StandardCharsets.UTF_8);
    }
}
