package com.techtao.isc.api.benchmark;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BenchmarkTestCase {
    private String pdfFile;
    private int pageIndex;
    private String ruleId;
    private String expectedResult;
    private String category;
    private String pkg;
}
