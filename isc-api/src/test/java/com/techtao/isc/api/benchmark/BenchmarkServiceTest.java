package com.techtao.isc.api.benchmark;

import com.techtao.isc.api.generated.model.BenchmarkResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BenchmarkServiceTest {

    @Autowired BenchmarkService benchmarkService;

    private BenchmarkResult result;

    @BeforeAll
    void setUp() {
        result = benchmarkService.runBenchmark();
    }

    @Test
    void returns46TestCases() {
        assertThat(result.getTotalTestCases()).isEqualTo(46);
    }

    @Test
    void eo5Compliant() {
        assertThat(result.getSimpleRuleAccuracy()).isGreaterThanOrEqualTo(0.90);
        assertThat(result.getComplexRuleAccuracy()).isGreaterThanOrEqualTo(0.80);
        assertThat(result.getEo5Compliant()).isTrue();
    }

    @Test
    void has6PackageResults() {
        assertThat(result.getPackageResults()).hasSize(6);
    }

    @Test
    void has23RuleResults() {
        assertThat(result.getRuleResults()).hasSize(23);
    }
}
