package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairRiserRule implements ComplianceRule {
    private static final String ID    = "NBC-9.23.8.1-STAIR-RISER";
    private static final String REF   = "NBC 2020 9.23.8.1.";
    private static final double MAX   = 200.0;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)riser(?:\\s+height)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getStairRiserHeightMm();
        if (val != null) {
            boolean pass = val <= MAX;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.0fmm", val)).requiredValue("≤ 200mm")
                .sourcePageNumber(ctx.getAttributes().getStairRiserPage()).confidence(1.0)
                .messageEn(pass ? String.format("Stair riser %.0fmm is within maximum 200mm", val)
                               : String.format("Stair riser %.0fmm exceeds maximum 200mm", val))
                .messageFr(pass ? String.format("Contremarche %.0fmm respecte le maximum de 200mm", val)
                               : String.format("Contremarche %.0fmm dépasse le maximum de 200mm", val))
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("m".equalsIgnoreCase(m.group(2))) v *= 1000.0;
                boolean pass = v <= MAX;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.0fmm", v)).requiredValue("≤ 200mm")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Stair riser %.0fmm is within maximum 200mm", v)
                                   : String.format("Stair riser %.0fmm exceeds maximum 200mm", v))
                    .messageFr(pass ? String.format("Contremarche %.0fmm respecte le maximum de 200mm", v)
                                   : String.format("Contremarche %.0fmm dépasse le maximum de 200mm", v))
                    .build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≤ 200mm").confidence(0.0)
            .messageEn("Stair riser height not found in plans")
            .messageFr("Hauteur de contremarche non trouvée dans les plans").build();
    }
}
