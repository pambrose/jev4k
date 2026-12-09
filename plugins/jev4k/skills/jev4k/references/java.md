# Calling jev4k from Java

Docs: [Installation](https://jev4k.com/getting-started/installation/#calling-jev4k-from-java).

Java uses the inline builders through the blocking API, `jev.getBlocking()`. Each lambda returns `Unit.INSTANCE`:

<!-- snippet: JavaInterop.java:basics -->
```java
JevClient jev = new JevClient(builder -> {
    builder.setApiKey(System.getenv("TYPESAFE_API_KEY"));
    return Unit.INSTANCE;
});

JevResult r = jev.getBlocking().query("The payout failed again and I need this fixed today.", null, qb -> {
    qb.noul("urgent", "Does this message convey urgency?");
    return Unit.INSTANCE;
});

double urgency = r.noul("urgent").getNoul();
```

Per-call options, and the blocking calls for any `JevApi`, come from `BlockingJevKt.blocking` and
`JevCallOptionsKt.withOptions`. Every blocking call declares `InterruptedException`:

<!-- snippet: JavaInterop.java:per-call -->
```java
JevCallOptions fast = new JevCallOptions(options -> {
    options.setTimeoutMillis(2_000L);
    options.getHeaders().put("X-Trace-Id", "ticket-4711");
    return Unit.INSTANCE;
});
BlockingJev blocking = BlockingJevKt.blocking(JevCallOptionsKt.withOptions(api, fast));

try {
    ModelList models = blocking.models();
    JevResult r = blocking.query("The payout failed again.", qb -> {
        qb.noul("urgent", "Does this message convey urgency?");
        return Unit.INSTANCE;
    });
    System.out.println(models.size() + " models, request " + models.getRequestId());
    return r.noul("urgent").getNoul();
} catch (JevRateLimitException e) {
    Long waitMillis = e.getRetryAfterMillis();
    System.out.println("Rate limited; retry after " + waitMillis + " ms");
    return Double.NaN;
} catch (InterruptedException e) {
    Thread.currentThread().interrupt();
    return Double.NaN;
}
```

- **Settings of Kotlin's `Duration` type have millisecond twins:** `setTimeoutMillis` on the builders,
  `JevDefaults.TIMEOUT_MILLIS`, `RetryPolicy`'s `with…Millis` methods (`new RetryPolicy()` has every default; its full
  constructor is Kotlin-only), and `JevRateLimitException.getRetryAfterMillis()`.
- **Out of reach from Java:** declaring a typed `JevQuery` (one declared in Kotlin can still be passed to `ask`), a
  `@Serializable` state (pass a `String` or a `JsonElement`), `choice<E>()` and `enumChoice<E>()`. For an enum Choice,
  build a `ChoiceQuestion` with the option keys and add it with `qb.question(id, question)`; read the answer with
  `result.choice(id)`, keyed by option string.
- **Collections a built object hands out are read-only;** their mutators throw `UnsupportedOperationException`. Set
  headers on the builder before it builds.
- **Testing helpers** are `TestingKt.jevResult(...)` and `TestingKt.jevApiException(...)`.
