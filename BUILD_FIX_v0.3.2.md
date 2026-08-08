# META//TRACE v0.3.2 build repair

Source: supplied GitHub Actions logs `logs_84785528411.zip`.

## Root cause
`MetadataScanner.inspectFile()` used:

```kotlin
runCatching { openFileDescriptor(...)?.use { it.statSize } }.getOrDefault(-1L)
```

Because the safe-call makes the successful result `Long?`, `Result.getOrDefault(-1L)` still returns `Long?`.
The target variable is a non-null `Long`, so Kotlin correctly rejected the assignment.

## Repair
The fallback now uses:

```kotlin
runCatching { openFileDescriptor(...)?.use { it.statSize } }.getOrNull() ?: -1L
```

This explicitly converts both a null descriptor and an exception into the sentinel `-1L`.

No M1-M3 functionality was removed.
