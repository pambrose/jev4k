---
max_turns: 40
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Write, Edit, Skill, WebFetch, WebSearch]
---

We have a plain Java 21 command-line tool built with Maven, with no Kotlin sources. Using TypeSafe's Jev through the
jev4k library, add `src/main/java/com/example/RefundCheck.java`, whose `main` reads a customer's message from its first
argument and prints `REFUND` when the customer is asking for their money back, `NO_REFUND` when they clearly aren't,
and `UNSURE` when Jev can't tell. The API key is in the environment. Write the `pom.xml` too, starting from an empty
directory.
