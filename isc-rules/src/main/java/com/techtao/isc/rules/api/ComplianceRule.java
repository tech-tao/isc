package com.techtao.isc.rules.api;

public interface ComplianceRule {
    String getRuleId();
    RuleCheckResult check(CheckContext ctx);
}
