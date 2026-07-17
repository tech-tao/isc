package com.techtao.isc.rules.nbc.foundation;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class FoundationDepthRule implements ComplianceRule {
    private static final String ID    = "NBC-9.8.1.1-FOUNDATION-DEPTH";
    private static final String REF   = "NBC 2020 9.8.1.1.";
    private static final double MIN_M = 1.2;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)(?:foundation|footing)\\s+depth[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getFoundationDepthM();
        if (val != null) {
            boolean pass = val >= MIN_M;
            String valFr = String.format("%.3f", val).replace('.', ',') + "m";
            return RuleCheckResult.builder()
                .ruleId(ID).result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL)
                .nbcReference(REF).actualValue(String.format("%.3fm", val))
                .requiredValue("≥ 1.2m").sourcePageNumber(ctx.getAttributes().getFoundationDepthPage())
                .confidence(1.0)
                .messageEn(pass
                    ? String.format("Foundation depth %.3fm meets minimum 1.200m", val)
                    : String.format("Foundation depth %.3fm is below minimum 1.200m", val))
                .messageFr(pass
                    ? "Profondeur de fondation " + valFr + " respecte le minimum de 1,200m"
                    : "Profondeur de fondation " + valFr + " est inférieure au minimum de 1,200m")
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN_M;
                String valFr = String.format("%.3f", v).replace('.', ',') + "m";
                return RuleCheckResult.builder()
                    .ruleId(ID).result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL)
                    .nbcReference(REF).actualValue(String.format("%.3fm", v))
                    .requiredValue("≥ 1.2m").sourcePageNumber(page.getPageNumber())
                    .confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass
                        ? String.format("Foundation depth %.3fm meets minimum 1.200m", v)
                        : String.format("Foundation depth %.3fm is below minimum 1.200m", v))
                    .messageFr(pass
                        ? "Profondeur de fondation " + valFr + " respecte le minimum de 1,200m"
                        : "Profondeur de fondation " + valFr + " est inférieure au minimum de 1,200m")
                    .build();
            }
        }
        return RuleCheckResult.builder()
            .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
            .requiredValue("≥ 1.2m").confidence(0.0)
            .messageEn("Foundation depth not found in plans")
            .messageFr("Profondeur de fondation non trouvée dans les plans").build();
    }
}
