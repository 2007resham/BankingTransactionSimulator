---
name: phase-4-concurrency-demo
description: Phase 4 file created - service/ConcurrencyDemo.java.
metadata:
  type: project
---

# Phase 4: Concurrency Demo

Created `src/service/ConcurrencyDemo.java`.
- Implemented `run()` method simulating 200 concurrent tasks across 4 accounts using a thread pool.
- Validated thread safety with atomic counters and account-level locking.
- Implemented CONSISTENCY CHECKS 1 (total bank money) and 2 (per-account balance verification) to prove the banking system maintains consistency under heavy concurrent load.
- Updated `src/Main.java` to invoke the concurrency demo via option 7.
- Verified successful compilation and execution with a test harness.
- All consistency checks passed.
