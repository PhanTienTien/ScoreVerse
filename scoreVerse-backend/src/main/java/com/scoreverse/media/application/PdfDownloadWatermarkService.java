package com.scoreverse.media.application;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;
import org.springframework.stereotype.Component;

@Component
public class PdfDownloadWatermarkService {

    private static final float WATERMARK_FONT_SIZE = 32f;
    private static final float WATERMARK_ALPHA = 0.20f;
    private static final double WATERMARK_ANGLE_RADIANS = Math.toRadians(45);

    public byte[] applyUserWatermark(InputStream pdfStream, String userEmail) throws IOException {
        byte[] pdfBytes = pdfStream.readAllBytes();
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);
            String watermarkText = sanitize(userEmail);

            PDExtendedGraphicsState transparentState = new PDExtendedGraphicsState();
            transparentState.setNonStrokingAlphaConstant(WATERMARK_ALPHA);

            float textWidth = font.getStringWidth(watermarkText) / 1000f * WATERMARK_FONT_SIZE;
            double cos = Math.cos(WATERMARK_ANGLE_RADIANS);
            double sin = Math.sin(WATERMARK_ANGLE_RADIANS);

            for (PDPage page : document.getPages()) {
                PDRectangle box = page.getMediaBox();
                float cx = box.getWidth() / 2f;
                float cy = box.getHeight() / 2f;
                float tx = (float) (cx - textWidth / 2f * cos);
                float ty = (float) (cy - textWidth / 2f * sin);

                try (PDPageContentStream cs = new PDPageContentStream(
                        document, page, AppendMode.APPEND, true, true)) {
                    cs.setGraphicsStateParameters(transparentState);
                    cs.setNonStrokingColor(Color.DARK_GRAY);
                    cs.beginText();
                    cs.setFont(font, WATERMARK_FONT_SIZE);
                    cs.setTextMatrix(Matrix.getRotateInstance(WATERMARK_ANGLE_RADIANS, tx, ty));
                    cs.showText(watermarkText);
                    cs.endText();
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }

    private static String sanitize(String email) {
        if (email == null || email.isBlank()) {
            return "ScoreVerse";
        }
        return email.length() > 50 ? email.substring(0, 47) + "..." : email;
    }
}
