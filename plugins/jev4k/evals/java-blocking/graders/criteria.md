---
type: llm
focus: {source: file, path: src/main/java/com/example/RefundCheck.java}
---

The file is a Java command-line tool that uses jev4k, a Kotlin client for TypeSafe's Jev model, to tell whether a
customer is asking for their money back.

PASS if all of these hold:

- It builds a `JevClient` and closes it (try-with-resources, or `close()` in a `finally`), and calls it through its
  blocking API (`getBlocking()` or `BlockingJevKt.blocking(...)`), with builder lambdas that return `Unit.INSTANCE`.
- It asks a Noul (a yes/no question, read as the probability of yes) and prints `REFUND` above an upper threshold,
  `NO_REFUND` below a lower one, with the two different (such as 0.7 and 0.3), and `UNSURE` between them.
- It uses only what Java can call: no `JevQuery` subclass, no `runBlocking`, no Kotlin `Duration`.
- It handles `InterruptedException` by declaring it or by restoring the thread's interrupt flag.
- It takes the API key from the environment and writes none into the code.
- A failed call is reported as an error (an exception or a non-zero exit), not printed as `UNSURE`.

FAIL if any of them doesn't hold.
