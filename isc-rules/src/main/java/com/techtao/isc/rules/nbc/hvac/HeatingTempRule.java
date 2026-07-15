package com.techtao.isc.rules.nbc.hvac;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class HeatingTempRule implements ComplianceRule {
    private static final String ID   = "NBC-9.32.1.1-HEATING-TEMP";
    private static final String REF  = "NBC 2020 9.32.1.1.";
    private static final double MIN  = 22.0;
    private static final Pattern PAT = Pattern.compile(
        "(?i)heating\\s+(?:design\\s+)?temp(?:erature)?[\\s:=]*(-?[0-9]+(?:\\.[0-9]+)?)\\s*°?[cC]");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getHeatingDesignTempC();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.1f°C", val)).requiredValue("≥ 22°C")
                .sourcePageNumber(ctx.getAttributes().getHeatingTempPage()).confidence(1.0)
                .messageEn(pass ? String.format("Heating design temperature %.1f°C meets minimum 22°C", val)
                               : String.format("Heating design temperature %.1f°C is below minimum 22°C", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.1f°C", v)).requiredValue("≥ 22°C")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Heating design temperature %.1f°C meets minimum 22°C", v)
                                   : String.format("Heating design temperature %.1f°C is below minimum 22°C", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 22°C").confidence(0.0)
            .messageEn("Heating design temperature not found in plans").build();
    }
}
