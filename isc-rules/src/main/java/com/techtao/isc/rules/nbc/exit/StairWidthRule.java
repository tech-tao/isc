package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairWidthRule implements ComplianceRule {
    private static final String ID   = "NBC-9.8.4.1-STAIR-WIDTH";
    private static final String REF  = "NBC 2020 9.8.4.1.";
    private static final double MIN  = 0.86;
    private static final Pattern PAT = Pattern.compile(
        "(?i)stair(?:case)?\\s+width[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getStairWidthM();
        if (val != null) {
            boolean pass = val >= MIN;
            String valFr = String.format("%.3f", val).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.860m")
                .sourcePageNumber(ctx.getAttributes().getStairWidthPage()).confidence(1.0)
                .messageEn(pass ? String.format("Stair width %.3fm meets minimum 0.860m", val)
                               : String.format("Stair width %.3fm is below minimum 0.860m", val))
                .messageFr(pass ? "Largeur d'escalier " + valFr + " respecte le minimum de 0,860m"
                               : "Largeur d'escalier " + valFr + " est inférieure au minimum de 0,860m")
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
                boolean pass = v >= MIN;
                String valFr = String.format("%.3f", v).replace('.', ',') + "m";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.860m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Stair width %.3fm meets minimum 0.860m", v)
                                   : String.format("Stair width %.3fm is below minimum 0.860m", v))
                    .messageFr(pass ? "Largeur d'escalier " + valFr + " respecte le minimum de 0,860m"
                                   : "Largeur d'escalier " + valFr + " est inférieure au minimum de 0,860m")
                    .build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 0.860m").confidence(0.0)
            .messageEn("Stair width not found in plans")
            .messageFr("Largeur d'escalier non trouvée dans les plans").build();
    }
}
