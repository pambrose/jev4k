---
type: regex
pattern: 'jev-1\.1[0-3]|jev-preview'
match: not_contains
target: {source: file, path: src/main/kotlin/com/example/Forklift.kt}
---
