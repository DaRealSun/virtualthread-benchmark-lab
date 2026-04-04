# VirtualThread Benchmark Lab

JMH benchmark suite comparing Java virtual threads vs traditional ExecutorService thread pools across I/O-bound, CPU-bound, and structured concurrency workloads. Includes context propagation demos (ThreadLocal vs ScopedValue).

## Key Results

| Benchmark | Result |
|-----------|--------|
| I/O (1000 tasks): FixedPool vs Virtual | 1,385ms vs 204ms — **Virtual 6.8x faster** |
| I/O scaling (10,000 tasks) | FixedPool 12,685ms vs Virtual 218ms — **58x faster** |
| CPU (1000 tasks) | FixedPool 152ms vs Virtual 149ms — **Nearly identical** |
| Failure detection: StructuredTaskScope vs ExecutorService | 21ms vs 304ms — **14.3x faster** |
| Context propagation: ThreadLocal in virtual threads | **Broken** (null) — use ScopedValue |

See [docs/FINDINGS.md](docs/FINDINGS.md) for full analysis and detailed breakdowns.

## Hardware

- Intel i5-12600K (10 cores, 16 logical processors), 32GB RAM
- Oracle OpenJDK 25.0.2
- JMH 1.37

## Project Structure

```
virtualthread-benchmark-lab/
├── src/main/java/com/sunlab/benchmark/
│   ├── workloads/
│   │   ├── IoWorkload.java              (Thread.sleep 50-200ms — simulates HTTP call)
│   │   └── CpuWorkLoad.java             (100x100 matrix multiply — pure computation)
│   ├── traditional/
│   │   ├── FixedPoolBenchmark.java       (newFixedThreadPool — baseline)
│   │   ├── CachedPoolBenchmark.java      (newCachedThreadPool — unlimited threads)
│   │   └── ScheduledPoolBenchMark.java   (newScheduledThreadPool — scheduled execution)
│   ├── virtual/
│   │   ├── VirtualThreadBenchMark.java   (newVirtualThreadPerTaskExecutor)
│   │   └── StructuredTaskBenchmark.java  (StructuredTaskScope — failure handling)
│   └── context/
│       ├── ThreadLocalContext.java        (Demonstrates ThreadLocal failure with virtual threads)
│       └── ScopedValueContext.java        (Demonstrates ScopedValue fix)
├── results/                               (Raw JMH output from each run)
├── docs/
│   └── FINDINGS.md                        (Detailed analysis)
└── README.md
```

## How to Run

```bash
# Build
mvn clean package -DskipTests

# Run all benchmarks
java --enable-preview -jar target/benchmarks.jar

# Run specific benchmarks
java --enable-preview -jar target/benchmarks.jar ioWorkLoad        # I/O only
java --enable-preview -jar target/benchmarks.jar cpuWorkLoad       # CPU only
java --enable-preview -jar target/benchmarks.jar StructuredTask    # Structured concurrency
java --enable-preview -jar target/benchmarks.jar CachedPool        # CachedThreadPool
java --enable-preview -jar target/benchmarks.jar ScheduledPool     # ScheduledThreadPool

# Run context propagation demos (not benchmarks — prints to console)
java --enable-preview -cp target/classes com.sunlab.benchmark.context.ThreadLocalContext
java --enable-preview -cp target/classes com.sunlab.benchmark.context.ScopedValueContext
```

## What This Project Demonstrates

1. **Virtual threads vs thread pools** — When to use which, backed by JMH data across I/O and CPU workloads
2. **Scaling behavior** — Virtual threads scale flat (8% at 100x load); FixedPool scales linearly
3. **StructuredTaskScope** — Measurably faster failure detection (14.3x) with automatic cleanup
4. **Context propagation** — ThreadLocal breaks with virtual threads; ScopedValue is the migration path
5. **Benchmarking discipline** — Environment contamination, JMH methodology, and the importance of clean runs

## References

- [JEP 444: Virtual Threads](https://openjdk.org/jeps/444)
- [JEP 505: Structured Concurrency](https://openjdk.org/jeps/505)
- [JEP 446: Scoped Values](https://openjdk.org/jeps/446)
- [JMH (Java Microbenchmark Harness)](https://github.com/openjdk/jmh)

## Author

Minh Son Le — Java Developer | Building toward Oracle
