package com.techtao.isc.api.controller;

import com.techtao.isc.api.exception.InvalidFileException;
import com.techtao.isc.api.generated.api.PdfApi;
import com.techtao.isc.api.generated.model.PdfExtractionResponse;
import com.techtao.isc.api.mapper.PdfExtractionMapper;
import com.techtao.isc.common.exception.PdfParseException;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.pdf.service.PdfExtractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequiredArgsConstructor
public class PdfController implements PdfApi {

    private final PdfExtractionService pdfExtractionService;
    private final PdfExtractionMapper mapper;

    @Override
    public ResponseEntity<PdfExtractionResponse> extractPdfText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("File must not be empty");
        }
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new InvalidFileException(
                "File must be a PDF (application/pdf), received: " + file.getContentType()
            );
        }

        try (InputStream inputStream = file.getInputStream()) {
            PdfExtractionResult result = pdfExtractionService.extract(
                inputStream, file.getOriginalFilename(), file.getSize()
            );
            return ResponseEntity.ok(mapper.toResponse(result));
        } catch (PdfParseException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfParseException("Failed to read uploaded file: " + e.getMessage(), e);
        }
    }
}
