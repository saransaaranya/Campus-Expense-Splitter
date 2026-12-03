package splitter.storage;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class PinLock {

    private static final int ROUNDS = 20000;

    private File file;

    public PinLock(File folder) {
        this.file = new File(folder, "lock.dat");
    }

    public boolean isSet() {
        return file.exists();
    }

    public File getFile() {
        return file;
    }

    public static void checkFormat(String pin) {
        if (pin == null || !pin.matches("\\d{4,8}")) {
            throw new IllegalArgumentException("The PIN must be 4 to 8 digits.");
        }
    }

    public void set(String pin) throws IOException {
        checkFormat(pin);
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String text = hex(salt) + ":" + hex(hash(pin, salt));
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    public void clear() throws IOException {
        Files.deleteIfExists(file.toPath());
    }

    public boolean check(String pin) {
        try {
            String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
            String[] parts = text.split(":");
            byte[] salt = unhex(parts[0]);
            return MessageDigest.isEqual(hash(pin, salt), unhex(parts[1]));
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] hash(String pin, byte[] salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = pin.getBytes(StandardCharsets.UTF_8);
            for (int i = 0; i < ROUNDS; i++) {
                md.reset();
                md.update(salt);
                md.update(out);
                out = md.digest();
            }
            return out;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static byte[] unhex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
