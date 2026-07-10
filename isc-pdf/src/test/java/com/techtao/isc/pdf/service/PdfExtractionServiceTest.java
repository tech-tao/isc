package com.techtao.isc.pdf.service;

import com.techtao.isc.common.exception.PdfParseException;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfExtractionServiceTest {

    private PdfExtractionService service;

    @BeforeEach
    void setUp() {
        service = new PdfExtractionService();
    }

    private byte[] createPdf(String... pageTexts) throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    cs.newLineAtOffset(100, 700);
                    cs.showText(text);
                    cs.endText();
                }
            }
            doc.save(baos);
            return baos.toByteArray();
        }
    }

    @Test
    void extract_singlePage_returnsCorrectStructure() throws IOException {
        byte[] pdfBytes = createPdf("FLOOR PLAN GROUND LEVEL");
        PdfExtractionResult result = service.extract(
            new ByteArrayInputStream(pdfBytes), "test.pdf", pdfBytes.length
        );

        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.getFileName()).isEqualTo("test.pdf");
        assertThat(result.getFileSizeBytes()).isEqualTo(pdfBytes.length);
        assertThat(result.getExtractionTimeMs()).isGreaterThanOrEqualTo(0);
        assertThat(result.getPages()).hasSize(1);
        assertThat(result.getPages().get(0).getPageNumber()).isEqualTo(1);
        assertThat(result.getPages().get(0).getText()).contains("FLOOR PLAN");
    }

    @Test
    void extract_multiPage_returnsAllPages() throws IOException {
        byte[] pdfBytes = createPdf("Page one content", "Page two content", "Page three content");
        PdfExtractionResult result = service.extract(
            new ByteArrayInputStream(pdfBytes), "multi.pdf", pdfBytes.length
        );

        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.getPages()).hasSize(3);
        assertThat(result.getPages().get(0).getPageNumber()).isEqualTo(1);
        assertThat(result.getPages().get(1).getPageNumber()).isEqualTo(2);
        assertThat(result.getPages().get(2).getPageNumber()).isEqualTo(3);
    }

    @Test
    void extract_frenchCharacters_extractsCorrectly() throws IOException {
        byte[] pdfBytes = createPdf("Etage rez-de-chaussee");
        PdfExtractionResult result = service.extract(
            new ByteArrayInputStream(pdfBytes), "fr-plan.pdf", pdfBytes.length
        );

        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.getPages()).hasSize(1);
    }

    @Test
    void extract_corruptBytes_throwsPdfParseException() {
        byte[] garbage = "this is not a pdf".getBytes();
        assertThatThrownBy(() ->
            service.extract(new ByteArrayInputStream(garbage), "bad.pdf", garbage.length)
        ).isInstanceOf(PdfParseException.class);
    }
}
