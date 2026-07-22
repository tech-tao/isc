package com.techtao.isc.api.benchmark;

import com.techtao.isc.api.generated.model.BenchmarkResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BenchmarkServiceTest {

    @Autowired BenchmarkService benchmarkService;

    @Test
    void runBenchmark_returns46TestCases() {
        BenchmarkResult result = benchmarkService.runBenchmark();
        assertThat(result.getTotalTestCases()).isEqualTo(46);
    }

    @Test
    void runBenchmark_eo5Compliant() {
        BenchmarkResult result = benchmarkService.runBenchmark();
        assertThat(result.getSimpleRuleAccuracy()).isGreaterThanOrEqualTo(0.90);
        assertThat(result.getComplexRuleAccuracy()).isGreaterThanOrEqualTo(0.80);
        assertThat(result.getEo5Compliant()).isTrue();
    }

    @Test
    void runBenchmark_has6PackageResults() {
        BenchmarkResult result = benchmarkService.runBenchmark();
        assertThat(result.getPackageResults()).hasSize(6);
    }

    @Test
    void runBenchmark_has23RuleResults() {
        BenchmarkResult result = benchmarkService.runBenchmark();
        assertThat(result.getRuleResults()).hasSize(23);
    }
}
