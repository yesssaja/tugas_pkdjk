package com.p2pchat.service;

import javax.sound.sampled.*;
import java.util.Base64;
import java.util.function.Consumer;

/**
 * Layanan Voice Chat (VChat) real-time menggunakan javax.sound.sampled (murni JDK).
 * Menangkap audio mikrofon (TargetDataLine) dalam potongan ~100ms dan memutar audio peer (SourceDataLine).
 */
public class VoiceChatService {

    // 8000 Hz, 16-bit, Mono, Signed, Little-Endian (~16 KB/detik)
    private static final AudioFormat AUDIO_FORMAT = new AudioFormat(8000.0f, 16, 1, true, false);
    private static final int CHUNK_BYTES = 1600; // 100 ms audio

    private volatile boolean capturing = false;
    private volatile boolean playbackOpen = false;
    private TargetDataLine micLine;
    private SourceDataLine speakerLine;
    private Thread captureThread;

    public boolean isCapturing() {
        return capturing;
    }

    public synchronized void startCapture(Consumer<String> onChunkBase64, Consumer<String> onError) {
        if (capturing) return;
        try {
            DataLine.Info micInfo = new DataLine.Info(TargetDataLine.class, AUDIO_FORMAT);
            if (!AudioSystem.isLineSupported(micInfo)) {
                if (onError != null) onError.accept("Mikrofon tidak terdeteksi pada perangkat ini.");
                return;
            }
            micLine = (TargetDataLine) AudioSystem.getLine(micInfo);
            micLine.open(AUDIO_FORMAT, CHUNK_BYTES * 4);
            micLine.start();
            ensureSpeakerOpen();

            capturing = true;
            captureThread = new Thread(() -> {
                byte[] buffer = new byte[CHUNK_BYTES];
                while (capturing && micLine != null && micLine.isOpen()) {
                    int read = micLine.read(buffer, 0, buffer.length);
                    if (read > 0 && onChunkBase64 != null) {
                        byte[] frame = (read == buffer.length) ? buffer : java.util.Arrays.copyOf(buffer, read);
                        onChunkBase64.accept(Base64.getEncoder().encodeToString(frame));
                    }
                }
            }, "ZYNC-VoiceCapture");
            captureThread.setDaemon(true);
            captureThread.start();
        } catch (LineUnavailableException | SecurityException ex) {
            stopCapture();
            if (onError != null) onError.accept("Gagal membuka mikrofon: " + ex.getMessage());
        }
    }

    public synchronized void stopCapture() {
        capturing = false;
        if (micLine != null) {
            try {
                micLine.stop();
                micLine.close();
            } catch (Exception ignored) {}
            micLine = null;
        }
    }

    public void playIncomingChunk(String base64Pcm) {
        if (base64Pcm == null || base64Pcm.isEmpty()) return;
        try {
            ensureSpeakerOpen();
            if (speakerLine != null && speakerLine.isOpen()) {
                byte[] pcm = Base64.getDecoder().decode(base64Pcm);
                speakerLine.write(pcm, 0, pcm.length);
            }
        } catch (Exception ignored) {}
    }

    private synchronized void ensureSpeakerOpen() {
        if (playbackOpen && speakerLine != null && speakerLine.isOpen()) return;
        try {
            DataLine.Info spkInfo = new DataLine.Info(SourceDataLine.class, AUDIO_FORMAT);
            if (!AudioSystem.isLineSupported(spkInfo)) return;
            speakerLine = (SourceDataLine) AudioSystem.getLine(spkInfo);
            speakerLine.open(AUDIO_FORMAT, CHUNK_BYTES * 4);
            speakerLine.start();
            playbackOpen = true;
        } catch (LineUnavailableException ignored) {}
    }

    public synchronized void stopAll() {
        stopCapture();
        playbackOpen = false;
        if (speakerLine != null) {
            try {
                speakerLine.drain();
                speakerLine.stop();
                speakerLine.close();
            } catch (Exception ignored) {}
            speakerLine = null;
        }
    }
}
