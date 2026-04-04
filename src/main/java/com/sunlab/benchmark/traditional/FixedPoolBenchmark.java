package com.sunlab.benchmark.traditional;
import com.sunlab.benchmark.workloads.CpuWorkLoad;
import com.sunlab.benchmark.workloads.IoWorkload;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;


@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 2)
@Measurement(iterations = 3)
@Fork(1)
public class FixedPoolBenchmark {
    @Param({"100", "500", "1000", "5000", "10000"})
    int taskCount;

    @Benchmark
    public void ioWorkLoad_fixedPool(Blackhole blackHole){
        ExecutorService es = Executors.newFixedThreadPool(100);
        List<Future<String>> futureArray = new ArrayList<>();
        for (int i = 0; i < taskCount; i++) {
            futureArray.add(es.submit(()-> new IoWorkload().works()));
        }

        for (Future<String> f: futureArray) {
                try {
                    //it tells JMH "I'm using this result" without the overhead of printing.
                    blackHole.consume(f.get());
                } catch (InterruptedException | ExecutionException e) {
                    throw new RuntimeException(e);
                }
            }

            es.shutdown();
        }

    @Benchmark
    public void cpuWorkload_fixedPool(Blackhole bh) {
        ExecutorService es = Executors.newFixedThreadPool(100);
        List<Future<double[][]>> futures = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            futures.add(es.submit(() -> new CpuWorkLoad().works()));
        }
        for (Future<double[][]> f : futures) {
            try {
                bh.consume(f.get());
            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException(e);
            }
        }
        es.shutdown();
    }
    }


