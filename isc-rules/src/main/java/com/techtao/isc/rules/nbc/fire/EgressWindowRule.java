package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class EgressWindowRule implements ComplianceRule {
    private static final String ID    = "NBC-9.10.14.1-EGRESS-WINDOW";
    private static final String REF   = "NBC 2020 9.10.14.1.";
    private static final double MIN   = 0.35;
    private static final Pattern P_AREA = Pattern.compile(
        "(?i)egress\\s+opening[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m[²2]");
    private static final Pattern P_WIN  = Pattern.compile("(?i)egress\\s+window");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double area = ctx.getAttributes().getEgressOpeningM2();
        if (area != null) {
            boolean pass = area >= MIN;
            String areaFr = String.format("%.3f", area).replace('.', ',') + "m²";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm²", area)).requiredValue("≥ 0.35m²")
                .sourcePageNumber(ctx.getAttributes().getEgressOpeningPage()).confidence(1.0)
                .messageEn(pass ? String.format("Egress opening %.3fm² meets minimum 0.35m²", area)
                               : String.format("Egress opening %.3fm² is below minimum 0.35m²", area))
                .messageFr(pass ? "Fenêtre de sortie " + areaFr + " respecte le minimum de 0,35m²"
                               : "Fenêtre de sortie " + areaFr + " est inférieure au minimum de 0,35m²").build();
        }
        Boolean win = ctx.getAttributes().getEgressWindow();
        if (win != null) {
            return RuleCheckResult.builder().ruleId(ID)
                .result(win ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .requiredValue("≥ 0.35m²").sourcePageNumber(ctx.getAttributes().getEgressWindowPage())
                .confidence(0.7)
                .messageEn(win ? "Egress window indicated on plans" : "Egress window not indicated")
                .messageFr(win ? "Fenêtre de sortie de secours indiquée sur les plans"
                               : "Fenêtre de sortie de secours non indiquée sur les plans").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = P_AREA.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                String areaFr = String.format("%.3f", v).replace('.', ',') + "m²";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm²", v)).requiredValue("≥ 0.35m²")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Egress opening %.3fm² meets minimum 0.35m²", v)
                                   : String.format("Egress opening %.3fm² is below minimum 0.35m²", v))
                    .messageFr(pass ? "Fenêtre de sortie " + areaFr + " respecte le minimum de 0,35m²"
                                   : "Fenêtre de sortie " + areaFr + " est inférieure au minimum de 0,35m²").build();
            }
            Matcher mw = P_WIN.matcher(page.getText());
            if (mw.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("Egress window indicated on plans")
                    .messageFr("Fenêtre de sortie de secours indiquée sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(mw.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 0.35m²").confidence(0.0)
            .messageEn("Egress window information not found in plans")
            .messageFr("Fenêtre de sortie de secours non trouvée dans les plans").build();
    }
}
