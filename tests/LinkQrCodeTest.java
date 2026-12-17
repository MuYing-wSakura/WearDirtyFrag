package cc.star0.wear.dirtyfrag;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;

import java.util.Arrays;

public final class LinkQrCodeTest {
    private static final String[] URLS = {
            "https://github.com/Star-ZER0/WearDirtyFrag",
            "https://star0.cc",
            "https://github.com/Hanhanawa",
    };
    private static final int[][] SCREENS = {
            {192, 192}, {193, 193}, {240, 240}, {320, 320}, {321, 321},
            {384, 384}, {454, 454}, {455, 455}, {466, 466},
            {320, 454}, {454, 320},
    };

    public static void main(String[] args) throws Exception {
        int decoded = 0;
        for (String url : URLS) {
            BitMatrix matrix = LinkQrCode.encode(url);
            for (int[] screen : SCREENS) {
                for (boolean round : new boolean[]{true, false}) {
                    verify(url, matrix, screen[0], screen[1], round);
                    decoded++;
                }
            }
        }
        System.out.println("LinkQrCodeTest: " + decoded
                + " rendered QR codes decoded; all edge clearances >= 2 modules");
    }

    private static void verify(String url, BitMatrix matrix, int width, int height,
            boolean round) throws Exception {
        LinkQrCode.Layout layout = LinkQrCode.layout(width, height, matrix.getWidth(), round);
        int side = matrix.getWidth() * layout.unit;
        double clearance;
        if (round) {
            clearance = Double.POSITIVE_INFINITY;
            for (int x : new int[]{layout.left, layout.left + side}) {
                for (int y : new int[]{layout.top, layout.top + side}) {
                    clearance = Math.min(clearance, Math.min(width, height) / 2.0
                            - Math.hypot(x - width / 2.0, y - height / 2.0));
                }
            }
        } else {
            clearance = Math.min(Math.min(layout.left, layout.top),
                    Math.min(width - layout.left - side, height - layout.top - side));
        }
        if (layout.unit < 1 || clearance < 2 * layout.unit) {
            throw new AssertionError("QR code crosses the two-module safe boundary");
        }

        int[] pixels = new int[width * height];
        Arrays.fill(pixels, 0xffffffff);
        if (round) {
            // Model the black area outside the physical circular display.
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (Math.hypot(x + 0.5 - width / 2.0, y + 0.5 - height / 2.0)
                            > Math.min(width, height) / 2.0) {
                        pixels[y * width + x] = 0xff000000;
                    }
                }
            }
        }
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                if (!matrix.get(x, y)) continue;
                int left = layout.left + x * layout.unit;
                int top = layout.top + y * layout.unit;
                for (int row = top; row < top + layout.unit; row++) {
                    Arrays.fill(pixels, row * width + left,
                            row * width + left + layout.unit, 0xff000000);
                }
            }
        }
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(
                new RGBLuminanceSource(width, height, pixels)));
        String decodedUrl;
        try {
            decodedUrl = new MultiFormatReader().decode(bitmap).getText();
        } catch (Exception e) {
            throw new AssertionError(url + " on " + width + "x" + height
                    + (round ? " round" : " square"), e);
        }
        if (!url.equals(decodedUrl)) {
            throw new AssertionError("QR code did not decode to the original URL");
        }
    }
}
