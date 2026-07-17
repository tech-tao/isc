package com.techtao.isc.rules.nbc.structural;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SnowLoadRule implements ComplianceRule {
    private static final String ID  = "NBC-9.5.2.1-SNOW-LOAD";
    private static final String REF = "NBC 2020 9.5.2.1.";
    private static final Pattern PAT = Pattern.compile("(?i)snow\\s+load");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder()
                    .ruleId(ID).result(ComplianceResult.PASS).nbcReference(REF)
                    .messageEn("Snow load specification found on plans")
                    .messageFr("Charge de neige indiquée sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder()
            .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
            .messageEn("Snow load specification not found in plans")
            .messageFr("Charge de neige non trouvée dans les plans")
            .confidence(0.0).build();
    }
}
