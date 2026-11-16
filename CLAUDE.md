# Banking Transaction Simulator

Java console application for a college project-based evaluation (viva). Team: Resham Singh, Sheikh Aminul Sabeer, Daksh Perswal, Ramandeep Singh Bhatia.

## Tech rules
- Java 17 compatible. Compile with `--release 17`. No preview features, no records, no switch pattern matching, no `var`.
- Plain Java only: no Maven, no Gradle, no database, no external libraries.
- Console app, entry point is src/Main.java.

## Allowed building blocks
Collections Framework (HashMap, ConcurrentHashMap, ArrayList, List, Map), enums, custom exceptions, ReentrantLock, ExecutorService.

## Package structure (under src/)
model, exception, service, util. Main.java sits directly in src/.

## Code style
- Simple, beginner-readable code. We must explain every line in a viva.
- Short comments explaining WHY, especially around locks and threads.
- Meaningful names, no clever one-liners.

## Working rules
- Only change files that the current task names. Never modify other files.
- Ask before changing any existing class's public method signatures.
- Ask before changing any data structure design or class fields in already-finished classes.
- After every task, give a file-change summary: files created, files modified, files untouched.

## Build and run (Windows)
dir /s /b src\*.java > sources.txt
javac --release 17 -d out @sources.txt
java -cp out Main
