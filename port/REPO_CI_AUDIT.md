# Repository & CI Audit

Date: 2026-12-14
Repository: `C:\Users\SHC\Desktop\bebbe` (`Bebbesi/oalgocraft`)
Worktree audited: `C:\Users\SHC\Desktop\bebbe\.claude\worktrees\port-26` (`agent/port-26` @ `e3ee57a`)

## 1. `origin/main` Updates (`main..origin/main`)

Local `main` (`99581da`) is **2 commits behind** `origin/main` (`b438274`):

| Commit | Summary | Scope |
| --- | --- | --- |
| `b438274` | Merge pull request #11 from `Bebbesi/docs-mc-26-4-rest` | 8 files (`+13 / -12`) |
| `77f7901` | Remaining documentation names Minecraft 26.4 | `documentation/{DIMENSIONS,GEAR,MODLIST,PERFORMANCE,PROGRESS}.md`, `documentation/{MOB_PER_ETA,RICERCA_MOD_PERFORMANCE_ETA}.txt`, `scripts/gen_docs.py` |

Note: `origin/main` commit `77f7901` states that mod version strings, jar names, past changelog entries, and measurements keep `1.21.1` because they name real files and past results.

## 2. GitHub CI Status — PR #10 (`agent/port-26` -> `main`)

- State: `OPEN` | Mergeable: `MERGEABLE`
- Title: `Port MC 26.4: platform verified, own mods, Mekanism and TorchMaster (wave 1)`
- Workflow: `.github/workflows/ci.yml` (6 jobs: `agents`, `checks`, `content`, `jars`, `mods`, `launchers`)
- Result: **6/6 PASS** (GitHub Actions run `49394765728`):

| Job | Status | Duration |
| --- | --- | --- |
| Agent registry and scope | pass | 19s |
| Build oalgocraft-core and oalgocraft-client | pass | 58s |
| Build the launchers | pass | 37s |
| Checks on the mod jars | pass | 34s |
| Content validators (registry snapshot) | pass | 25s |
| Pack file checks | pass | 14s |

### `.github/workflows/ci.yml` Notes
- Triggers on `push` to `main` and all `pull_request` events (`permissions: contents: read`).
- `agents` runs `test_agents.py`, `test_ci.py`, `agents.py validate`, and `check-scope` using the base branch's `scripts/agents.py` and `agents/blocks.json`.
- `checks` runs `ci_checks.py`, `ci_coverage.py --list`, `node --check` on `*.js`, and `bash -n` on `*.sh` / `*/gradlew`.
- `content` runs registry snapshot check/unpack, age/quest/recipe/structure/gear/unify/dimension validators, and `ci_generated.py`.
- `jars` downloads jars via `ci_compile_jars.py --all` (cached by `scripts/modlist.lock.json`) and runs `ci_jar_checks.py`.
- `mods` builds `modsrc/oalgocraft-core` and `modsrc/oalgocraft-client` with Gradle `8.14.3` on Temurin JDK 21 and uploads `oalgocraft-mods`.
- `launchers` runs on `windows-latest`, parses `*.ps1`, and builds `OalgoCraft.Launcher.csproj` (and `NeoForgeServerManager.csproj` if present) in `Release`.

## 3. Local Cleanup Executed

### Worktree Removed
- `C:\Users\SHC\Desktop\bebbe-ci` (`ci-config` @ `62f906d`): verified `git status -s` was clean, then removed via `git worktree remove`.

### Local Merged Branches Deleted
All 5 branches were verified with `git merge-base --is-ancestor <branch> origin/main` (`True`) and deleted cleanly with `git branch -d`:

| Branch | Commit | Ancestor of `origin/main` | Result |
| --- | --- | --- | --- |
| `ci-config` | `62f906d` | True | deleted (`-d`) |
| `pass4-content-performance` | `31aed70` | True | deleted (`-d`) |
| `pass5-ui-curios-mekanism` | `50b7beb` | True | deleted (`-d`) |
| `pass6-accessories-lock-bridge-test` | `ed8b71c` | True | deleted (`-d`) |
| `pr-9` | `9230ce7` | True | deleted (`-d`) |

Remaining local branches & worktrees:
- `main` (`99581da`, behind `origin/main` by 2) — `C:/Users/SHC/Desktop/bebbe`
- `agent/port-26` (`e3ee57a`) — `C:/Users/SHC/Desktop/bebbe/.claude/worktrees/port-26`

## 4. Merged Remote Branches (NOT Deleted)

Per `CONTRIBUTING.md`, remote branches were **not** deleted. All 5 appear in `git branch -r --merged origin/main`. After user confirmation, they can be removed with:

```powershell
git -C "C:\Users\SHC\Desktop\bebbe" push origin --delete ci-full-coverage
git -C "C:\Users\SHC\Desktop\bebbe" push origin --delete docs-mc-26-4
git -C "C:\Users\SHC\Desktop\bebbe" push origin --delete docs-mc-26-4-rest
git -C "C:\Users\SHC\Desktop\bebbe" push origin --delete memory-fix
git -C "C:\Users\SHC\Desktop\bebbe" push origin --delete multi-agent-system
```

Or in a single push:

```powershell
git -C "C:\Users\SHC\Desktop\bebbe" push origin --delete ci-full-coverage docs-mc-26-4 docs-mc-26-4-rest memory-fix multi-agent-system
```

## 5. Local Validation Scripts (`port-26` Worktree)

Executed in `C:\Users\SHC\Desktop\bebbe\.claude\worktrees\port-26`:

| Command | Exit | Output |
| --- | --- | --- |
| `python scripts/ci_checks.py` | 0 | `0 problem(s)` |
| `python scripts/ci_coverage.py` | 0 | `3131 files, 3126 checked, 0 problem(s)` (5 excluded stale `scripts/__pycache__/*.cpython-314.pyc` files, tracked for task `testing-untrack-pycache`) |
| `python scripts/agents.py validate` | 0 | `ok: 14 blocks, 12 tasks, every tracked file has one owner` |
