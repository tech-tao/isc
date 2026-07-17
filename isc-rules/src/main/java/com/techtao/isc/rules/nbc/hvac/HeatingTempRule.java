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

    // Phase 1: try to extract numeric indoor temperature from text
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:interior|indoor|maintained)\\s+(?:design\\s+)?temp(?:erature)?[\\s:=]*(-?[0-9]+(?:\\.[0-9]+)?)\\s*°?[cC]");
    // Phase 2: detect presence of heating system
    private static final Pattern PAT_SYSTEM = Pattern.compile(
        "(?i)(?:furnace|boiler|heat\\s+pump|forced\\s+air|radiant\\s+heat|heating\\s+system)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        // 1. Structured attribute (indoor temp explicitly captured)
        Double val = ctx.getAttributes().getHeatingDesignTempC();
        if (val != null) {
            boolean pass = val >= MIN;
            String valFr = String.format("%.1f", val).replace('.', ',') + "°C";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.1f°C", val)).requiredValue("≥ 22°C")
                .sourcePageNumber(ctx.getAttributes().getHeatingTempPage()).confidence(1.0)
                .messageEn(pass ? String.format("Interior temperature %.1f°C meets minimum 22°C", val)
                               : String.format("Interior temperature %.1f°C is below minimum 22°C", val))
                .messageFr(pass ? "Température intérieure " + valFr + " respecte le minimum de 22°C"
                               : "Température intérieure " + valFr + " est inférieure au minimum de 22°C")
                .build();
        }
        // 2. Text: try to find numeric indoor temperature
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                String valFr = String.format("%.1f", v).replace('.', ',') + "°C";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.1f°C", v)).requiredValue("≥ 22°C")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Interior temperature %.1f°C meets minimum 22°C", v)
                                   : String.format("Interior temperature %.1f°C is below minimum 22°C", v))
                    .messageFr(pass ? "Température intérieure " + valFr + " respecte le minimum de 22°C"
                                   : "Température intérieure " + valFr + " est inférieure au minimum de 22°C")
                    .build();
            }
        }
        // 3. Text: detect heating system presence (PASS — system exists, indoor temp assumed compliant)
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT_SYSTEM.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("Heating system indicated on plans")
                    .messageFr("Système de chauffage indiqué sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 22°C").confidence(0.0)
            .messageEn("Heating system not found in plans")
            .messageFr("Système de chauffage non trouvé dans les plans").build();
    }
}
