package com.p2pchat.service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Layanan pengambilan gambar dan video streaming dari Webcam Windows
 * menggunakan Windows Media Foundation (WinCamHelper.cs dikompilasi ke exe cache via csc.exe),
 * serta opsi tangkap layar (Robot) untuk fitur Bagikan Layar.
 */
public class CameraService {

    private static final Object COMPILE_LOCK = new Object();
    private static volatile String lastError = "";
    private static volatile String lastDeviceName = "";

    public static String getLastError() {
        return lastError;
    }

    public static String getLastDeviceName() {
        return lastDeviceName;
    }

    /**
     * Stream frame JPEG berkelanjutan dari proses WinCamHelper (--stream) tanpa respawn per frame.
     */
    public static class WebcamStream implements AutoCloseable {
        private final Process process;
        private final DataInputStream stdoutData;
        private final OutputStream stdinStream;
        private volatile boolean closed = false;
        private volatile String deviceName = "";
        private volatile String streamError = "";

        private WebcamStream(Process process) {
            this.process = process;
            this.stdoutData = new DataInputStream(new BufferedInputStream(process.getInputStream(), 65536));
            this.stdinStream = process.getOutputStream();

            Thread errThread = new Thread(() -> {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String trimmed = line.trim();
                        if (trimmed.isEmpty()) continue;
                        if (trimmed.startsWith("DEVICE:")) {
                            deviceName = trimmed.substring("DEVICE:".length()).trim();
                            lastDeviceName = deviceName;
                        } else {
                            streamError = trimmed;
                            lastError = trimmed;
                        }
                    }
                } catch (IOException ignored) {}
            }, "ZYNC-CamErrDrain");
            errThread.setDaemon(true);
            errThread.start();
        }

        public String getDeviceName() {
            return deviceName;
        }

        public String getLastError() {
            return streamError;
        }

        public boolean isAlive() {
            return !closed && process.isAlive();
        }

        /**
         * Membaca 1 frame JPEG berikutnya (4-byte big-endian length + JPEG bytes).
         * Mengembalikan null jika stream berakhir / ditutup.
         */
        public byte[] readNextJpegFrame() throws IOException {
            if (closed) return null;
            try {
                int len = stdoutData.readInt();
                if (len <= 0 || len > 2_000_000) {
                    throw new IOException("Ukuran frame tidak valid: " + len);
                }
                byte[] buf = new byte[len];
                stdoutData.readFully(buf);
                return buf;
            } catch (EOFException e) {
                return null;
            }
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            try { stdinStream.close(); } catch (IOException ignored) {}
            try { stdoutData.close(); } catch (IOException ignored) {}
            try {
                if (!process.waitFor(300, TimeUnit.MILLISECONDS)) {
                    process.destroyForcibly();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
            } catch (Exception ignored) {
                process.destroyForcibly();
            }
        }
    }

    private static String loadHelperSource() throws IOException {
        try (InputStream is = CameraService.class.getClassLoader().getResourceAsStream("WinCamHelper.cs")) {
            if (is != null) {
                return new String(readAllBytes(is), StandardCharsets.UTF_8);
            }
        }
        File[] fallbacks = new File[] {
                new File("src/main/resources/WinCamHelper.cs"),
                new File("Tugas_PKDJK/src/main/resources/WinCamHelper.cs")
        };
        for (File f : fallbacks) {
            if (f.isFile()) {
                return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            }
        }
        throw new FileNotFoundException("WinCamHelper.cs tidak ditemukan di classpath atau src/main/resources.");
    }

    private static byte[] readAllBytes(InputStream is) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) != -1) {
            baos.write(buf, 0, n);
        }
        return baos.toByteArray();
    }

    private static String shortSha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6 && i < digest.length; i++) {
                sb.append(String.format("%02x", digest[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }

    private static String findCscExecutable() {
        String[] candidates = new String[] {
                "C:\\Windows\\Microsoft.NET\\Framework64\\v4.0.30319\\csc.exe",
                "C:\\Windows\\Microsoft.NET\\Framework\\v4.0.30319\\csc.exe",
                "csc.exe"
        };
        for (String path : candidates) {
            if ("csc.exe".equals(path) || new File(path).isFile()) {
                return path;
            }
        }
        return "csc.exe";
    }

    /**
     * Memastikan WinCamHelper.exe sudah dikompilasi dan di-cache di folder %TEMP%.
     */
    public static File ensureHelperExe() throws IOException {
        synchronized (COMPILE_LOCK) {
            String source = loadHelperSource();
            String hash = shortSha256(source);
            File tempDir = new File(System.getProperty("java.io.tmpdir"));
            File exeFile = new File(tempDir, "zync_wincam_" + hash + ".exe");
            if (exeFile.isFile() && exeFile.length() > 0) {
                return exeFile;
            }

            File csFile = File.createTempFile("zync_wincam_", ".cs", tempDir);
            try {
                Files.write(csFile.toPath(), source.getBytes(StandardCharsets.UTF_8));
                String csc = findCscExecutable();
                ProcessBuilder pb = new ProcessBuilder(
                        csc,
                        "/nologo",
                        "/optimize+",
                        "/target:exe",
                        "/reference:System.Drawing.dll",
                        "/out:" + exeFile.getAbsolutePath(),
                        csFile.getAbsolutePath()
                );
                pb.redirectErrorStream(true);
                Process p = pb.start();
                String output = new String(readAllBytes(p.getInputStream()), StandardCharsets.UTF_8).trim();
                boolean finished;
                try {
                    finished = p.waitFor(20, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    p.destroyForcibly();
                    throw new IOException("Kompilasi helper kamera terinterupsi.");
                }
                if (!finished) {
                    p.destroyForcibly();
                    throw new IOException("Kompilasi WinCamHelper timeout.");
                }
                if (p.exitValue() != 0 || !exeFile.isFile() || exeFile.length() == 0) {
                    try { Files.deleteIfExists(exeFile.toPath()); } catch (Exception ignored) {}
                    String msg = "Gagal kompilasi WinCamHelper (csc exit=" + p.exitValue() + "): " + output;
                    lastError = msg;
                    throw new IOException(msg);
                }
                return exeFile;
            } finally {
                try { Files.deleteIfExists(csFile.toPath()); } catch (Exception ignored) {}
            }
        }
    }

    /**
     * Membuka stream video webcam persisten untuk Video Call (VC).
     */
    public static WebcamStream openWebcamStream(int width, int fps, int quality) throws IOException {
        lastError = "";
        File exe = ensureHelperExe();
        ProcessBuilder pb = new ProcessBuilder(
                exe.getAbsolutePath(),
                "--stream",
                "--width", String.valueOf(width),
                "--fps", String.valueOf(fps),
                "--quality", String.valueOf(quality)
        );
        Process p = pb.start();
        return new WebcamStream(p);
    }

    /**
     * Mengambil 1 frame dari Webcam Windows. Mengembalikan null jika webcam gagal / tidak tersedia.
     */
    public static BufferedImage captureWebcamFrame() {
        lastError = "";
        File tmpJpg = null;
        try {
            File exe = ensureHelperExe();
            tmpJpg = File.createTempFile("zync_cam_", ".jpg");
            Files.deleteIfExists(tmpJpg.toPath());

            ProcessBuilder pb = new ProcessBuilder(
                    exe.getAbsolutePath(),
                    "--once", tmpJpg.getAbsolutePath(),
                    "--width", "640",
                    "--quality", "85"
            );
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String errOut = new String(readAllBytes(p.getInputStream()), StandardCharsets.UTF_8).trim();
            boolean finished = p.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                lastError = "Timeout saat mengakses webcam.";
                return null;
            }

            if (!errOut.isEmpty()) {
                String[] lines = errOut.split("\\r?\\n");
                for (String line : lines) {
                    String t = line.trim();
                    if (t.startsWith("DEVICE:")) {
                        lastDeviceName = t.substring("DEVICE:".length()).trim();
                    } else if (!t.isEmpty()) {
                        lastError = t;
                    }
                }
            }

            if (p.exitValue() == 0 && tmpJpg.isFile() && tmpJpg.length() > 100) {
                BufferedImage img = ImageIO.read(tmpJpg);
                if (img != null) {
                    lastError = "";
                    return img;
                }
            }
            if (lastError.isEmpty()) {
                lastError = "Webcam tidak menghasilkan gambar (exit=" + p.exitValue() + ").";
            }
        } catch (Exception e) {
            lastError = e.getMessage() != null ? e.getMessage() : "Gagal mengakses webcam.";
        } finally {
            if (tmpJpg != null) {
                try { Files.deleteIfExists(tmpJpg.toPath()); } catch (Exception ignored) {}
            }
        }
        return null;
    }

    /**
     * Tangkap area layar (tengah layar) untuk fitur Bagikan Layar / fallback foto.
     */
    public static BufferedImage captureScreenFrame() {
        try {
            Robot robot = new Robot();
            Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
            int w = Math.min(640, scr.width);
            int h = Math.min(400, scr.height);
            int x = (scr.width - w) / 2;
            int y = (scr.height - h) / 2;
            return robot.createScreenCapture(new Rectangle(x, y, w, h));
        } catch (Exception e) {
            BufferedImage blank = new BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = blank.createGraphics();
            g2.setColor(new Color(0x2B, 0x22, 0x28));
            g2.fillRect(0, 0, 320, 200);
            g2.setColor(Color.WHITE);
            g2.drawString("Layar / Kamera tidak tersedia", 70, 105);
            g2.dispose();
            return blank;
        }
    }

    /**
     * Mengambil frame: coba Webcam dulu jika useWebcam=true, lalu fallback ke layar jika gagal.
     */
    public static BufferedImage captureBestFrame(boolean useWebcam) {
        if (useWebcam) {
            BufferedImage cam = captureWebcamFrame();
            if (cam != null) return cam;
        }
        return captureScreenFrame();
    }

    public static BufferedImage scaleToWidth(BufferedImage src, int maxW) {
        if (src == null || src.getWidth() <= maxW) return src;
        int newH = Math.max(1, (int) Math.round((double) src.getHeight() * maxW / src.getWidth()));
        BufferedImage dst = new BufferedImage(maxW, newH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = dst.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, maxW, newH, null);
        g2.dispose();
        return dst;
    }

    public static byte[] toJpegBytes(BufferedImage img) {
        try {
            BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = rgb.createGraphics();
            g2.drawImage(img, 0, 0, null);
            g2.dispose();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", baos);
            return baos.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    public static String toJpegBase64(BufferedImage img, int maxW) {
        BufferedImage scaled = scaleToWidth(img, maxW);
        byte[] bytes = toJpegBytes(scaled);
        return bytes.length == 0 ? "" : Base64.getEncoder().encodeToString(bytes);
    }
}
