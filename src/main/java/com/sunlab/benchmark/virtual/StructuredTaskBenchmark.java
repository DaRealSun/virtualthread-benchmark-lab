package com.sunlab.benchmark.virtual;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

//The scenario: "Fetch user profile" that forks 3 subtasks concurrently.
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 2)
@Measurement(iterations = 3)
@Fork(1)
public class StructuredTaskBenchmark {
    private static String fetchFromAPI() throws InterruptedException {
        Thread.sleep(300);
        return "API calls";
    }

    private static String fetchFromCache() throws InterruptedException{
        Thread.sleep(20);
        return "Cache calls";
    }
    private static String fetchFromCacheFailing() throws InterruptedException {
        Thread.sleep(20);
        throw new RuntimeException("Cache is down");
    }
    private static String fetchFromDB() throws InterruptedException{
        Thread.sleep(100);
        return "DB calls";
    }


    @Benchmark
    public void happyPath_structured (Blackhole bh) throws InterruptedException {
        try(var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.awaitAllSuccessfulOrThrow())){
            StructuredTaskScope.Subtask<String> dbResult    = scope.fork(() -> fetchFromDB());
            StructuredTaskScope.Subtask<String> cacheResult = scope.fork(() -> fetchFromCache());
            StructuredTaskScope.Subtask<String> apiResult   = scope.fork(() -> fetchFromAPI());
            scope.join();

            bh.consume(dbResult.get());
            bh.consume(apiResult.get());
            bh.consume(cacheResult.get());

        }
    }

    @Benchmark
    public void failurePath_executorService(Blackhole bh){
        ExecutorService es = Executors.newFixedThreadPool(3);
        List<Future<String>> futures = new ArrayList<>();

        futures.add(es.submit(() -> fetchFromDB()));
        futures.add(es.submit(() -> fetchFromCacheFailing()));
        futures.add(es.submit(() -> fetchFromAPI()));


        for (Future<String> future : futures) {
            try {
                bh.consume(future.get());
            } catch (InterruptedException | ExecutionException e) {
                bh.consume(e);  // consume, don't rethrow
            }
        }
        es.shutdown();
    }
    @Benchmark
    public void failurePath_structured(Blackhole bh) {
        try(var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.awaitAllSuccessfulOrThrow())){
            StructuredTaskScope.Subtask<String> cacheResult = scope.fork(()->fetchFromCacheFailing());
            StructuredTaskScope.Subtask<String> apiResult = scope.fork(()->fetchFromAPI());
            StructuredTaskScope.Subtask<String> dbResult = scope.fork(()->fetchFromDB());

            try {
                scope.join();
                bh.consume(cacheResult.get());
                bh.consume(apiResult.get());
                bh.consume(dbResult.get());
            } catch (InterruptedException | StructuredTaskScope.FailedException e) {
                bh.consume(e);  // this is the expected path — failure detected fast
            }
        }
    }
}

