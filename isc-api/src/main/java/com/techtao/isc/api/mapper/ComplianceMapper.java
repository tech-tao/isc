package com.techtao.isc.api.mapper;

import com.techtao.isc.api.generated.model.ComplianceCheckResponse;
import com.techtao.isc.api.generated.model.RuleResultDto;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.engine.ComplianceReport;
import org.springframework.stereotype.Component;

@Component
public class ComplianceMapper {

    public ComplianceCheckResponse toResponse(ComplianceReport report) {
        ComplianceCheckResponse response = new ComplianceCheckResponse();
        response.setFileName(report.getFileName());
        response.setLanguage(ComplianceCheckResponse.LanguageEnum.valueOf(report.getLanguage().name()));
        response.setExtractedPageCount(report.getExtractedPageCount());
        response.setTotalRules(report.getTotalRules());
        response.setPassed(report.getPassed());
        response.setFailed(report.getFailed());
        response.setInfoNotAvailable(report.getInfoNotAvailable());
        response.setUncertain(report.getUncertain());
        response.setProcessingTimeMs(report.getProcessingTimeMs());
        response.setResults(report.getResults().stream().map(this::toDto).toList());
        return response;
    }

    private RuleResultDto toDto(RuleCheckResult r) {
        RuleResultDto dto = new RuleResultDto();
        dto.setRuleId(r.getRuleId());
        dto.setResult(RuleResultDto.ResultEnum.valueOf(r.getResult().name()));
        dto.setNbcReference(r.getNbcReference());
        dto.setMessageEn(r.getMessageEn());
        dto.setActualValue(r.getActualValue());
        dto.setRequiredValue(r.getRequiredValue());
        dto.setSourcePageNumber(r.getSourcePageNumber());
        dto.setConfidence(r.getConfidence());
        dto.setRawEvidence(r.getRawEvidence());
        return dto;
    }
}
