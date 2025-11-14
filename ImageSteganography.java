import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Basic LSB steganography program (option A, relative paths).
 * - Uses 1 LSB in each R, G, B (3 bits/pixel).
 * - Expects input.png in same folder as .class/.java (or creates a dummy input.png).
 * - Produces output.png in same folder.
 */
public class ImageSteganography {

    public static void main(String[] args) {
        // Option 2: Use files in the project folder (relative)
        String originalImagePath = "input.png";
        String outputImagePath   = "output.png";
        String secretMessage = "This is a top secret message. Java is powerful!";

        System.out.println("Starting steganography process...");
        System.out.println("Original Message: " + secretMessage);

        // Diagnostic about paths/files
        File inputFile = new File(originalImagePath);
        System.out.println("Input file absolute path: " + inputFile.getAbsolutePath());

        // If input doesn't exist, create a small dummy PNG (100x100 white)
        if (!inputFile.exists()) {
            System.out.println("Input image not found, creating a dummy 'input.png'...");
            createDummyImage(originalImagePath);
        }

        // Print file diagnostics
        System.out.println("Exists: " + inputFile.exists() + ", isFile: " + inputFile.isFile() + ", readable: " + inputFile.canRead() + ", size: " + (inputFile.exists() ? inputFile.length() : 0));

        // Embed
        boolean ok = embedMessage(originalImagePath, outputImagePath, secretMessage);
        if (!ok) {
            System.err.println("Embedding failed.");
            return;
        }
        System.out.println("Message embedded successfully in '" + outputImagePath + "'");

        // Extract
        String revealed = extractMessage(outputImagePath);
        if (revealed == null) {
            System.err.println("Extraction failed.");
            return;
        }
        System.out.println("Extracted Message: " + revealed);

        // Verify
        if (secretMessage.equals(revealed)) {
            System.out.println("VERIFICATION SUCCESS: Messages match!");
        } else {
            System.out.println("VERIFICATION FAILED: Messages do not match.");
        }
    }

    /**
     * Embed a message (UTF-8) into a PNG file using 1 LSB per R/G/B channel.
     * Returns true on success.
     */
    public static boolean embedMessage(String inputPath, String outputPath, String message) {
        try {
            File inFile = new File(inputPath);
            BufferedImage image = ImageIO.read(inFile);
            if (image == null) {
                System.err.println("ImageIO.read returned null — cannot read input image. Make sure it's a valid PNG.");
                return false;
            }

            // Prepare bytes: 4-byte length prefix (big-endian) + message bytes
            byte[] msgBytes = message.getBytes(StandardCharsets.UTF_8);
            byte[] lengthBytes = intToBytes(msgBytes.length);
            byte[] data = new byte[4 + msgBytes.length];
            System.arraycopy(lengthBytes, 0, data, 0, 4);
            System.arraycopy(msgBytes, 0, data, 4, msgBytes.length);

            int requiredBits = data.length * 8;
            int availableBits = image.getWidth() * image.getHeight() * 3; // 3 bits per pixel
            if (requiredBits > availableBits) {
                System.err.println("Error: Image does not have enough capacity.");
                System.err.println("Required bits: " + requiredBits + ", Available bits: " + availableBits);
                return false;
            }

            // Iterate and hide bits sequentially into R,G,B LSBs
            int byteIndex = 0;
            int bitIndexInByte = 0; // 0..7 (we will take bits from MSB to LSB)

            outer:
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int rgb = image.getRGB(x, y);
                    int a = (rgb >> 24) & 0xFF;
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;

                    // R channel
                    if (byteIndex < data.length) {
                        int bit = (data[byteIndex] >> (7 - bitIndexInByte)) & 1;
                        r = setLSB(r, bit);
                        bitIndexInByte++;
                        if (bitIndexInByte > 7) { bitIndexInByte = 0; byteIndex++; }
                    }

                    // G channel
                    if (byteIndex < data.length) {
                        int bit = (data[byteIndex] >> (7 - bitIndexInByte)) & 1;
                        g = setLSB(g, bit);
                        bitIndexInByte++;
                        if (bitIndexInByte > 7) { bitIndexInByte = 0; byteIndex++; }
                    }

                    // B channel
                    if (byteIndex < data.length) {
                        int bit = (data[byteIndex] >> (7 - bitIndexInByte)) & 1;
                        b = setLSB(b, bit);
                        bitIndexInByte++;
                        if (bitIndexInByte > 7) { bitIndexInByte = 0; byteIndex++; }
                    }

                    int newRgb = (a << 24) | (r << 16) | (g << 8) | b;
                    image.setRGB(x, y, newRgb);

                    if (byteIndex >= data.length) {
                        break outer; // finished embedding
                    }
                }
            }

