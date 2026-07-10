package com.techtao.isc.api.controller;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PdfControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private static byte[] twoPagePdf;

    @BeforeAll
    static void createTestPdfs() throws IOException {
        twoPagePdf = buildPdf("First floor plan", "Second floor plan");
    }

    private static byte[] buildPdf(String... texts) throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            for (String text : texts) {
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
    void extractText_validTwoPagePdf_returns200WithStructure() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "building-plan.pdf", "application/pdf", twoPagePdf
        );

        mockMvc.perform(multipart("/api/v1/pdf/extract").file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fileName").value("building-plan.pdf"))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.pages").isArray())
            .andExpect(jsonPath("$.pages.length()").value(2))
            .andExpect(jsonPath("$.pages[0].pageNumber").value(1))
            .andExpect(jsonPath("$.pages[1].pageNumber").value(2))
            .andExpect(jsonPath("$.extractionTimeMs").isNumber())
            .andExpect(jsonPath("$.fileSizeBytes").isNumber());
    }

    @Test
    void extractText_emptyFile_returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "empty.pdf", "application/pdf", new byte[0]
        );

        mockMvc.perform(multipart("/api/v1/pdf/extract").file(file))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("INVALID_FILE"));
    }

    @Test
    void extractText_nonPdfContentType_returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "drawing.dwg", "application/octet-stream", "not a pdf".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/pdf/extract").file(file))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("INVALID_FILE"));
    }

    @Test
    void extractText_corruptPdf_returns422() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "corrupt.pdf", "application/pdf", "not a real pdf".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/pdf/extract").file(file))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.error").value("PDF_PARSE_ERROR"));
    }
}
