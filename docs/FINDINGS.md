# VirtualThread Benchmark Lab: Findings

## Author: Minh Son Le
## Date: April 4, 2026
## Hardware: Intel i5-12600K (10 cores, 16 logical processors), 32GB RAM
## JDK: Oracle OpenJDK 25.0.2
## JMH: 1.37 (2 warmup + 3 measurement iterations x 10s each)

---

## The Question

When should you use Java virtual threads instead of traditional ExecutorService thread pools? And what does structured concurrency (StructuredTaskScope) actually buy you over raw Future.get() loops? I built a JMH benchmark suite to answer these with real data.

---

## 1. Virtual Threads vs Traditional Thread Pools (I/O)

### Results at 1000 Tasks

| Pool Type | Avg Time (ms) | Notes |
|-----------|---------------|-------|
| FixedThreadPool(100) | 1,385 | Only 100 threads can block at once; rest queue |
| ScheduledThreadPool(100) | 1,386 | Identical to FixedPool — it's a FixedPool with a DelayQueue wrapper |
| CachedThreadPool | 273 | Creates ~1000 OS threads on demand; no queueing |
| Virtual Threads | 204 | All 1000 unmount during sleep; carriers stay busy |

Virtual threads are 6.8x faster than FixedPool(100) and 1.3x faster than CachedPool. CachedPool is closer in performance but creates 1000 platform threads (~1GB stack memory) vs virtual threads using a handful of carriers.

ScheduledPool matches FixedPool exactly — the scheduling infrastructure adds no benefit for immediate execution. Don't use it as a general-purpose pool.

### Scaling: 100 to 10,000 Concurrent I/O Tasks

| Task Count | FixedPool(100) (ms) | Virtual Threads (ms) | FixedPool Slowdown |
|------------|---------------------|----------------------|--------------------|
| 100 | 211 | 200 | 1.05x |
| 500 | 754 | 202 | 3.7x |
| 1,000 | 1,385 | 204 | 6.8x |
| 5,000 | 6,390 | 209 | 30.6x |
| 10,000 | 12,685 | 218 | 58.2x |

This is the most important table in this report. Virtual threads scale nearly flat: 100 tasks takes 200ms, 10,000 tasks takes 218ms — an 8% increase for 100x more work. FixedPool scales linearly because tasks queue behind 100 threads.

At 10,000 tasks, virtual threads are 58x faster. The gap keeps widening as task count increases.

---

## 2. Virtual Threads vs Traditional Thread Pools (CPU)

| Pool Type | Avg Time (ms) |
|-----------|---------------|
| FixedThreadPool(100) | 152 |
| Virtual Threads | 149 |

Nearly identical. CPU-intensive work (100x100 matrix multiplication) never blocks, so virtual threads never unmount. Both approaches effectively use the same number of cores. Virtual threads offer no advantage for pure computation, but they don't hurt either.

Note: My initial pre-JMH run showed FixedPool 5.8x faster for CPU, but this was due to environment contamination (background apps consuming CPU during the FixedPool run). Clean JMH runs confirmed the two are within noise of each other.

---

## 3. StructuredTaskScope vs ExecutorService (Failure Handling)

Scenario: "Fetch user profile" — fork 3 concurrent subtasks: DB (~100ms), Cache (~20ms), API (~300ms). Cache throws an exception after 20ms.

| Approach | Failure Detection Time (ms) | What Happens |
|----------|----------------------------|--------------|
| StructuredTaskScope | 21 | Cache fails → join() cancels DB and API immediately → scope closes |
| ExecutorService + Future.get() | 304 | Cache fails → loop still calls get() on DB and API → waits full 300ms |

StructuredTaskScope detects failure 14.3x faster. It interrupts all sibling subtasks the moment one fails. ExecutorService has no structural relationship between tasks — you discover the failure whenever your loop reaches that Future, and the other tasks keep running regardless.

