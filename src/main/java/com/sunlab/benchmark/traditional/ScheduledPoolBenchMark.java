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
public class ScheduledPoolBenchMark {

    @Benchmark
    public void ioWorkLoad_schedulePool(Blackhole blackHole){
        ScheduledThreadPoolExecutor es = new ScheduledThreadPoolExecutor(100);
        List<Future<String>> futureArray = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            futureArray.add((es).schedule(()-> new IoWorkload().works(), 0, TimeUnit.MILLISECONDS));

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
    public void cpuWorkload_schedulePool(Blackhole bh) {
        ScheduledThreadPoolExecutor es = new ScheduledThreadPoolExecutor(100);
        List<Future<double[][]>> futures = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            futures.add(es.schedule(()-> new CpuWorkLoad().works(),0,TimeUnit.MILLISECONDS));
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

