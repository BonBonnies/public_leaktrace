package dev.leaktrace.core;

import org.springframework.stereotype.Component;

import java.security.KeyPair;
import java.security.Signature;
import java.util.Base64;

@Component
public final class SignatureService {

    private final KeyManager keyManager;

    public SignatureService(KeyManager keyManager) {
        this.keyManager = keyManager;
    }

    public String signBase64(byte[] message) {
        try {
            KeyPair kp = keyManager.loadOrCreate();
            Signature s = Signature.getInstance("Ed25519");
            s.initSign(kp.getPrivate());
            s.update(message);
            return Base64.getEncoder().encodeToString(s.sign());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public boolean verify(byte[] message, String base64Sig) {
        try {
            KeyPair kp = keyManager.loadOrCreate();
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(kp.getPublic());
            s.update(message);
            return s.verify(Base64.getDecoder().decode(base64Sig));
        } catch (Exception e) {
            return false;
        }
    }
}