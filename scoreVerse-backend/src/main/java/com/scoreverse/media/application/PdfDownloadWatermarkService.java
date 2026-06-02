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

    private static final float WM_EMAIL_SIZE  = 14f;
    private static final float WM_ORDER_SIZE  = 11f;
    private static final float WM_ALPHA       = 0.12f;
    private static final float FOOTER_SIZE    = 7f;
    private static final float FOOTER_ALPHA   = 0.40f;
    private static final double ANGLE         = Math.toRadians(45);

    public byte[] applyUserWatermark(InputStream pdfStream,
                                     String userEmail,
                                     String orderNumber) throws IOException {
        byte[] pdfBytes = pdfStream.readAllBytes();
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDType1Font oblique = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            String emailText = sanitize(userEmail);
            String orderText = (orderNumber != null && !orderNumber.isBlank())
                    ? "#" + orderNumber : null;

            PDExtendedGraphicsState wmState = new PDExtendedGraphicsState();
            wmState.setNonStrokingAlphaConstant(WM_ALPHA);

            PDExtendedGraphicsState footerState = new PDExtendedGraphicsState();
            footerState.setNonStrokingAlphaConstant(FOOTER_ALPHA);

            double cos = Math.cos(ANGLE);
            double sin = Math.sin(ANGLE);
            float emailWidth = oblique.getStringWidth(emailText) / 1000f * WM_EMAIL_SIZE;

            for (PDPage page : document.getPages()) {
                PDRectangle box = page.getMediaBox();
                float cx = box.getWidth()  / 2f;
                float cy = box.getHeight() / 2f;

                // Anchor: center of email text on page
                float tx = (float) (cx - emailWidth / 2f * cos);
                float ty = (float) (cy - emailWidth / 2f * sin);

                try (PDPageContentStream cs = new PDPageContentStream(
                        document, page, AppendMode.APPEND, true, true)) {

                    cs.setGraphicsStateParameters(wmState);
                    cs.setNonStrokingColor(Color.DARK_GRAY);

                    // Line 1 — email
                    cs.beginText();
                    cs.setFont(oblique, WM_EMAIL_SIZE);
                    cs.setTextMatrix(Matrix.getRotateInstance(ANGLE, tx, ty));
                    cs.showText(emailText);
                    cs.endText();

                    // Line 2 — order number (offset perpendicular to text direction)
                    if (orderText != null) {
                        float spacing = WM_EMAIL_SIZE + 5f;
                        float tx2 = tx + (float) (spacing * sin);
                        float ty2 = ty - (float) (spacing * cos);
                        cs.beginText();
                        cs.setFont(oblique, WM_ORDER_SIZE);
                        cs.setTextMatrix(Matrix.getRotateInstance(ANGLE, tx2, ty2));
                        cs.showText(orderText);
                        cs.endText();
                    }

                    // Footer — centered at bottom of page
                    cs.setGraphicsStateParameters(footerState);
                    cs.setNonStrokingColor(Color.DARK_GRAY);
                    String footer = "© ScoreVerse.vn";
                    float footerW = regular.getStringWidth(footer) / 1000f * FOOTER_SIZE;
                    float footerX = (box.getWidth() - footerW) / 2f;
                    cs.beginText();
                    cs.setFont(regular, FOOTER_SIZE);
                    cs.newLineAtOffset(footerX, 10f);
                    cs.showText(footer);
                    cs.endText();
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }

    private static String sanitize(String email) {
        if (email == null || email.isBlank()) return "ScoreVerse";
        return email.length() > 50 ? email.substring(0, 47) + "..." : email;
    }
}
