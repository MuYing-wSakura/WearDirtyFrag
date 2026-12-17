package cc.star0.wear.dirtyfrag;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.EnumMap;
import java.util.Map;

final class LinkQrCode {
    private static final int EDGE_MODULES = 2;

    private LinkQrCode() {}

    static BitMatrix encode(String url) throws WriterException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, 0);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.Q);
        return new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 0, 0, hints);
    }

    static Layout layout(int width, int height, int modules, boolean round) {
        // The farthest corner is N * unit / sqrt(2) from the circle's center.
        // Reserve two more units between that corner and the screen edge.
        double unitsAcross = (round ? Math.sqrt(2) * modules : modules) + 2 * EDGE_MODULES;
        int unit = (int) (Math.min(width, height) / unitsAcross);
        while (unit > 0) {
            int side = modules * unit;
            int left = (width - side) / 2;
            int top = (height - side) / 2;
            double clearance;
            if (round) {
                double x = Math.max(width / 2.0 - left, left + side - width / 2.0);
                double y = Math.max(height / 2.0 - top, top + side - height / 2.0);
                clearance = Math.min(width, height) / 2.0 - Math.hypot(x, y);
            } else {
                clearance = Math.min(Math.min(left, top),
                        Math.min(width - left - side, height - top - side));
            }
            // Integer pixel alignment can shift the center by half a pixel.
            if (clearance >= EDGE_MODULES * unit) return new Layout(left, top, unit);
            unit--;
        }
        throw new IllegalArgumentException("Screen is too small for the QR code");
    }

    static final class Layout {
        final int left;
        final int top;
        final int unit;

        Layout(int left, int top, int unit) {
            this.left = left;
            this.top = top;
            this.unit = unit;
        }
    }
}
