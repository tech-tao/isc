package com.techtao.isc.api.controller;

import com.techtao.isc.api.exception.InvalidFileException;
import com.techtao.isc.api.generated.api.ComplianceApi;
import com.techtao.isc.api.generated.model.ComplianceCheckResponse;
import com.techtao.isc.api.mapper.ComplianceMapper;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.common.exception.PdfParseException;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.pdf.service.PdfExtractionService;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.engine.ComplianceReport;
import com.techtao.isc.rules.engine.RuleEngine;
import com.techtao.isc.rules.extraction.BuildingAttributeExtractor;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequiredArgsConstructor
public class ComplianceController implements ComplianceApi {

    private final PdfExtractionService pdfExtractionService;
    private final BuildingAttributeExtractor attributeExtractor;
    private final RuleEngine ruleEngine;
    private final ComplianceMapper mapper;

    @Override
    public ResponseEntity<ComplianceCheckResponse> checkCompliance(MultipartFile file, String language) {
        if (file == null || file.isEmpty()) throw new InvalidFileException("File must not be empty");
        if (!"application/pdf".equalsIgnoreCase(file.getContentType()))
            throw new InvalidFileException(
                "File must be a PDF (application/pdf), received: " + file.getContentType());

        Language lang = "FR".equalsIgnoreCase(language) ? Language.FR : Language.EN;

        try (InputStream inputStream = file.getInputStream()) {
            PdfExtractionResult pdf = pdfExtractionService.extract(
                inputStream, file.getOriginalFilename(), file.getSize());
            BuildingAttributes attributes = attributeExtractor.extract(pdf);
            CheckContext ctx = new CheckContext(attributes, pdf, lang);
            ComplianceReport report = ruleEngine.check(ctx, file.getOriginalFilename());
            return ResponseEntity.ok(mapper.toResponse(report));
        } catch (PdfParseException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfParseException("Failed to read uploaded file: " + e.getMessage(), e);
        }
    }
}
