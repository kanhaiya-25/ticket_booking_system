package com.ticketbooking.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

@Service
public class QrCodeService {

    private static final Logger logger = LoggerFactory.getLogger(QrCodeService.class);
    private static final int QR_SIZE = 300;

    /**
     * Generate a QR code as a Base64-encoded PNG image.
     * Only encodes the booking reference — no sensitive data.
     */
    public String generateQrCodeBase64(String bookingReference) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(bookingReference, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);

            String base64 = Base64.getEncoder().encodeToString(outputStream.toByteArray());
            logger.debug("Generated QR code for booking reference: {}", bookingReference);
            return "data:image/png;base64," + base64;
        } catch (WriterException | java.io.IOException e) {
            logger.error("Failed to generate QR code for reference: {}", bookingReference, e);
            return null;
        }
    }
}
