package com.techtao.isc.report;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.engine.ComplianceReport;
import com.techtao.isc.rules.metadata.RuleMetadata;
import com.techtao.isc.rules.metadata.RuleMetadataLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ComplianceReportGenerator {

    private static final float MARGIN = 71f; // 25mm in points
    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final RuleMetadataLoader metadataLoader;

    public byte[] generate(ComplianceReport report) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document doc = new Document(pdfDoc, PageSize.LETTER);
            doc.setMargins(MARGIN, MARGIN, MARGIN, MARGIN);

            PdfFont bold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfFont italic = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

            boolean isFr = report.getLanguage() == Language.FR;

            addHeader(doc, report, bold, regular, isFr);
            addHorizontalRule(doc);
            addVerdictBanner(doc, report, bold, regular, isFr);
            addHorizontalRule(doc);
            addSummaryTable(doc, report, bold, regular, italic, isFr);
            addFindings(doc, report, bold, regular, isFr);
            addFooter(doc, regular);

            doc.close();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("PDF generation failed", e);
        }
    }

    private void addHeader(Document doc, ComplianceReport report,
                           PdfFont bold, PdfFont regular, boolean isFr) throws IOException {
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{50f, 50f}))
            .useAllAvailableWidth().setBorder(Border.NO_BORDER);

        Cell left = new Cell().setBorder(Border.NO_BORDER);
        left.add(new Paragraph("TECH-TAO SOLUTIONS INC.").setFont(bold).setFontSize(11f).setMarginBottom(2f));
        left.add(new Paragraph("ISC Phase 2 — NBC Part 9 (2020)").setFont(regular).setFontSize(9f));
        headerTable.addCell(left);

        Cell right = new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT);
        String title = isFr ? "Rapport de conformité du permis de bâtir"
                            : "Building Permit Compliance Report";
        right.add(new Paragraph(title).setFont(bold).setFontSize(11f).setMarginBottom(2f));
        right.add(new Paragraph(isFr ? "FR" : "EN").setFont(regular).setFontSize(9f));
        headerTable.addCell(right);
        doc.add(headerTable);

        Table fileRow = new Table(UnitValue.createPercentArray(new float[]{60f, 40f}))
            .useAllAvailableWidth().setBorder(Border.NO_BORDER);
        Cell fileLeft = new Cell().setBorder(Border.NO_BORDER);
        String fileLabel = isFr ? "Fichier : " : "File: ";
        fileLeft.add(new Paragraph(fileLabel + report.getFileName()).setFont(regular).setFontSize(9f));
        fileRow.addCell(fileLeft);
        Cell fileRight = new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT);
        String genLabel = isFr ? "Généré le : " : "Generated: ";
        fileRight.add(new Paragraph(genLabel + LocalDateTime.now().format(DATE_FMT))
            .setFont(regular).setFontSize(9f));
        fileRow.addCell(fileRight);
        doc.add(fileRow);
    }

    private void addHorizontalRule(Document doc) {
        doc.add(new Paragraph("").setMarginTop(4f).setMarginBottom(4f)
            .setBorderBottom(new SolidBorder(1f)));
    }

    private void addVerdictBanner(Document doc, ComplianceReport report,
                                  PdfFont bold, PdfFont regular, boolean isFr) {
        String verdict;
        if (report.getFailed() > 0) verdict = isFr ? "NON CONFORME" : "FAIL";
        else if (report.getUncertain() > 0) verdict = isFr ? "INCOMPLET" : "INCOMPLETE";
        else verdict = isFr ? "CONFORME" : "PASS";

        String resultLabel = isFr ? "RÉSULTAT GLOBAL : " : "OVERALL RESULT: ";
        String statsLine = isFr
            ? String.format("%d non conforme · %d conforme · %d info non disponible · %d incertain",
                report.getFailed(), report.getPassed(), report.getInfoNotAvailable(), report.getUncertain())
            : String.format("%d failed · %d passed · %d info not available · %d uncertain",
                report.getFailed(), report.getPassed(), report.getInfoNotAvailable(), report.getUncertain());

        Paragraph banner = new Paragraph();
        banner.add(new Text(resultLabel + verdict + "\n").setFont(bold).setFontSize(13f));
        banner.add(new Text(statsLine).setFont(regular).setFontSize(10f));
        banner.setBorder(new SolidBorder(1f)).setPadding(8f)
            .setMarginTop(8f).setMarginBottom(8f);
        doc.add(banner);
    }

    private void addSummaryTable(Document doc, ComplianceReport report,
                                 PdfFont bold, PdfFont regular, PdfFont italic, boolean isFr) {
        String sectionTitle = isFr ? "RÉSUMÉ DE CONFORMITÉ" : "COMPLIANCE SUMMARY";
        doc.add(new Paragraph(sectionTitle).setFont(bold).setFontSize(10f).setMarginBottom(4f));

        Table table = new Table(UnitValue.createPercentArray(new float[]{20f, 45f, 20f, 15f}))
            .useAllAvailableWidth();

        String[] headers = isFr
            ? new String[]{"Référence CNB", "Règle", "Résultat", "Page"}
            : new String[]{"NBC Reference", "Rule", "Result", "Page"};
        for (String h : headers) {
            table.addHeaderCell(new Cell().add(new Paragraph(h).setFont(bold).setFontSize(9f)));
        }

        for (RuleCheckResult result : report.getResults()) {
            RuleMetadata meta = metadataLoader.getMetadata(result.getRuleId());
            String nbcRef = result.getNbcReference() != null
                ? result.getNbcReference().replace("NBC 2020 ", "") : "";
            String title = (meta != null)
                ? (isFr ? meta.titleFr() : meta.titleEn()) : result.getRuleId();
            String resultLabel = resultLabel(result.getResult(), isFr);
            String page = result.getSourcePageNumber() != null
                ? String.valueOf(result.getSourcePageNumber()) : "—";

            PdfFont resultFont = (result.getResult() == ComplianceResult.PASS) ? regular : bold;
            boolean isIna = result.getResult() == ComplianceResult.INFO_NOT_AVAILABLE;

            table.addCell(new Cell().add(new Paragraph(nbcRef).setFont(regular).setFontSize(8f)));
            table.addCell(new Cell().add(new Paragraph(title)
                .setFont(isIna ? italic : regular).setFontSize(8f)));
            table.addCell(new Cell().add(new Paragraph(resultLabel)
                .setFont(resultFont).setFontSize(8f)));
            table.addCell(new Cell().add(new Paragraph(page).setFont(regular).setFontSize(8f)));
        }
        doc.add(table);
    }

    private void addFindings(Document doc, ComplianceReport report,
                             PdfFont bold, PdfFont regular, boolean isFr) {
        List<RuleCheckResult> findings = report.getResults().stream()
            .filter(r -> r.getResult() == ComplianceResult.FAIL
                      || r.getResult() == ComplianceResult.UNCERTAIN)
            .collect(Collectors.toList());

        if (findings.isEmpty()) return;

        String sectionTitle = isFr
            ? "CONSTATATIONS — RÈGLES NON CONFORMES ET INCERTAINES"
            : "FINDINGS — FAILED AND UNCERTAIN RULES";
        doc.add(new Paragraph(sectionTitle).setFont(bold).setFontSize(10f)
            .setMarginTop(12f).setMarginBottom(4f)
            .setBorderBottom(new SolidBorder(1f)));

        for (RuleCheckResult r : findings) {
            RuleMetadata meta = metadataLoader.getMetadata(r.getRuleId());
            String nbcRef = r.getNbcReference() != null
                ? r.getNbcReference().replace("NBC 2020 ", "") : "";
            String title = (meta != null)
                ? (isFr ? meta.titleFr() : meta.titleEn()) : r.getRuleId();
            String resultLabel = resultLabel(r.getResult(), isFr);

            // Title line
            Table findingHeader = new Table(UnitValue.createPercentArray(new float[]{80f, 20f}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER);
            Cell titleCell = new Cell().setBorder(Border.NO_BORDER);
            titleCell.add(new Paragraph("[" + nbcRef + "]  " + title)
                .setFont(bold).setFontSize(9f));
            findingHeader.addCell(titleCell);
            Cell resultCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
            resultCell.add(new Paragraph(resultLabel).setFont(bold).setFontSize(9f));
            findingHeader.addCell(resultCell);
            doc.add(findingHeader);

            // Details line
            String required = isFr ? "Requis" : "Required";
            String actual   = isFr ? "Valeur" : "Actual";
            String pageStr  = isFr ? "Page"   : "Page";
            String detailLine = required + ": " + (r.getRequiredValue() != null ? r.getRequiredValue() : "—")
                + "   |   " + actual + ": " + (r.getActualValue() != null ? r.getActualValue() : "—")
                + "   |   " + pageStr + ": " + (r.getSourcePageNumber() != null ? r.getSourcePageNumber() : "—");
            doc.add(new Paragraph(detailLine).setFontSize(9f).setFontColor(
                com.itextpdf.kernel.colors.ColorConstants.DARK_GRAY).setMarginTop(2f));

            // Narrative message
            String msg = isFr ? r.getMessageFr() : r.getMessageEn();
            if (msg != null) {
                doc.add(new Paragraph(msg).setFontSize(9f).setMarginTop(2f).setMarginBottom(8f));
            }
        }
    }

    private void addFooter(Document doc, PdfFont regular) {
        doc.add(new Paragraph(
            "Tech-Tao Solutions Inc.  │  ran.tao@tech-tao.com  │  ISC Phase 2 Application")
            .setFont(regular).setFontSize(8f)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(20f)
            .setBorderTop(new SolidBorder(0.5f)));
    }

    private static String resultLabel(ComplianceResult result, boolean isFr) {
        return switch (result) {
            case PASS             -> isFr ? "CONFORME"       : "PASS";
            case FAIL             -> isFr ? "NON CONFORME"   : "FAIL";
            case INFO_NOT_AVAILABLE -> isFr ? "INFO N/D"     : "INFO N/A";
            case UNCERTAIN        -> isFr ? "INCERTAIN"      : "UNCERTAIN";
        };
    }
}
