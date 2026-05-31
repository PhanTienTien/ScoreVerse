package com.scoreverse.media.application;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

@Component
public class PdfPreviewProcessor {

    private static final float RENDER_DPI = 120f;
    private static final int MAX_PAGES = 12;
    private static final String WATERMARK_TEXT = "PREVIEW ONLY";

    public List<RenderedPage> renderPreviewPages(byte[] pdfBytes) throws IOException {
        List<RenderedPage> pages = new ArrayList<>();
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = Math.min(document.getNumberOfPages(), MAX_PAGES);
            for (int i = 0; i < pageCount; i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, RENDER_DPI, ImageType.RGB);
                BufferedImage processed = i == 0 ? image : applyWatermarkAndBlur(image);
                pages.add(new RenderedPage(i + 1, toPng(processed)));
            }
        }
        return pages;
    }

    public List<RenderedPage> renderPreviewPages(InputStream pdfStream) throws IOException {
        return renderPreviewPages(pdfStream.readAllBytes());
    }

    private BufferedImage applyWatermarkAndBlur(BufferedImage source) {
        BufferedImage blurred = blur(source);
        Graphics2D g = blurred.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(255, 0, 0, 180));
        g.setFont(new Font("Arial", Font.BOLD, Math.max(24, source.getWidth() / 14)));
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
        int textWidth = g.getFontMetrics().stringWidth(WATERMARK_TEXT);
        int x = (source.getWidth() - textWidth) / 2;
        int y = source.getHeight() / 2;
        g.drawString(WATERMARK_TEXT, x, y);
        g.dispose();
        return blurred;
    }

    private BufferedImage blur(BufferedImage image) {
        float[] matrix = {
                1 / 16f, 2 / 16f, 1 / 16f,
                2 / 16f, 4 / 16f, 2 / 16f,
                1 / 16f, 2 / 16f, 1 / 16f
        };
        ConvolveOp op = new ConvolveOp(new Kernel(3, 3, matrix), ConvolveOp.EDGE_NO_OP, null);
        BufferedImage dest = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        op.filter(image, dest);
        return dest;
    }

    private byte[] toPng(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    public record RenderedPage(int pageNumber, byte[] pngBytes) {
    }
}
