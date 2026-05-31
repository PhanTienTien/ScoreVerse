package com.scoreverse.media;

import static org.assertj.core.api.Assertions.assertThat;

import com.scoreverse.media.application.PdfPreviewProcessor;
import java.io.ByteArrayOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;

class PdfPreviewProcessorTest {

    @Test
    void rendersMultiplePreviewPages() throws Exception {
        byte[] pdf = samplePdf(2);
        PdfPreviewProcessor processor = new PdfPreviewProcessor();
        var pages = processor.renderPreviewPages(pdf);
        assertThat(pages).hasSize(2);
        assertThat(pages.get(0).pageNumber()).isEqualTo(1);
        assertThat(pages.get(0).pngBytes().length).isGreaterThan(100);
        assertThat(pages.get(1).pngBytes().length).isGreaterThan(100);
    }

    private static byte[] samplePdf(int pageCount) throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int i = 0; i < pageCount; i++) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(font, 12);
                    content.newLineAtOffset(50, 700);
                    content.showText("ScoreVerse test page " + (i + 1));
                    content.endText();
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }
}
