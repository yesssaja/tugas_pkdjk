package com.p2pchat.model;

/**
 * Paket pesan terenkripsi End-to-End (Ciphertext, Nonce, MAC).
 */
public class Envelope {
    private final String ct;
    private final String nonce;
    private final String mac;

    public Envelope(String ct, String nonce, String mac) {
        this.ct = ct;
        this.nonce = nonce;
        this.mac = mac;
    }

    public String getCt() { return ct; }
    public String getNonce() { return nonce; }
    public String getMac() { return mac; }
}
