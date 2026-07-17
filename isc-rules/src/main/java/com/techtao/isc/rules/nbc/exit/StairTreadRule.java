package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairTreadRule implements ComplianceRule {
    private static final String ID    = "NBC-9.23.8.2-STAIR-TREAD";
    private static final String REF   = "NBC 2020 9.23.8.2.";
    private static final double MIN   = 235.0;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)tread(?:\\s+depth)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getStairTreadDepthMm();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.0fmm", val)).requiredValue("≥ 235mm")
                .sourcePageNumber(ctx.getAttributes().getStairTreadPage()).confidence(1.0)
                .messageEn(pass ? String.format("Stair tread %.0fmm meets minimum 235mm", val)
                               : String.format("Stair tread %.0fmm is below minimum 235mm", val))
                .messageFr(pass ? String.format("Profondeur de giron %.0fmm respecte le minimum de 235mm", val)
                               : String.format("Profondeur de giron %.0fmm est inférieure au minimum de 235mm", val))
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("m".equalsIgnoreCase(m.group(2))) v *= 1000.0;
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.0fmm", v)).requiredValue("≥ 235mm")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Stair tread %.0fmm meets minimum 235mm", v)
                                   : String.format("Stair tread %.0fmm is below minimum 235mm", v))
                    .messageFr(pass ? String.format("Profondeur de giron %.0fmm respecte le minimum de 235mm", v)
                                   : String.format("Profondeur de giron %.0fmm est inférieure au minimum de 235mm", v))
                    .build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 235mm").confidence(0.0)
            .messageEn("Stair tread depth not found in plans")
            .messageFr("Profondeur de giron non trouvée dans les plans").build();
    }
}
