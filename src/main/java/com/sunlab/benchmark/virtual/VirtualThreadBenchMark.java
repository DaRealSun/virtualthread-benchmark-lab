package com.sunlab.benchmark.virtual;

import com.sunlab.benchmark.workloads.CpuWorkLoad;
import com.sunlab.benchmark.workloads.IoWorkload;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.annotations.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 2)
@Measurement(iterations = 3)
@Fork(1)

public class VirtualThreadBenchMark {
    @Param({"100", "500", "1000", "5000", "10000"})
    int taskCount;

    @Benchmark
    public void ioWorkLoad_virtual(Blackhole bh){
        ExecutorService es = Executors.newVirtualThreadPerTaskExecutor();
        List<Future<String>> futures = new ArrayList<>();
        for (int i = 0; i < taskCount; i++) {
            futures.add(es.submit(()->new IoWorkload().works()));
        }
        for (Future<String> result: futures){
            try {
                bh.consume(result.get());
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            } catch (ExecutionException e) {
                throw new RuntimeException(e);
            }
        }
        es.shutdown();

    }

    @Benchmark
    public void cpuWorkLoad_virtual(Blackhole bh){
        ExecutorService es = Executors.newVirtualThreadPerTaskExecutor();
        List<Future<double[][]>> futures = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            futures.add(es.submit(()-> new CpuWorkLoad().works()));
        }
        for(Future<double[][]> f: futures){
            try {
                bh.consume(f.get());
            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
