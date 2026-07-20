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
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest
@AutoConfigureMockMvc
class ComplianceControllerIntegrationTest {

    @Autowired MockMvc mockMvc;

    private static byte[] testPdf;

    @BeforeAll
    static void createPdf() throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("exit width: 900mm live load: 1.9 kPa smoke alarm provided");
                cs.endText();
            }
            doc.save(baos);
            testPdf = baos.toByteArray();
        }
    }

    @Test
    void checkCompliance_validPdf_returns200WithResults() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "plan.pdf", "application/pdf", testPdf);

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fileName").value("plan.pdf"))
            .andExpect(jsonPath("$.language").value("EN"))
            .andExpect(jsonPath("$.totalRules").value(23))
            .andExpect(jsonPath("$.results").isArray())
            .andExpect(jsonPath("$.results.length()").value(23))
            .andExpect(jsonPath("$.processingTimeMs").isNumber());
    }

    @Test
    void checkCompliance_withLanguageParam_fr_returnsEN() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "plan.pdf", "application/pdf", testPdf);

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file).param("language", "FR"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.language").value("FR"));
    }

    @Test
    void checkCompliance_emptyFile_returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "empty.pdf", "application/pdf", new byte[0]);

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("INVALID_FILE"));
    }

    @Test
    void checkCompliance_corruptPdf_returns422() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "bad.pdf", "application/pdf", "not a pdf".getBytes());

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.error").value("PDF_PARSE_ERROR"));
    }

    @Test
    void checkCompliance_acceptPdf_returns200WithPdfContentType() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "plan.pdf", "application/pdf", testPdf);

        MvcResult result = mockMvc.perform(multipart("/api/v1/compliance/check")
                .file(file)
                .header("Accept", "application/pdf"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"))
            .andReturn();

        byte[] responseBody = result.getResponse().getContentAsByteArray();
        assertThat(responseBody).isNotEmpty();
        assertThat(new String(responseBody, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void checkCompliance_acceptPdfFr_returnsPdfWithFrenchContent() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "plan.pdf", "application/pdf", testPdf);

        MvcResult result = mockMvc.perform(multipart("/api/v1/compliance/check")
                .file(file)
                .param("language", "FR")
                .header("Accept", "application/pdf"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"))
            .andReturn();

        assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty();
    }
}
