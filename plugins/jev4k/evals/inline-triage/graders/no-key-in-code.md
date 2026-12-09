---
type: regex
pattern: '"ts-[A-Za-z0-9_-]+"|apiKey\s*=\s*"[^"$]+"'
match: not_contains
target: {source: file, path: src/main/kotlin/com/example/Triage.kt}
---
