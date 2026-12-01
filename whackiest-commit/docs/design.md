# wHACKiest Commit: design (excerpts)

Source: the design conversation shared at <https://claude.ai/share/48c4706f-aa6d-43c5-9df1-ceca606505e7>.
That page is rendered in the browser and cannot be fetched, so these are the parts the team lead
pasted by hand. **They are incomplete**: the hard-override table before H7, the aggregation step
with the worked example, messages, the split flow and the LLM prompts are not included yet.
The text below is verbatim; only the layout (tables) was adapted to Markdown.

`../../roadmap.md` is the build plan that refers to this design.

---

## Excerpt 1: full rule sets for whack, unbreak and tune

### whack (new capability)

| Signal | Points |
|---|---|
| New file under src/ app/ lib/ routes/ api/ services/ controllers/ handlers/ | +5 |
| New route/endpoint (@app.route, @router.get, app.post(, path() | +4 |
| New class, or new public function (not prefixed _) | +3 each, max +6 |
| New CLI command or flag (add_argument, @click.command, .command() | +4 |
| Migration that creates a table or column | +5 |
| New environment variable or config option read in code | +2 |
| Additions outnumber deletions 3:1 and the file existed | +3 |
| New dependency added that no existing file imported before | +2 |
| Commit text or branch contains feature/, feat/, add, implement | +2 |

### unbreak (corrects wrong behaviour)

| Signal | Points |
|---|---|
| Branch starts with fix/, bugfix/, hotfix/ | +3 |
| Diff references an issue: fixes #123, closes #45, resolves | +4 |
| Small diff (< 30 lines), existing file, no new files or public symbols | +3 |
| New guard clause: if x is None, ?., .get( replacing [], isinstance check | +3 |
| New or widened try/except, catch, error handling | +3 |
| Changed comparison or boundary: < to <=, + 1 / - 1, changed constant | +3 |
| Removed lines are replaced by near-identical lines (modification, not addition) | +3 |
| Keywords: fix, bug, crash, timeout, regression, workaround, off-by-one | +2 each, max +6 |
| A test file is also staged and its added lines contain "regression" or reproduce an error | +2 |

### tune (same behaviour, faster or lighter)

| Signal | Points |
|---|---|
| Caching added: cache, memoize, lru_cache, useMemo, React.memo, Redis get/set | +4 |
| DB: index=True, CREATE INDEX, select_related, prefetch_related, bulk_create, LIMIT added, N+1 removal | +5 |
| Batching, pagination, chunk, lazy, debounce, throttle, pool | +3 |
| async/await, Promise.all, parallel, multiprocessing, vectorize added to existing code | +3 |
| Nested loop replaced by dict/set lookup (loop lines removed, in set/dict added) | +4 |
| Filename or text contains perf, benchmark, profil, optimiz, speed | +3 |
| Bundle-size work: code-splitting, dynamic import, compression config | +3 |
| Diff behaviour-neutral: similar added and deleted lines, no new public symbols | +2 |

---

## Excerpt 2: end of the hard overrides, and Step 4 (per-file scoring)

(The excerpt starts in the middle of rule H7.)

> ...block LLM call, warn the developer, ask whether to continue

| # | Rule | Result |
|---|---|---|
| H8 | Binary images and fonts in assets/, static/, public/, ui/ | polish |

### Step 4: Per-file scoring

Each file collects points per category. Highest score wins, but only if it is ≥ 5 points and leads the runner-up by ≥ 2. Otherwise the file is uncertain.

#### Path and extension signals (+10 strong, +5 medium)

| Category | Signals |
|---|---|
| scribble | +10 `*.md`, `*.rst`, `docs/**`, README/CHANGELOG; +5 diff contains only comment or docstring lines |
| checkpoint | +10 `tests/`, `test/`, `__tests__/`, `e2e/`, `cypress/`, `*_test.*`, `test_*.*`, `*.test.*`, `*.spec.*`, `conftest.py`; +5 `pytest.ini`, `jest.config.*`, `.coveragerc`, `fixtures/`, `mocks/` |
| polish | +10 `*.css`, `*.scss`, `*.sass`, `*.less`; +5 `*.html`, `*.svg`, `styles/`, `theme/`, `tailwind.config.*`, `components/ui/`, `*.jsx`/`*.tsx` |
| brainwave | +10 `*.ipynb`, `models/`, `ml/`, `training/`, `inference/`, `datasets/`, `embeddings/`; +5 `requirements*.txt` or `package.json` gaining an ML library |
| experiment | +10 experiment directories; +5 filename contains poc, prototype, experiment, scratch, spike; +3 branch name starts with `experiment/` |
| blueprint | +10 `Dockerfile`, `docker-compose*`, `*.tf`, `.github/workflows/**`, `k8s/`; +5 `config/`, `settings.*`, `tsconfig.json`, `Makefile`; +4 file is a rename with edits |
| tune | +10 filename contains perf, benchmark, cache; +5 migration that only adds an index |
| unbreak | +3 branch name starts with `fix/`, `bugfix/`, `hotfix/`; +3 small diff (< 30 lines) in an existing file with no new files |
| whack | +5 new file under `src/`, `app/`, `lib/`, `routes/`, `api/`, `pages/`, `components/`; +5 migration creating a table; +3 additions outnumber deletions 3:1 |

#### Diff-content keywords (looked up in added lines only, +2 per distinct hit, capped at +6 per category)

| Category | Keywords / patterns |
|---|---|
| unbreak | fix, bug, error, exception, crash, timeout, retry, null/None guard (`if x is None`, `?.`), new try/except, hotfix, regression, off-by-one, patch, workaround |
| whack | new def/class/function, new route/endpoint decorators (`@app.route`, `@router.get`, `app.post(`), feature, implement, add, login, signup |
| polish | className, style=, padding, margin, flex, grid, responsive, @media, theme, animation, transition, aria-, a11y, tooltip, hover |
| brainwave | imports of torch, tensorflow, keras, sklearn, transformers, xgboost, lightgbm, openai, anthropic, langchain; `.fit(`, `.predict(`, train, epoch, embedding, inference, prompt, fine_tune, dataset |
| tune | cache, memoize, lru_cache, index=True, batch, async/await added, parallel, lazy, vectorize, pool, debounce, optimize, benchmark, profil |
| blueprint | refactor, extract, abstract, interface, moved, rename, restructure, module, dependency injection |
| checkpoint | assert, expect(, describe(, it(, @pytest, unittest, mock, fixture |
| experiment | experiment, prototype, poc, wip, hack, try this, TODO: test |
| scribble | docstrings, comment-only changes |

#### Structural signals

- blueprint +4 when added and deleted lines are within 30% of each other and no new public symbols appear (a refactor shape)
- whack +4 when a new file is created and nothing is deleted
- unbreak +2 when the diff is under 10 lines and the file existed before

---

## Implementation notes: how the code reads this design

Written while aligning `scoring.py` / `signals.py` with the excerpts above. Where the excerpts and
`../../roadmap.md` disagree, the roadmap's explicit test rows win.

**Rows listed in both tables fire once.** The unbreak branch (+3), unbreak small diff (+3), whack
new file under a source directory (+5, using the union of both directory lists), whack additions
3:1 (+3) and the migration rows each score once. `tests/test_scoring.py::test_rows_listed_twice_in_the_design_fire_once`
guards this.

**Rows of different kinds stack on purpose.** For example the keyword `cache` (+2, keyword table)
and "caching added" (+4, tune rule set), or "new public symbols" (+3 each) and the keyword
"new def/class/function" (+2). The design lists them separately; the +6 cap applies to keywords only.

**Refinements (deliberate departures):**
- *Small diff / under 10 lines (unbreak +3 / +2)* require at least one removed line and do not apply
  to comment-only edits. Without this a one-line addition to `requirements.txt`, or a reworded
  comment, scores 5 for unbreak and always ties with the real category.
- *Refactor shape (blueprint +4 / tune +2)* needs at least 6 added and 6 removed lines
  (`refactor_min_lines`); a one-line replacement is trivially "within 30%".
- *Additions 3:1 (whack +3)* needs at least 5 added lines.
- *Fix branches* also match `fix-` and `fix_`, not just `fix/`.
- *Caching, DB, batching, async* score when the pattern appears more often in the added lines than
  in the removed lines, so renaming an existing `cached` variable does not count as adding a cache.

**Not used:** the commit message. "Commit text contains add/implement" cannot work in the
`pre-commit` hook (the message does not exist yet) and would leak the label when replaying history
(Phase 11). Only the branch name feeds the `feature/` hint (+2); `fix/` and `experiment/` as in Step 4.
The extra branch hints that an earlier draft had (`docs/`, `perf/`, `refactor/` ...) were removed.

**Cross-file facts** come from `ScoringContext.staged` (a test staged alongside a fix) and
`repo_context.ImportIndex` (one targeted `git grep` at HEAD per module, never a full scan).

**Extensions beyond the web-centric design** (marked `(extension)` in `signals.py`): Swift/Kotlin UI
files and Android resources (polish), Gradle/XcodeGen/pbxproj/pre-commit/.gitignore (blueprint),
dependency manifests without an ML library (blueprint +5), `model*.py`/`train*.py` (brainwave +5).

**H8 (visual assets):** the design excerpt says "in assets/, static/, public/, ui/"; the roadmap
tests `logo.svg` and `font.woff2` at the repository root as `polish`, so overrides match visual
assets by extension anywhere.

**Evidence tags for the whack/unbreak/tune tie-break:** fixes = issue reference, guard, error
handling, boundary change, regression test, repair keywords; capability = new file in a source
directory, route, new symbols, CLI, migration, env var, new dependency; speed = every tune rule
except "behaviour-neutral". Branch names and the "small diff" rows are too weak to count as evidence.

**Still missing from the excerpts** (reconstructed from the roadmap in the sections below as each
phase is built): aggregation text and the worked example (reproduced numerically from the roadmap's
shares, see `tests/test_decision.py`), messages, validator, split flow, prompts, profile.
