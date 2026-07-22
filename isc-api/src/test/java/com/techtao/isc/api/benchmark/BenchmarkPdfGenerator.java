package com.techtao.isc.api.benchmark;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class BenchmarkPdfGenerator {

    public static void main(String[] args) throws IOException {
        String out = "isc-api/src/main/resources/benchmark/pdfs";
        new File(out).mkdirs();

        generate(out, "structural-benchmark.pdf", List.of(
            "live load: 1.9 kPa snow load: 2.5 kPa",
            "construction materials wood frame"
        ));
        generate(out, "foundation-benchmark.pdf", List.of(
            "foundation depth: 1.350m",
            "foundation depth: 0.800m"
        ));
        generate(out, "roofing-benchmark.pdf", List.of(
            "roof slope: 15.00 degrees",
            "roof slope: 5.00 degrees",
            "roof overhang: 0.450m",
            "roof overhang: 0.750m",
            "roof drain installed",
            "flat membrane roof system"
        ));
        generate(out, "fire-benchmark.pdf", List.of(
            "fire resistance rating 45 min",
            "wood frame construction",
            "fire separation between garage and house",
            "open plan floor layout",
            "smoke detector on each floor",
            "window and door schedule",
            "carbon monoxide alarm installed",
            "electrical panel location",
            "egress opening: 0.420 m2",
            "egress opening: 0.280 m2"
        ));
        generate(out, "exit-benchmark.pdf", List.of(
            "corridor height: 2.100m clear",
            "corridor height: 1.800m clear",
            "two exits provided on each level",
            "mechanical room location",
            "exit width: 0.950m",
            "exit width: 0.750m",
            "guard height: 1.070m",
            "guard height: 0.800m",
            "handrail provided both sides",
            "metal balustrade installed",
            "stair headroom: 2.050m",
            "stair headroom: 1.950m",
            "riser height: 180mm",
            "riser height: 220mm",
            "tread depth: 250mm",
            "tread depth: 210mm",
            "stair width: 0.900m",
            "stair width: 0.800m"
        ));
        generate(out, "hvac-benchmark.pdf", List.of(
            "bathroom ventilation: 30.0 L/s",
            "bathroom ventilation: 20.0 L/s",
            "indoor temperature: 22.5 C",
            "indoor temperature: 18.0 C",
            "mechanical ventilation system installed",
            "plumbing fixture schedule"
        ));
        System.out.println("Done — 6 PDFs generated in " + out);
    }

    private static void generate(String dir, String name, List<String> pages) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            for (String text : pages) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    cs.newLineAtOffset(50, 700);
                    cs.showText(text);
                    cs.endText();
                }
            }
            doc.save(dir + "/" + name);
            System.out.println("  " + name + " (" + pages.size() + " pages)");
        }
    }
}
