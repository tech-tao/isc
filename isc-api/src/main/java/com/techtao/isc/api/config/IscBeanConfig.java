package com.techtao.isc.api.config;

import com.techtao.isc.pdf.service.PdfExtractionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IscBeanConfig {

    @Bean
    public PdfExtractionService pdfExtractionService() {
        return new PdfExtractionService();
    }
}
