package com.nibl.bot.plugins.admin;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Salted password hashes for bot admins, stored as
 * {@code pbkdf2-sha256$iterations$salt$hash}. Rows written by older versions
 * hold an unsalted MD5; those can still be verified, but are never created.
 */
final class PasswordHasher {

    private static final String PREFIX = "pbkdf2-sha256";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return String.join("$", PREFIX, String.valueOf(ITERATIONS), encoder.encodeToString(salt),
                encoder.encodeToString(pbkdf2(password, salt, ITERATIONS)));
    }

    static boolean verify(String password, String stored) {
        if (isLegacy(stored)) {
            return MessageDigest.isEqual(ascii(md5Hex(password)), ascii(stored.toLowerCase(Locale.ROOT)));
        }
        String[] parts = stored.split("\\$");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return false;
        }
        try {
            Base64.Decoder decoder = Base64.getDecoder();
            byte[] actual = pbkdf2(password, decoder.decode(parts[2]), Integer.parseInt(parts[1]));
            return MessageDigest.isEqual(actual, decoder.decode(parts[3]));
        } catch (IllegalArgumentException e) {
            return false; // damaged row: refuse the login
        }
    }

    /** True for the unsalted MD5 hashes of older versions. */
    static boolean isLegacy(String stored) {
        return stored.matches("[0-9a-fA-F]{32}");
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String md5Hex(String password) {
        try {
            byte[] digest = MessageDigest.getInstance("MD5").digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("MD5 is not available", e);
        }
    }

    private static byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.US_ASCII);
    }
}
