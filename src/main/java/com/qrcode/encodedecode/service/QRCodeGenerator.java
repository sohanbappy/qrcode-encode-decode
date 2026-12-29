package com.qrcode.encodedecode.service;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.qrcode.encodedecode.dto.QRCodeBuilderInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

@Service
public class QRCodeGenerator {

    @Value("${file.path}")
    String filePath;//Read OR Write location

    int width = 350;
    int height = 350;

    public String writeQRCode(QRCodeBuilderInfo requestBody) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("yy_MM_dd_HH_mm_ss");
        Date date = new Date();
        String name = requestBody.getName();
        boolean hasWeb = requestBody.getWeb() != null && !requestBody.getWeb().trim().isEmpty();
        if (name == null || name.trim().isEmpty()) {
            name = hasWeb ? "web" : "qr";
        }
        //saving as png format
        String pngName = name+"_"+sdf.format(date)+ "_qr.png";
        String qrcode = filePath + pngName;

        String web = hasWeb ? normalizeUrl(requestBody.getWeb().trim()) : null;
        String content = hasWeb
                ? buildVCard(requestBody, web)
                : buildPlainText(requestBody);

        String brand = hasWeb ? detectBrand(web) : null;

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        if (brand != null) {
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
        }

        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix bitMatrix = writer.encode(
                content,
                BarcodeFormat.QR_CODE, width, height, hints);
        BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);
        if (brand != null) {
            BufferedImage rgbImage = new BufferedImage(
                    image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgbImage.createGraphics();
            g.drawImage(image, 0, 0, null);
            g.dispose();
            image = rgbImage;
            drawBrandBadge(image, brand);
        }
        Path path = FileSystems.getDefault().getPath(qrcode);
        ImageIO.write(image, "PNG", path.toFile());//png format

        return "QRCode generated successfully, with png: " + pngName;
    }

    private String normalizeUrl(String web) {
        if (web.startsWith("//")) {
            return "https:" + web;
        }
        if (web.startsWith("http://") || web.startsWith("https://")) {
            return web;
        }
        return "https://" + web;
    }

    private String buildVCard(QRCodeBuilderInfo info, String web) {
        StringBuilder vCard = new StringBuilder();
        vCard.append("BEGIN:VCARD\r\n");
        vCard.append("VERSION:3.0\r\n");
        String displayName = info.getName() == null ? "" : info.getName().trim();
        if (displayName.isEmpty()) {
            displayName = web;
        }
        vCard.append("FN:").append(escapeVCard(displayName)).append("\r\n");
        appendVCardLine(vCard, "TITLE", info.getDesignation());
        appendVCardLine(vCard, "TEL;TYPE=CELL", info.getPersonalPhone());
        appendVCardLine(vCard, "TEL;TYPE=WORK", info.getOfficePhone());
        appendVCardLine(vCard, "EMAIL", info.getMail());
        vCard.append("URL:").append(web).append("\r\n");
        vCard.append("END:VCARD");
        return vCard.toString();
    }

    private void appendVCardLine(StringBuilder vCard, String key, String value) {
        if (value != null && !value.trim().isEmpty()) {
            vCard.append(key).append(":").append(escapeVCard(value.trim())).append("\r\n");
        }
    }

    private String buildPlainText(QRCodeBuilderInfo info) {
        StringBuilder text = new StringBuilder();
        appendPlainLine(text, info.getName());
        appendPlainLine(text, info.getDesignation());
        appendPlainLine(text, info.getPersonalPhone());
        appendPlainLine(text, info.getOfficePhone());
        appendPlainLine(text, info.getMail());
        return text.toString();
    }

    private void appendPlainLine(StringBuilder text, String value) {
        if (value != null && !value.trim().isEmpty()) {
            if (text.length() > 0) {
                text.append("\n");
            }
            text.append(value.trim());
        }
    }

    private String escapeVCard(String value) {
        return value.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\n", "\\n");
    }

    private String detectBrand(String web) {
        String lower = web.toLowerCase(Locale.ROOT);
        if (lower.contains("facebook.com") || lower.contains("fb.com")) {
            return "F";
        }
        if (lower.contains("youtube.com")) {
            return "Y";
        }
        if (lower.contains("whatsapp.com") || lower.contains("whatapp.com")) {
            return "W";
        }
        return null;
    }

    private void drawBrandBadge(BufferedImage image, String brand) {
        int badgeSize = Math.round(Math.min(image.getWidth(), image.getHeight()) * 0.17f);
        int padding = Math.max(4, Math.round(badgeSize * 0.12f));
        int boxSize = badgeSize + padding * 2;
        int boxX = (image.getWidth() - boxSize) / 2;
        int boxY = (image.getHeight() - boxSize) / 2;
        int badgeX = boxX + padding;
        int badgeY = boxY + padding;

        Color brandColor;
        boolean roundedSquare;
        if ("F".equals(brand)) {
            brandColor = new Color(0x1877F2);
            roundedSquare = false;
        } else if ("Y".equals(brand)) {
            brandColor = new Color(0xFF0000);
            roundedSquare = true;
        } else {
            brandColor = new Color(0x25D366);
            roundedSquare = false;
        }

        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g.setColor(Color.WHITE);
            g.fillRoundRect(boxX, boxY, boxSize, boxSize, padding * 2, padding * 2);

            g.setColor(brandColor);
            if (roundedSquare) {
                g.fillRoundRect(badgeX, badgeY, badgeSize, badgeSize, badgeSize / 5, badgeSize / 5);
            } else {
                g.fillOval(badgeX, badgeY, badgeSize, badgeSize);
            }

            Font font = new Font(Font.SANS_SERIF, Font.BOLD, Math.round(badgeSize * 0.68f));
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics();
            int textX = badgeX + (badgeSize - fm.stringWidth(brand)) / 2;
            int textY = badgeY + (badgeSize - fm.getHeight()) / 2 + fm.getAscent();
            g.setColor(Color.WHITE);
            g.drawString(brand, textX, textY);
        } finally {
            g.dispose();
        }
    }

    public String readQRCode(String imageName) throws Exception {
        //Accessing from the same Location
        BufferedImage bufferedImage = ImageIO.read(new File(filePath+imageName));
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        try {
            return decode(bufferedImage, hints);
        } catch (NotFoundException e) {
            hints.put(DecodeHintType.PURE_BARCODE, Boolean.TRUE);
            return decode(bufferedImage, hints);
        }
    }

    private String decode(BufferedImage image, Map<DecodeHintType, Object> hints) throws Exception {
        LuminanceSource luminanceSource = new BufferedImageLuminanceSource(image);
        BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(luminanceSource));
        Result result = new MultiFormatReader().decode(binaryBitmap, hints);
        return result.getText();
    }

}
