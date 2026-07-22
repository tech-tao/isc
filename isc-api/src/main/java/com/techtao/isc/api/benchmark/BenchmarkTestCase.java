package com.techtao.isc.api.benchmark;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BenchmarkTestCase {
    String pdfFile;
    int pageIndex;
    String ruleId;
    String expectedResult;
    String category;
    String pkg;
}
