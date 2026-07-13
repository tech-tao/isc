package com.techtao.isc.rules.api;

import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import lombok.Value;

@Value
public class CheckContext {
    BuildingAttributes attributes;
    PdfExtractionResult rawPdf;
    Language language;
}
