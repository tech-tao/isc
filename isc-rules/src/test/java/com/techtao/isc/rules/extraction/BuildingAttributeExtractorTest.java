package com.techtao.isc.rules.extraction;

import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class BuildingAttributeExtractorTest {

    private BuildingAttributeExtractor extractor;

    @BeforeEach
    void setUp() { extractor = new BuildingAttributeExtractor(); }

    private PdfExtractionResult pdf(String... pageTexts) {
        List<ExtractedPage> pages = new java.util.ArrayList<>();
        for (int i = 0; i < pageTexts.length; i++)
            pages.add(new ExtractedPage(i + 1, pageTexts[i]));
        return PdfExtractionResult.builder()
            .fileName("test.pdf").totalPages(pageTexts.length)
            .fileSizeBytes(0).extractionTimeMs(0).pages(pages).build();
    }

    @Test
    void extract_exitWidthMm_parsedToMeters() {
        BuildingAttributes attrs = extractor.extract(pdf("exit width: 900mm"));
        assertThat(attrs.getExitWidthM()).isCloseTo(0.9, within(0.001));
        assertThat(attrs.getExitWidthPage()).isEqualTo(1);
    }

    @Test
    void extract_exitWidthMeters_parsedDirectly() {
        BuildingAttributes attrs = extractor.extract(pdf("exit width: 0.86m"));
        assertThat(attrs.getExitWidthM()).isCloseTo(0.86, within(0.001));
    }

    @Test
    void extract_stairRiserMm_storedInMm() {
        BuildingAttributes attrs = extractor.extract(pdf("riser height: 190mm"));
        assertThat(attrs.getStairRiserHeightMm()).isCloseTo(190.0, within(0.1));
        assertThat(attrs.getStairRiserPage()).isEqualTo(1);
    }

    @Test
    void extract_stairRiserMeters_convertedToMm() {
        BuildingAttributes attrs = extractor.extract(pdf("riser height: 0.19m"));
        assertThat(attrs.getStairRiserHeightMm()).isCloseTo(190.0, within(0.1));
    }

    @Test
    void extract_foundationDepth_meters() {
        BuildingAttributes attrs = extractor.extract(pdf("foundation depth: 1.5m"));
        assertThat(attrs.getFoundationDepthM()).isCloseTo(1.5, within(0.001));
        assertThat(attrs.getFoundationDepthPage()).isEqualTo(1);
    }

    @Test
    void extract_smokeDetector_booleanTrue() {
        BuildingAttributes attrs = extractor.extract(pdf("smoke alarms provided on all floors"));
        assertThat(attrs.getSmokeDetector()).isTrue();
        assertThat(attrs.getSmokeDetectorPage()).isEqualTo(1);
    }

    @Test
    void extract_coAlarm_booleanTrue() {
        BuildingAttributes attrs = extractor.extract(pdf("carbon monoxide alarm installed"));
        assertThat(attrs.getCoAlarm()).isTrue();
    }

    @Test
    void extract_noMatch_fieldIsNull() {
        BuildingAttributes attrs = extractor.extract(pdf("no relevant content here"));
        assertThat(attrs.getExitWidthM()).isNull();
        assertThat(attrs.getSmokeDetector()).isNull();
    }

    @Test
    void extract_multiPage_tracksCorrectSourcePage() {
        BuildingAttributes attrs = extractor.extract(pdf(
            "general notes",
            "exit width: 920mm",
            "smoke alarm provided"
        ));
        assertThat(attrs.getExitWidthPage()).isEqualTo(2);
        assertThat(attrs.getSmokeDetectorPage()).isEqualTo(3);
    }

    @Test
    void extract_firstMatchWins_subsequentPagesIgnored() {
        BuildingAttributes attrs = extractor.extract(pdf(
            "exit width: 900mm",
            "exit width: 800mm"
        ));
        assertThat(attrs.getExitWidthM()).isCloseTo(0.9, within(0.001));
        assertThat(attrs.getExitWidthPage()).isEqualTo(1);
    }
}
