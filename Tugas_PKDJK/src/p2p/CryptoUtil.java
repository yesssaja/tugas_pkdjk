package p2p;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Diffie-Hellman (2048-bit MODP Group 14) + SHA-256 XOR Stream Cipher + MAC
 * untuk End-to-End Encryption (E2EE) antar peer.
 */
public class CryptoUtil {

    private static final BigInteger DH_PRIME = new BigInteger(
            "FFFFFFFFFFFFFFFFC90FDAA22168C234C4C6628B80DC1CD129024E088A67CC74"
                    + "020BBEA63B139B22514A08798E3404DDEF9519B3CD3A431B302B0A6DF25F1437"
                    + "4FE1356D6D51C245E485B576625E7EC6F44C42E9A637ED6B0BFF5CB6F406B7ED"
                    + "EE386BFB5A899FA5AE9F24117C4B1FE649286651ECE45B3DC2007CB8A163BF05"
                    + "98DA48361C55D39A69163FA8FD24CF5F83655D23DCA3AD961C62F356208552BB"
                    + "9ED529077096966D670C354E4ABC9804F1746C08CA18217C32905E462E36CE3B"
                    + "E39E772C180E86039B2783A2EC07A28FB5C55DF06F4C52C9DE2BCBF695581718"
                    + "3995497CEA956AE515D2261898FA051015728E5A8AACAA68FFFFFFFFFFFFFFFF",
            16
    );
    private static final BigInteger TWO = BigInteger.valueOf(2);
    private static final SecureRandom RANDOM = new SecureRandom();

    private BigInteger dhPriv = BigInteger.ONE;
    private String dhPub = "";
    private final Map<String, String> sharedKeyCache = new ConcurrentHashMap<>();

    public static class Envelope {
        public final String ct;
        public final String nonce;
        public final String mac;

        public Envelope(String ct, String nonce, String mac) {
            this.ct = ct;
            this.nonce = nonce;
            this.mac = mac;
        }
    }

    public void generateDHKeys() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        dhPriv = new BigInteger(1, bytes).or(BigInteger.ONE);
        dhPub = TWO.modPow(dhPriv, DH_PRIME).toString(16);
        sharedKeyCache.clear();
    }

    public String getPublicKeyHex() {
        return dhPub;
    }

    public String computeSharedKey(String peerPubHex) {
        if (peerPubHex == null || peerPubHex.isEmpty()) return "";
        return sharedKeyCache.computeIfAbsent(peerPubHex, hex -> {
            try {
                BigInteger peerPub = new BigInteger(hex, 16);
                return peerPub.modPow(dhPriv, DH_PRIME).toString(16);
            } catch (NumberFormatException e) {
                return "";
            }
        });
    }

    public static byte[] sha256Bytes(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    public static String sha256Hex(String input) {
        return bytesToHex(sha256Bytes(input));
    }

    public static String randomNonce() {
        byte[] bytes = new byte[12];
        RANDOM.nextBytes(bytes);
        return bytesToHex(bytes);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    private static byte[] xorStream(byte[] input, String key, String nonce) {
        byte[] out = new byte[input.length];
        byte[] block = new byte[0];
        for (int i = 0; i < input.length; i++) {
            if (i % 32 == 0) block = sha256Bytes(key + ":" + nonce + ":" + (i >> 5));
            out[i] = (byte) (input[i] ^ block[i % 32]);
        }
        return out;
    }

    public static Envelope encryptText(String plain, String key) {
        String nonce = randomNonce();
        byte[] plainBytes = plain.getBytes(StandardCharsets.UTF_8);
        byte[] cipherBytes = xorStream(plainBytes, key, nonce);
        String ct = Base64.getEncoder().encodeToString(cipherBytes);
        String mac = sha256Hex(key + ":MAC:" + nonce + ":" + ct).substring(0, 24);
        return new Envelope(ct, nonce, mac);
    }

    public static String decryptText(String ct, String nonce, String mac, String key) {
        if (ct == null || nonce == null || mac == null || key == null || key.isEmpty()) return null;
        String expectedMac = sha256Hex(key + ":MAC:" + nonce + ":" + ct).substring(0, 24);
        if (!MessageDigest.isEqual(
                mac.getBytes(StandardCharsets.UTF_8),
                expectedMac.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            byte[] cipherBytes = Base64.getDecoder().decode(ct);
            byte[] plainBytes = xorStream(cipherBytes, key, nonce);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
