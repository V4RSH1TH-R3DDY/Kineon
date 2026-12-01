# whackiest-commit

Commit classification hook for the nine wHACKiest prefixes. Build plan: `../roadmap.md`.

Status: Phases 0-4 done (package, config, test harness, staged-change collector,
secret redaction, diff trimming, skip rules, hard overrides H1-H9, per-file scoring, aggregation and decision). Hooks do nothing yet; messages and hook wiring start in Phase 5.

```
uv venv --python 3.12 && uv pip install -e '.[dev]'
.venv/bin/pytest
```
