# Load Balancer — Revolut-style Interview Plan (TDD, commit by commit)

## How the interview works

- 60–90 minutes of live coding. The interviewer reveals **one task at a time** (usually 3–4), each building on the previous. You don't know the next task, but the sequence below is the classic one for this problem.
- There is **no time for big refactors**. The trick is to make one or two small, defensible design bets early so that every later task is *additive* (new class + new test), never *restructuring*.
- Work in strict red → green cycles, but **commit only when green** — every commit compiles and passes `gradlew.bat test`. The test is always written (and seen failing) before the production code.
- Narrate invariants out loud before typing: uniqueness, capacity, "what if the pool is empty", thread safety. Revolut interviewers score the conversation as much as the code.

## The task sequence

| Task | What the interviewer asks | Time box |
|------|---------------------------|----------|
| 1 | Register backend instances: unique addresses, capacity of 10 | ~15 min |
| 2 | `get()` returns a **random** registered instance | ~15 min |
| 3 | Support **round-robin** selection | ~10 min |
| 4 | Make it safe under **concurrent** register/get | ~20 min |
| 5 (stretch) | Deregister an instance | if time |

## Design bets made up front (this is what makes it "go smooth")

1. **An instance is just a `String` address.** Don't invent a `Provider`/`Node` class until a task forces one — it never does in this sequence.
2. **`CopyOnWriteArrayList` from commit 1.** Costs nothing now, and Task 4 (thread safety) becomes almost free: reads are already safe, only `register`'s check-then-act needs `synchronized`. Say why out loud: "registration is rare, selection is hot — copy-on-write fits that profile."
3. **Put selection behind a `BalancingStrategy` interface when Task 2 arrives**, not later. One sentence justifies it: "the selection policy is the obvious axis of change." Task 3 then adds one class and zero edits to `LoadBalancer`.
4. **Inject `Random`** into the random strategy so its test is deterministic (or assert statistically — both shown below; injection is cleaner).

## Commit-by-commit walkthrough

Each commit is one red → green cycle: the test named in it is written first, run, seen red, then the minimal code makes it green.

### Task 1 — registration

**Commit 1 — `feat: register an instance`**
- Red: `LoadBalancerTest.registeredInstanceIsRetrievable` — register `"instance-1"`, assert `getInstances()` contains it.
- Green: `LoadBalancer` with `private final List<String> instances = new CopyOnWriteArrayList<>();`, `register(String address)`, and `getInstances()` returning `List.copyOf(instances)` (never leak the internal list).

**Commit 2 — `feat: reject duplicate registration`**
- Red: `duplicateRegistrationIsRejected` — register the same address twice, assert `IllegalArgumentException` on the second call.
- Green: `if (instances.contains(address)) throw ...` at the top of `register`.

**Commit 3 — `feat: enforce capacity of 10 instances`**
- Red: `registrationBeyondCapacityIsRejected` — register 10 distinct addresses fine, 11th throws `IllegalStateException`.
- Green: `private static final int MAX_INSTANCES = 10;` and a size check. Mention: capacity and duplicate checks are check-then-act — "not atomic yet, I'll fix that when concurrency comes up" (planting that flag earns points).

### Task 2 — random selection

**Commit 4 — `feat: random selection strategy`**
- Red: `RandomStrategyTest.selectsInstanceGivenBySuppliedRandom` — inject a seeded `Random` (or a stub returning a fixed int), assert the expected element is chosen. Plus `selectsOnlyRegisteredInstances` looping 100 calls over 3 instances asserting every result is one of them.
- Green:
  ```java
  public interface BalancingStrategy { String select(List<String> instances); }

  public class RandomStrategy implements BalancingStrategy {
      private final Random random;                    // injected; default ctor uses new Random()
      public String select(List<String> instances) {
          return instances.get(random.nextInt(instances.size()));
      }
  }
  ```

