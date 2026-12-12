# Graph Report - bebbe  (2026-12-12)

## Corpus Check
- 103 files · ~75,954 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 13 file(s) not represented in the graph (top: .properties 4, .bat 3, .cmd 2)

## Summary
- 973 nodes · 2289 edges · 45 communities (23 shown, 22 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 96 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `29b9ef30`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Age rules and item lock
- MicrosoftAuthService
- RoutedEventArgs
- MinecraftLaunchService
- Core and client mixins
- Launcher app and journey map
- AgeCommands.java
- ClientEvents.java
- Title art generation
- KubeJS gear registration
- Launcher account storage
- Window
- json
- CoreEvents
- Test window helpers
- JEI Age plugin
- re
- OalgoCraft.java
- Client launcher script
- MainWindow
- Network payloads
- OfflineLoginWindow
- ZipFile
- check_dimensions.py
- ClientState
- gen_codex.py
- Rules JSON parsing
- Rcon
- KubeJS gear recipes
- argparse
- subprocess
- Launcher project file
- KubeJS repair tags

## God Nodes (most connected - your core abstractions)
1. `AgeRules` - 48 edges
2. `CoreEvents` - 30 edges
3. `MinecraftLaunchService` - 22 edges
4. `AgeCommands` - 17 edges
5. `AgeRulesTest` - 17 edges
6. `MainWindow` - 17 edges
7. `Rcon` - 17 edges
8. `AccountStore` - 16 edges
9. `Window` - 16 edges
10. `RulesManager` - 15 edges

## Surprising Connections (you probably didn't know these)
- `SpawnGateEvents` --references--> `AgeRules`  [EXTRACTED]
  modsrc/oalgocraft-core/src/main/java/com/oalgocraft/core/events/SpawnGateEvents.java → modsrc/oalgocraft-core/src/main/java/com/oalgocraft/core/rules/AgeRules.java
- `main()` --calls--> `Rcon`  [EXTRACTED]
  scripts/feature_test.py → scripts/rcon.py
- `Window` --references--> `MainWindow`  [EXTRACTED]
  launcher/MainWindow.xaml → launcher/MainWindow.xaml.cs
- `MainWindow` --references--> `LauncherAccount`  [EXTRACTED]
  launcher/MainWindow.xaml.cs → launcher/Models/LauncherAccount.cs
- `MainWindow` --references--> `MicrosoftAuthService`  [EXTRACTED]
  launcher/MainWindow.xaml.cs → launcher/Services/MicrosoftAuthService.cs

## Import Cycles
- None detected.

## Communities (45 total, 22 thin omitted)

### Community 0 - "Age rules and item lock"
Cohesion: 0.06
Nodes (15): AgeRules, AgeInfo, GlobRule, Resolution, Source, EXEMPT, FALLBACK, ITEM (+7 more)

### Community 1 - "MicrosoftAuthService"
Cohesion: 0.23
Nodes (5): GameSession, AuthenticatedMinecraft, DeviceCodeInfo, MicrosoftAuthService, OAuthToken

### Community 2 - "RoutedEventArgs"
Cohesion: 0.12
Nodes (12): Window, LoginMethodWindow, CodePanel, DetailText, OpenBrowserButton, StatusText, UserCodeText, Window (+4 more)

### Community 4 - "Core and client mixins"
Cohesion: 0.10
Nodes (8): LogoRendererMixin, SplashRendererMixin, TitleButtonMixin, TitleScreenMixin, AbstractContainerMenuMixin, ItemStackHoverNameMixin, KeepAliveGraceMixin, AgeLock

### Community 5 - "Launcher app and journey map"
Cohesion: 0.07
Nodes (19): OalgoCraft.Launcher.Services, OalgoCraft.Launcher.Models, OalgoCraft.Launcher, Application, Face, App, Border, AgeJourneyGroup (+11 more)

### Community 8 - "Title art generation"
Cohesion: 0.15
Nodes (21): age_at(), block(), dither_quantize(), hx(), main(), make_far(), col(), make_logo() (+13 more)

### Community 9 - "KubeJS gear registration"
Cohesion: 0.07
Nodes (27): AGE_DATA, AGE_IDS, AGE_PREFIXES, ARMOR, ARMOR_DURABILITY, ArmorItemType, BASE_DAMAGE, DAMAGE_BONUS (+19 more)

### Community 10 - "Launcher account storage"
Cohesion: 0.24
Nodes (4): LauncherAccount, AccountStore, AccountFile, DataBlob

### Community 11 - "Window"
Cohesion: 0.15
Nodes (16): Accent, Ages, Name, Number, Range, AccountActionButton, AccountAvatarText, AccountNameText (+8 more)

### Community 12 - "json"
Cohesion: 0.06
Nodes (30): fail(), main(), add(), download(), http_json(), pick(), resolve(), versions_for() (+22 more)

### Community 13 - "CoreEvents"
Cohesion: 0.07
Nodes (4): AgeCommands, CoreEvents, AgeState, QuestAgeProgression

### Community 14 - "Test window helpers"
Cohesion: 0.13
Nodes (8): BIH, chunk(), main(), schtasks(), start(), client_pid(), find_window(), pid_file()

### Community 16 - "re"
Cohesion: 0.18
Nodes (11): loaded_mod_ids(), main(), reason_of(), check_classes(), check_forceload(), check_lock(), check_spawngate(), count() (+3 more)

### Community 17 - "OalgoCraft.java"
Cohesion: 0.19
Nodes (3): OalgoCraftClient, ModNetwork, OalgoCraft

### Community 18 - "Client launcher script"
Cohesion: 0.15
Nodes (13): allowed(), fetch(), fetch_assets(), main(), expand(), offline_uuid(), prepare_game(), stable_id() (+5 more)

### Community 22 - "OfflineLoginWindow"
Cohesion: 0.21
Nodes (6): ErrorText, UsernameTextBox, Window, OfflineLoginWindow, TextBlock, TextBox

### Community 23 - "ZipFile"
Cohesion: 0.14
Nodes (7): scan(), client_args(), server_args(), user_jvm_args_text(), add_file(), add_tree(), main()

### Community 24 - "check_dimensions.py"
Cohesion: 0.40
Nodes (9): check_age_completeness(), check_ref(), find_generated_dir(), infer_categories(), load_oalgocraft_index(), load_vanilla_index(), main(), validate_block_state() (+1 more)

### Community 26 - "gen_codex.py"
Cohesion: 0.05
Nodes (45): _add_kubejs_data(), AgeResolver, contract_custom_items(), Index, load_content(), main(), planned_age(), read_lines() (+37 more)

### Community 29 - "Rcon"
Cohesion: 0.14
Nodes (12): load_test(), main(), profile(), region_mb(), run_one(), start(), stop(), wait_rcon() (+4 more)

### Community 30 - "KubeJS gear recipes"
Cohesion: 0.22
Nodes (8): AGE_IDS, ATTUNEMENT_RECIPES, GEAR_TYPES, HANDLES, MATERIAL_RECIPES, RECIPE_MATERIAL, RELIC_RECIPES, SHAPES

### Community 33 - "argparse"
Cohesion: 0.48
Nodes (4): frame_name(), jfr_tool(), main(), package()

### Community 34 - "subprocess"
Cohesion: 0.16
Nodes (12): heap_mb(), main(), rss_mb(), run(), real_java(), gc_pauses(), health(), heap_mb() (+4 more)

## Knowledge Gaps
- **27 isolated node(s):** `EXEMPT`, `ITEM`, `PATTERN`, `TAG`, `NAMESPACE` (+22 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 265 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **22 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MinecraftLaunchService` connect `MinecraftLaunchService` to `MainWindow`, `Launcher app and journey map`?**
  _High betweenness centrality (0.179) - this node is a cross-community bridge._
- **What connects `EXEMPT`, `ITEM`, `PATTERN` to the rest of the system?**
  _27 weakly-connected nodes found - possible missing edges._
- **Should `Age rules and item lock` be split into smaller, more focused modules?**
  _Cohesion score 0.058747160012982795 - nodes in this community are weakly interconnected._
- **Why does `AgeRules` connect `Age rules and item lock` to `CoreEvents.java`, `Rules JSON parsing`, `CoreEvents`, `AgeCommands.java`?**
  _High betweenness centrality (0.119) - this node is a cross-community bridge._
- **Should `RoutedEventArgs` be split into smaller, more focused modules?**
  _Cohesion score 0.11904761904761904 - nodes in this community are weakly interconnected._
- **Why does `MainWindow` connect `MainWindow` to `MicrosoftAuthService`, `RoutedEventArgs`, `MinecraftLaunchService`, `Launcher app and journey map`, `Launcher account storage`, `Window`, `OfflineLoginWindow`?**
  _High betweenness centrality (0.100) - this node is a cross-community bridge._
- **Should `Core and client mixins` be split into smaller, more focused modules?**
  _Cohesion score 0.09879336349924585 - nodes in this community are weakly interconnected._