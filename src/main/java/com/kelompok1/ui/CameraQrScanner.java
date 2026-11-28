package com.kelompok1.ui;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import org.bytedeco.javacpp.Loader;
import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_videoio.VideoCapture;

import javax.swing.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Captures frames from the default webcam using Bytedeco OpenCV and decodes QR codes with ZXing.
 * All UI callbacks are dispatched on the Swing Event Dispatch Thread.
 */
public class CameraQrScanner {

    private static volatile boolean openCvLoaded = false;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread captureThread;
    private String lastDecodedText = null;
    private long lastDecodedAtMs = 0L;

    private static final long SAME_CODE_COOLDOWN_MS = 3000L;
    private static final long ANY_CODE_COOLDOWN_MS = 1200L;

    public static synchronized void ensureOpenCvLoaded() {
        if (!openCvLoaded) {
            Loader.load(org.bytedeco.opencv.opencv_java.class);
            openCvLoaded = true;
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    public void start(
            Consumer<BufferedImage> onFrame,
            Consumer<String> onQrDecoded,
            Consumer<String> onError
    ) {
        if (running.getAndSet(true)) {
            return;
        }

        captureThread = new Thread(() -> {
            VideoCapture capture = null;
            try {
                ensureOpenCvLoaded();
                capture = new VideoCapture(0);
                if (!capture.isOpened()) {
                    running.set(false);
                    SwingUtilities.invokeLater(() ->
                            onError.accept("Kamera tidak ditemukan atau sedang digunakan aplikasi lain."));
                    return;
                }

                MultiFormatReader reader = new MultiFormatReader();
                Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
                hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));
                hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
                reader.setHints(hints);

                Mat rawFrame = new Mat();
                Mat displayFrame = new Mat();
                long lastDecodeAttemptMs = 0L;

                while (running.get()) {
                    if (!capture.read(rawFrame) || rawFrame.empty()) {
                        Thread.sleep(30);
                        continue;
                    }

                    // Mirror horizontally for natural webcam preview, while decoding the raw frame
                    opencv_core.flip(rawFrame, displayFrame, 1);
                    BufferedImage previewImg = matToBufferedImage(displayFrame);
                    if (previewImg != null) {
                        SwingUtilities.invokeLater(() -> onFrame.accept(previewImg));
                    }

                    long now = System.currentTimeMillis();
                    if (now - lastDecodeAttemptMs >= 120L) {
                        lastDecodeAttemptMs = now;
                        BufferedImage decodeImg = matToBufferedImage(rawFrame);
                        if (decodeImg != null) {
                            String decoded = tryDecodeQr(reader, decodeImg);
                            if (decoded != null && !decoded.isBlank()) {
                                String trimmed = decoded.trim();
                                boolean sameCodeCooling = trimmed.equals(lastDecodedText)
                                        && (now - lastDecodedAtMs) < SAME_CODE_COOLDOWN_MS;
                                boolean anyCodeCooling = (now - lastDecodedAtMs) < ANY_CODE_COOLDOWN_MS;
                                if (!sameCodeCooling && !anyCodeCooling) {
                                    lastDecodedText = trimmed;
                                    lastDecodedAtMs = now;
                                    SwingUtilities.invokeLater(() -> onQrDecoded.accept(trimmed));
                                }
                            }
                        }
                    }

                    Thread.sleep(25);
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } catch (Throwable ex) {
                if (running.get()) {
                    SwingUtilities.invokeLater(() ->
                            onError.accept("Gagal membuka kamera: " + ex.getMessage()));
                }
            } finally {
                running.set(false);
                if (capture != null && capture.isOpened()) {
                    capture.release();
                }
                if (capture != null) {
                    capture.close();
                }
            }
        }, "camera-qr-scanner");

        captureThread.setDaemon(true);
        captureThread.start();
    }

    public void stop() {
        running.set(false);
        if (captureThread != null) {
            captureThread.interrupt();
            captureThread = null;
        }
        lastDecodedText = null;
        lastDecodedAtMs = 0L;
    }

    private static String tryDecodeQr(MultiFormatReader reader, BufferedImage image) {
        try {
            LuminanceSource source = new BufferedImageLuminanceSource(image);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result result = reader.decodeWithState(bitmap);
            return result != null ? result.getText() : null;
        } catch (NotFoundException e) {
            return null;
        } finally {
            reader.reset();
        }
    }

    private static BufferedImage matToBufferedImage(Mat mat) {
        if (mat == null || mat.empty()) {
            return null;
        }
        int channels = mat.channels();
        int type = channels > 1 ? BufferedImage.TYPE_3BYTE_BGR : BufferedImage.TYPE_BYTE_GRAY;
        int bufferSize = channels * mat.cols() * mat.rows();
        byte[] bytes = new byte[bufferSize];
        mat.data().get(bytes);
        BufferedImage image = new BufferedImage(mat.cols(), mat.rows(), type);
        byte[] targetPixels = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
        System.arraycopy(bytes, 0, targetPixels, 0, bytes.length);
        return image;
    }
}