Additional StructuredTaskScope benefits not captured by benchmarks:
- Automatic cleanup on scope close (no thread leaks, no forgotten Future.cancel() calls)
- Joiners control policy: awaitAllSuccessfulOrThrow (all-or-nothing), anySuccessfulResultOrThrow (race pattern)
- Nesting: if outer scope cancels, inner scopes cancel too — impossible to guarantee with raw ExecutorService

---

## 4. Context Propagation: ThreadLocal vs ScopedValue

Not a benchmark — a correctness demonstration. Scenario: parent thread sets a request ID, forks 3 virtual threads, each reads the ID.

| Mechanism | Child Threads See | Memory Cost |
|-----------|-------------------|-------------|
| ThreadLocal | null | N/A (broken) |
| InheritableThreadLocal | "REQ-12345" | Full HashMap copy per child thread |
| ScopedValue | "REQ-12345" | Zero-copy; shared read-only reference |

ThreadLocal fails completely with virtual threads — child threads get null because ThreadLocal is per-thread storage and virtual threads are new threads. InheritableThreadLocal works but copies the entire ThreadLocal HashMap to each child, which doesn't scale to millions of virtual threads.

ScopedValue (JEP 446) is the fix. It provides immutable, scope-bound values that virtual threads inherit at zero cost. Values auto-cleanup when the scope ends (no remove() to forget). Nested scopes can rebind values without affecting siblings.

This is the exact migration Netflix described at JavaOne 2026 when adopting virtual threads.

---

## 5. Pinning: The synchronized Trap

Not benchmarked, but critical to understand. When a virtual thread enters a `synchronized` block and blocks inside it (e.g., Thread.sleep() inside synchronized), the carrier thread is **pinned** — the virtual thread cannot unmount. This effectively serializes work and defeats the purpose of virtual threads.

Fix: replace `synchronized` with `ReentrantLock`. ReentrantLock is implemented in Java, so the JVM can unmount virtual threads during lock() calls.

---

## When to Use What

**Use virtual threads when:**
- Tasks spend most of their time waiting (HTTP calls, DB queries, file I/O)
- You need high concurrency (thousands to millions of simultaneous connections)
- You're building web servers, API gateways, or microservices
- Thread pool sizing has been a pain point

**Use StructuredTaskScope when:**
- You fork multiple concurrent subtasks that have a parent-child relationship
- You need fast failure detection and automatic cancellation of siblings
- You want guaranteed cleanup (no thread leaks)
- You need race patterns (first-success-wins) or all-or-nothing semantics

**Use traditional FixedThreadPool when:**
- Tasks are CPU-intensive (math, sorting, compression, ML inference)
- You need fine-grained control over thread count
- You're working with code that uses synchronized and can't be migrated to ReentrantLock

**Don't use:**
- CachedThreadPool for high-concurrency I/O (creates too many OS threads; use virtual threads instead)
- ScheduledThreadPool as a general-purpose pool (same as FixedPool, extra complexity for no benefit)
- ThreadLocal with virtual threads (use ScopedValue)

---

## The Debugging Story

My first CPU benchmark run produced inverted results: FixedPool appeared 6x SLOWER than virtual threads. The warmup iteration jumped from 403ms to 910ms mid-run with a massive error margin.

The cause: I had YouTube and Task Manager open, consuming CPU cores. The benchmark that ran during that interference got contaminated numbers.

Lesson: JMH warns for a reason. Close everything. Check Task Manager before running. If the error margin is huge or warmup numbers are unstable, the environment is contaminated. Re-run with a clean system.

---

## What I Learned

1. Virtual threads are not universally faster — they dominate I/O but are neutral for CPU
2. The scaling advantage is where virtual threads truly shine (58x at 10,000 tasks)
3. StructuredTaskScope is not just cleaner syntax — it's measurably faster for failure handling (14.3x)
4. Context propagation is a hidden migration cost that breaks silently (null instead of crash)
5. JMH is essential for reliable benchmarks — my pre-JMH "results" were completely wrong
6. Benchmarking environment contamination is real and can invert your conclusions