**Commit 5 — `feat: LoadBalancer.get() delegates to strategy`**
- Red: `LoadBalancerTest.getReturnsARegisteredInstance` and `getOnEmptyBalancerThrows` (`IllegalStateException` — always cover the empty pool before the interviewer asks).
- Green: constructor `LoadBalancer(BalancingStrategy strategy)` plus a no-arg convenience constructor defaulting to `RandomStrategy`; `get()` checks emptiness then delegates `strategy.select(instances)`.

### Task 3 — round-robin (purely additive thanks to Commit 4)

**Commit 6 — `feat: round-robin selection strategy`**
- Red: `RoundRobinStrategyTest.cyclesThroughInstancesInOrder` — over instances A, B, C, six calls yield A, B, C, A, B, C.
- Green:
  ```java
  public class RoundRobinStrategy implements BalancingStrategy {
      private final AtomicInteger position = new AtomicInteger();
      public String select(List<String> instances) {
          int index = Math.floorMod(position.getAndIncrement(), instances.size());
          return instances.get(index);
      }
  }
  ```
  `floorMod`, not `%`: `getAndIncrement()` eventually overflows negative and `%` would return a negative index. Saying this unprompted is a strong signal.
- No edits to `LoadBalancer` — construct it with `new LoadBalancer(new RoundRobinStrategy())`. Point that out.

### Task 4 — thread safety

**Commit 7 — `test+fix: concurrent duplicate registration admits exactly one`**
- Red: N threads all register the same address simultaneously (use a `CountDownLatch` start gate + `ExecutorService`); assert exactly one succeeds and pool size is 1. This *can* pass by luck — run it a few times / say it's probabilistic.
- Green: make `register` `synchronized` (contains + size + add become atomic). Reads stay lock-free on the copy-on-write list — this is the payoff of Commit 1's bet.

**Commit 8 — `test: round-robin distributes evenly under contention`**
- Red-ish (should already be green — that's the point, state it): 8 threads × 1,000 `get()` calls over 4 instances; total 8,000 divisible by 4; assert each instance was returned exactly 2,000 times (collect into a `ConcurrentHashMap<String, LongAdder>`). Exact equality holds because `AtomicInteger.getAndIncrement` hands out each index exactly once.
- If the interviewer probes further: `Random` under contention → mention `ThreadLocalRandom` as the drop-in for `RandomStrategy`.

### Task 5 (stretch) — deregistration

**Commit 9 — `feat: deregister an instance`**
- Red: `deregisteredInstanceIsNeverReturned` — register A, B; deregister A; 10 round-robin calls return only B. Also `deregisterUnknownInstanceThrows`.
- Green: `synchronized deregister(String address)` removing from the list. Round-robin keeps working because it re-reads `instances.size()` every call — no index rebuild needed. Mention the small semantic wrinkle (a removal can cause one instance to be skipped or repeated once) — acknowledging it beats hiding it.

## Final file layout

```
src/main/java/org/example/
    LoadBalancer.java          // register, deregister, get, capacity + uniqueness invariants
    BalancingStrategy.java     // String select(List<String> instances)
    RandomStrategy.java
    RoundRobinStrategy.java
src/test/java/org/example/
    LoadBalancerTest.java
    RandomStrategyTest.java
    RoundRobinStrategyTest.java
    LoadBalancerConcurrencyTest.java
```

## Rehearsal loop

```
cd load-balancer
gradlew.bat test                                              # all tests
gradlew.bat test --tests "org.example.LoadBalancerTest"       # one class
```

Rehearse the whole sequence in under 60 minutes: write the test, watch it fail, make it pass, commit, move on. If a cycle takes more than ~7 minutes, the step is too big — split it.

## Pitfalls to not trip on live

- Returning the internal mutable list from `getInstances()` — always `List.copyOf`.
- `%` instead of `Math.floorMod` on an ever-incrementing counter.
- Forgetting the empty-pool case in `get()` — it *will* be asked.
- Testing randomness by exact sequence without injecting the `Random` — flaky test, awkward moment.
- "Fixing" thread safety with `synchronized` on `get()` — kills the hot path; the copy-on-write + atomic-counter answer is both simpler and faster.
