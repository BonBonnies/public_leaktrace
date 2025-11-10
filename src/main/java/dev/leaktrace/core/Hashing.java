package dev.leaktrace.core;

import java.security.MessageDigest;
import java.util.HexFormat;

public final class Hashing {
    public static String sha256Hex(byte[] data) {
        try {
            var md = MessageDigest.getInstance("SHA-256");
            return "sha256:" + HexFormat.of().formatHex(md.digest(data));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
