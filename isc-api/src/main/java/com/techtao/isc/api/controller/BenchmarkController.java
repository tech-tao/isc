package com.techtao.isc.api.controller;

import com.techtao.isc.api.benchmark.BenchmarkService;
import com.techtao.isc.api.generated.api.BenchmarkApi;
import com.techtao.isc.api.generated.model.BenchmarkResult;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class BenchmarkController implements BenchmarkApi {

    private final BenchmarkService benchmarkService;

    @Override
    public ResponseEntity<BenchmarkResult> runBenchmark() {
        return ResponseEntity.ok(benchmarkService.runBenchmark());
    }
}
