package com.techtao.isc.pdf.service;

import com.techtao.isc.common.exception.PdfParseException;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class PdfExtractionService {

    public PdfExtractionResult extract(InputStream inputStream, String fileName, long fileSizeBytes) {
        long start = System.nanoTime();
        try (PDDocument document = Loader.loadPDF(new RandomAccessReadBuffer(inputStream))) {
            if (document.isEncrypted()) {
                throw new PdfParseException("PDF is encrypted and cannot be processed");
            }

            int totalPages = document.getNumberOfPages();
            List<ExtractedPage> pages = new ArrayList<>(totalPages);

            PDFTextStripper stripper = new PDFTextStripper();
            for (int i = 1; i <= totalPages; i++) {
                stripper.setStartPage(i);
                stripper.setEndPage(i);
                String text = stripper.getText(document).trim();
                pages.add(new ExtractedPage(i, text));
            }

            long extractionTimeMs = (System.nanoTime() - start) / 1_000_000;
            return PdfExtractionResult.builder()
                .fileName(fileName)
                .totalPages(totalPages)
                .fileSizeBytes(fileSizeBytes)
                .extractionTimeMs(extractionTimeMs)
                .pages(pages)
                .build();

        } catch (PdfParseException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfParseException("Failed to parse PDF: " + e.getMessage(), e);
        }
    }
}
