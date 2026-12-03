package com.p2pchat.service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Layanan pengambilan gambar dari Webcam Windows (via avicap32.dll + PowerShell)
 * dengan fallback otomatis ke tangkap layar (Robot) jika webcam tidak tersedia / sedang dipakai.
 */
public class CameraService {

    private static final String PS_WEBCAM_SCRIPT =
            "$outPath = $args[0];"
            + "Add-Type -AssemblyName System.Drawing;"
            + "Add-Type -TypeDefinition @'\n"
            + "using System;\n"
            + "using System.Runtime.InteropServices;\n"
            + "public class WinCam {\n"
            + "  [DllImport(\"avicap32.dll\")] public static extern IntPtr capCreateCaptureWindowA(string name, int style, int x, int y, int w, int h, IntPtr parent, int id);\n"
            + "  [DllImport(\"user32.dll\")] public static extern IntPtr SendMessage(IntPtr hWnd, int msg, int wParam, int lParam);\n"
            + "  [DllImport(\"user32.dll\", CharSet=CharSet.Ansi)] public static extern IntPtr SendMessage(IntPtr hWnd, int msg, int wParam, string lParam);\n"
            + "  [DllImport(\"user32.dll\")] public static extern bool DestroyWindow(IntPtr hWnd);\n"
            + "  public static bool Grab(string bmpPath) {\n"
            + "    IntPtr h = capCreateCaptureWindowA(\"zync\", 0, 0, 0, 320, 240, IntPtr.Zero, 0);\n"
            + "    if (h == IntPtr.Zero) return false;\n"
            + "    try {\n"
            + "      if (SendMessage(h, 0x40A, 0, 0) == IntPtr.Zero) return false;\n"
            + "      System.Threading.Thread.Sleep(250);\n"
            + "      SendMessage(h, 0x43C, 0, 0);\n"
            + "      SendMessage(h, 0x419, 0, bmpPath);\n"
            + "      SendMessage(h, 0x40B, 0, 0);\n"
            + "      return System.IO.File.Exists(bmpPath);\n"
            + "    } finally { DestroyWindow(h); }\n"
            + "  }\n"
            + "}\n"
            + "'@;"
            + "$ok = [WinCam]::Grab($outPath);"
            + "if ($ok) { exit 0 } else { exit 1 }";

    /**
     * Mengambil 1 frame dari Webcam Windows. Mengembalikan null jika webcam gagal / sedang dipakai.
     */
    public static BufferedImage captureWebcamFrame() {
        File tmpBmp = null;
        try {
            tmpBmp = File.createTempFile("zync_cam_", ".bmp");
            tmpBmp.delete();

            ProcessBuilder pb = new ProcessBuilder(
                    "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                    "-Command", PS_WEBCAM_SCRIPT, tmpBmp.getAbsolutePath()
            );
            pb.redirectErrorStream(true);
            Process p = pb.start();
            boolean finished = p.waitFor(4, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                return null;
            }
            if (p.exitValue() == 0 && tmpBmp.exists() && tmpBmp.length() > 100) {
                return ImageIO.read(tmpBmp);
            }
        } catch (Exception ignored) {
        } finally {
            if (tmpBmp != null && tmpBmp.exists()) {
                try { Files.deleteIfExists(tmpBmp.toPath()); } catch (Exception ignored) {}
            }
        }
        return null;
    }

    /**
     * Fallback: tangkap area layar (tengah layar) untuk simulasi kamera / screen-share VC.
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
            g2.drawString("Kamera tidak tersedia", 90, 105);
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
