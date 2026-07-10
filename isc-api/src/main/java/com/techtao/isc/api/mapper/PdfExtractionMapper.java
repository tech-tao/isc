package com.techtao.isc.api.mapper;

import com.techtao.isc.api.generated.model.PageContent;
import com.techtao.isc.api.generated.model.PdfExtractionResponse;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PdfExtractionMapper {

    public PdfExtractionResponse toResponse(PdfExtractionResult result) {
        PdfExtractionResponse response = new PdfExtractionResponse();
        response.setFileName(result.getFileName());
        response.setTotalPages(result.getTotalPages());
        response.setFileSizeBytes(result.getFileSizeBytes());
        response.setExtractionTimeMs(result.getExtractionTimeMs());

        List<PageContent> pages = result.getPages().stream()
            .map(p -> {
                PageContent pc = new PageContent();
                pc.setPageNumber(p.getPageNumber());
                pc.setText(p.getText());
                return pc;
            })
            .toList();
        response.setPages(pages);

        return response;
    }
}