            // Save result
            File outFile = new File(outputPath);
            ImageIO.write(image, "png", outFile);
            return true;

        } catch (IOException e) {
            System.err.println("Error processing image: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Extracts a hidden message from a PNG written by the embedMessage above.
     * Returns the extracted UTF-8 string, or null on error.
     */
    public static String extractMessage(String imagePath) {
        try {
            File inFile = new File(imagePath);
            BufferedImage image = ImageIO.read(inFile);
            if (image == null) {
                System.err.println("ImageIO.read returned null — cannot read image.");
                return null;
            }

            // Collect LSB bits from R,G,B in the same order as embedding
            List<Integer> bits = new ArrayList<>(image.getWidth() * image.getHeight() * 3);
            outer:
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int rgb = image.getRGB(x, y);
                    int r = (rgb >> 16) & 0xFF;
                    int g = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;
                    bits.add(getLSB(r));
                    bits.add(getLSB(g));
                    bits.add(getLSB(b));
                    // (we don't break early here because we need at least first 32 bits to know length)
                }
            }

            if (bits.size() < 32) {
                System.err.println("Not enough bits in image to contain length header.");
                return null;
            }

            // Read first 32 bits to form message length (big-endian)
            byte[] lengthBytes = new byte[4];
            for (int i = 0; i < 32; i++) {
                int bit = bits.get(i);
                int byteIndex = i / 8;
                int bitIndexInByte = 7 - (i % 8);
                if (bit == 1) {
                    lengthBytes[byteIndex] |= (1 << bitIndexInByte);
                }
            }
            int messageLength = bytesToInt(lengthBytes);
            if (messageLength < 0) {
                System.err.println("Invalid extracted message length: " + messageLength);
                return null;
            }

            int bitsNeeded = messageLength * 8;
            if (bits.size() < 32 + bitsNeeded) {
                System.err.println("Image does not contain full message. Needed bits: " + bitsNeeded + ", available after header: " + (bits.size() - 32));
                return null;
            }

            byte[] messageBytes = new byte[messageLength];
            for (int i = 0; i < bitsNeeded; i++) {
                int bit = bits.get(32 + i);
                int byteIndex = i / 8;
                int bitIndexInByte = 7 - (i % 8);
                if (bit == 1) {
                    messageBytes[byteIndex] |= (1 << bitIndexInByte);
                }
            }

            return new String(messageBytes, StandardCharsets.UTF_8);

        } catch (IOException e) {
            System.err.println("Error extracting message: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    // --- Helpers ---

    private static void createDummyImage(String path) {
        try {
            BufferedImage image = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
            // white background
            for (int y = 0; y < 100; y++) {
                for (int x = 0; x < 100; x++) {
                    image.setRGB(x, y, 0xFFFFFF);
                }
            }
            File out = new File(path);
            ImageIO.write(image, "png", out);
            System.out.println("Dummy input.png created: " + out.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to create dummy image: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static byte[] intToBytes(int value) {
        return new byte[] {
            (byte)(value >> 24),
            (byte)(value >> 16),
            (byte)(value >> 8),
            (byte)(value)
        };
    }

    private static int bytesToInt(byte[] b) {
        return ((b[0] & 0xFF) << 24) |
               ((b[1] & 0xFF) << 16) |
               ((b[2] & 0xFF) << 8) |
               (b[3] & 0xFF);
    }

    private static int setLSB(int value, int bit) {
        return (value & 0xFE) | (bit & 1);
    }

    private static int getLSB(int value) {
        return value & 1;
    }
}
