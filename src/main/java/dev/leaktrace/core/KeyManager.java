package dev.leaktrace.core;

import dev.leaktrace.config.LeaktraceProperties;
import org.springframework.stereotype.Component;

import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.util.Base64;

@Component
public final class KeyManager {

    private final Path dir;
    private final Path priv;
    private final Path pub;

    private volatile KeyPair pair;

    public KeyManager(LeaktraceProperties props) {
        this.dir = Path.of(props.getKeysDir());
        this.priv = dir.resolve("ed25519.pk");
        this.pub  = dir.resolve("ed25519.pub");
    }

    public synchronized KeyPair loadOrCreate() {
        if (pair != null) {
            return pair;
        }
        try {
            Files.createDirectories(dir);

            boolean hasPriv = Files.exists(priv);
            boolean hasPub  = Files.exists(pub);

            if (hasPriv != hasPub) {
                throw new IllegalStateException("Key files inconsistent: " + priv + " / " + pub);
            }

            if (hasPriv) {
                var kf = KeyFactory.getInstance("Ed25519");
                var privBytes = Base64.getDecoder().decode(Files.readString(priv));
                var pubBytes  = Base64.getDecoder().decode(Files.readString(pub));

                var privateKey = kf.generatePrivate(new java.security.spec.PKCS8EncodedKeySpec(privBytes));
                var publicKey  = kf.generatePublic(new java.security.spec.X509EncodedKeySpec(pubBytes));

                pair = new KeyPair(publicKey, privateKey);
                return pair;
            }

            // generate
            var kpg = KeyPairGenerator.getInstance("Ed25519");
            var kp = kpg.generateKeyPair();

            Files.writeString(
                    priv,
                    Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded()),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
            try {
                var perms = PosixFilePermissions.fromString("rw-------");
                Files.setPosixFilePermissions(priv, perms);
            } catch (UnsupportedOperationException ignored) {}

            Files.writeString(
                    pub,
                    Base64.getEncoder().encodeToString(kp.getPublic().getEncoded()),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );

            pair = kp;
            return kp;
        } catch (Exception e) {
            throw new RuntimeException("Key init failed", e);
        }
    }

    public String publicKeyBase64() {
        if (pair == null) loadOrCreate();
        return Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
    }
}