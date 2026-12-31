package util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * Generates, exports, and decodes QR codes for in-person tutoring attendance verification
 * using ZXing (Zebra Crossing).
 */
public class QRCodeUtil {

    private QRCodeUtil() {
    }

    public static BufferedImage generateQRCodeImage(String content, int width, int height) throws WriterException {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("QR content cannot be empty.");
        }
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 1);

        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix bitMatrix = writer.encode(content.trim(), BarcodeFormat.QR_CODE, width, height, hints);
        return MatrixToImageWriter.toBufferedImage(bitMatrix);
    }

    public static void saveQRCodePng(String content, Path outputPath, int size) throws WriterException, IOException {
        BufferedImage image = generateQRCodeImage(content, size, size);
        ImageIO.write(image, "PNG", outputPath.toFile());
    }

    public static String decodeQRCodeImage(File imageFile) throws IOException, NotFoundException {
        if (imageFile == null || !imageFile.exists()) {
            throw new IOException("QR image file does not exist.");
        }
        BufferedImage bufferedImage = ImageIO.read(imageFile);
        if (bufferedImage == null) {
            throw new IOException("Unsupported or corrupted image file.");
        }
        BinaryBitmap bitmap = new BinaryBitmap(
                new HybridBinarizer(new BufferedImageLuminanceSource(bufferedImage))
        );
        Result result = new MultiFormatReader().decode(bitmap);
        return result.getText();
    }
}
