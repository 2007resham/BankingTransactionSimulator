---
name: phase-4b-race-condition-demo
description: Phase 4b file created - service/RaceConditionDemo.java.
metadata:
  type: project
---

# Phase 4b: Race Condition Demo

Created `src/service/RaceConditionDemo.java` and updated `src/Main.java`.
- Implemented `RaceConditionDemo` to compare unsafe vs. safe banking operations.
- Scenario A (Lost Updates) and Scenario B (Transfers) both confirm that lack of synchronization leads to data loss (lost updates, inconsistent totals).
- Verified that `Bank` and `Account` classes correctly handle these scenarios using `ReentrantLock`.
- Successfully verified with a test harness and the main menu.
