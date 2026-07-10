package com.techtao.isc.pdf.model;

import lombok.Builder;
import lombok.Getter;

import java.util.Collections;
import java.util.List;

@Getter
@Builder
public class PdfExtractionResult {
    private final String fileName;
    private final int totalPages;
    private final long fileSizeBytes;
    private final long extractionTimeMs;
    @Builder.Default
    private final List<ExtractedPage> pages = Collections.emptyList();
}
