# Graph Report - bebbe  (2026-12-13)

## Corpus Check
- 114 files · ~84,113 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 28 file(s) not represented in the graph (top: .mcmeta 15, .properties 4, .bat 3)

## Summary
- 1087 nodes · 2551 edges · 53 communities (25 shown, 28 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 96 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `26a65998`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Age rules and item lock
- MicrosoftAuthService
- LoginMethodWindow
- net.minecraft.server.level.ServerPlayer
- Core and client mixins
- Launcher app and journey map
- AgeCommands.java
- TitleScreenEvents.java
- Title art generation
- KubeJS gear registration
- Launcher account storage
- CoreEvents
- json
- gen_ui_theme.py
- JEI Age plugin
- re
- OalgoCraft.java
- Client launcher script
- MinecraftLaunchService
- Network payloads
- time
- ZipFile
- .isLocked
- ClientState
- gen_codex.py
- Window
- Rcon
- KubeJS gear recipes
- net.neoforged.fml.common.EventBusSubscriber
- argparse
- subprocess
- Launcher project file
- KubeJS repair tags
- sys
- RoutedEventArgs
- MainWindow
- check_bridge_recipes.py
- QuestAgeProgression
- keybinds.py

## God Nodes (most connected - your core abstractions)
1. `AgeRules` - 47 edges
2. `CoreEvents` - 32 edges
3. `MinecraftLaunchService` - 22 edges
4. `AgeCommands` - 17 edges
5. `AgeRulesTest` - 17 edges
6. `Rcon` - 17 edges
7. `MainWindow` - 17 edges
8. `AccountStore` - 16 edges
9. `Window` - 16 edges
10. `RulesManager` - 15 edges

## Surprising Connections (you probably didn't know these)
- `SpawnGateEvents` --references--> `AgeRules`  [EXTRACTED]
  modsrc/oalgocraft-core/src/main/java/com/oalgocraft/core/events/SpawnGateEvents.java → modsrc/oalgocraft-core/src/main/java/com/oalgocraft/core/rules/AgeRules.java
- `AuthenticatedMinecraft` --references--> `GameSession`  [EXTRACTED]
  launcher/Services/MicrosoftAuthService.cs → launcher/Models/LauncherAccount.cs
- `MainWindow` --references--> `MicrosoftAuthService`  [EXTRACTED]
  launcher/MainWindow.xaml.cs → launcher/Services/MicrosoftAuthService.cs
- `MicrosoftSignInWindow` --references--> `MicrosoftAuthService`  [EXTRACTED]
  launcher/MicrosoftSignInWindow.xaml.cs → launcher/Services/MicrosoftAuthService.cs
- `MainWindow` --references--> `LauncherAccount`  [EXTRACTED]
  launcher/MainWindow.xaml.cs → launcher/Models/LauncherAccount.cs

## Import Cycles
- None detected.

## Communities (53 total, 28 thin omitted)

### Community 0 - "Age rules and item lock"
Cohesion: 0.06
Nodes (15): AgeRules, AgeInfo, GlobRule, Resolution, Source, EXEMPT, FALLBACK, ITEM (+7 more)

### Community 1 - "MicrosoftAuthService"
Cohesion: 0.20
Nodes (4): AuthenticatedMinecraft, DeviceCodeInfo, MicrosoftAuthService, OAuthToken

### Community 2 - "LoginMethodWindow"
Cohesion: 0.13
Nodes (8): Window, LoginMethodWindow, ErrorText, UsernameTextBox, Window, OfflineLoginWindow, TextBlock, TextBox

### Community 4 - "Core and client mixins"
Cohesion: 0.05
Nodes (12): LoadingLogoTextureMixin, LogoRendererMixin, SplashRendererMixin, TitleButtonMixin, TitleScreenMixin, GarnishedJeiCategoriesMixin, ItemStackHoverNameMixin, MariesLibItemEditorJeiMixin (+4 more)

### Community 5 - "Launcher app and journey map"
Cohesion: 0.08
Nodes (16): OalgoCraft.Launcher.Services, OalgoCraft.Launcher.Models, OalgoCraft.Launcher, Application, Face, App, Border, AgeJourneyGroup (+8 more)

### Community 8 - "Title art generation"
Cohesion: 0.10
Nodes (36): age_at(), block(), dither_quantize(), hx(), main(), make_far(), col(), make_logo() (+28 more)

### Community 9 - "KubeJS gear registration"
Cohesion: 0.07
Nodes (27): AGE_DATA, AGE_IDS, AGE_PREFIXES, ARMOR, ARMOR_DURABILITY, ArmorItemType, BASE_DAMAGE, DAMAGE_BONUS (+19 more)

### Community 10 - "Launcher account storage"
Cohesion: 0.19
Nodes (7): AccountMode, Microsoft, Offline, LauncherAccount, AccountStore, AccountFile, DataBlob

### Community 12 - "json"
Cohesion: 0.06
Nodes (36): check_age_completeness(), check_ref(), find_generated_dir(), infer_categories(), load_oalgocraft_index(), load_vanilla_index(), main(), validate_block_state() (+28 more)

### Community 14 - "gen_ui_theme.py"
Cohesion: 0.11
Nodes (17): age_palette(), bright(), empty_png(), frame_definitions(), colours(), hexs(), main(), mix() (+9 more)

### Community 16 - "re"
Cohesion: 0.19
Nodes (11): loaded_mod_ids(), main(), reason_of(), check_classes(), check_curios(), check_forceload(), check_lock(), check_spawngate() (+3 more)

### Community 17 - "OalgoCraft.java"
Cohesion: 0.15
Nodes (3): OalgoCraftClient, ModNetwork, OalgoCraft

### Community 18 - "Client launcher script"
Cohesion: 0.17
Nodes (12): heap_mb(), main(), rss_mb(), run(), allowed(), fetch(), fetch_assets(), main() (+4 more)

### Community 22 - "time"
Cohesion: 0.21
Nodes (8): class_points(), main(), stable_id(), topo(), visit(), age(), chapter(), main()

### Community 23 - "ZipFile"
Cohesion: 0.14
Nodes (7): scan(), client_args(), server_args(), user_jvm_args_text(), add_file(), add_tree(), main()

### Community 26 - "gen_codex.py"
Cohesion: 0.06
Nodes (43): _add_kubejs_data(), AgeResolver, contract_custom_items(), Index, load_content(), main(), planned_age(), read_lines() (+35 more)

### Community 28 - "Window"
Cohesion: 0.14
Nodes (16): Accent, Ages, Name, Number, Range, AccountActionButton, AccountAvatarText, AccountNameText (+8 more)

### Community 29 - "Rcon"
Cohesion: 0.18
Nodes (11): load_test(), main(), profile(), region_mb(), run_one(), start(), stop(), wait_rcon() (+3 more)

### Community 30 - "KubeJS gear recipes"
Cohesion: 0.22
Nodes (8): AGE_IDS, ATTUNEMENT_RECIPES, GEAR_TYPES, HANDLES, MATERIAL_RECIPES, RECIPE_MATERIAL, RELIC_RECIPES, SHAPES

### Community 33 - "argparse"
Cohesion: 0.29
Nodes (6): main(), rows(), frame_name(), jfr_tool(), main(), package()

### Community 34 - "subprocess"
Cohesion: 0.23
Nodes (7): gc_pauses(), health(), heap_mb(), java_rss_mb(), jcmd_path(), main(), server_pid()

### Community 46 - "sys"
Cohesion: 0.29
Nodes (3): main(), schtasks(), start()

### Community 47 - "RoutedEventArgs"
Cohesion: 0.18
Nodes (10): CodePanel, DetailText, OpenBrowserButton, StatusText, UserCodeText, Window, MicrosoftSignInWindow, Border (+2 more)

### Community 49 - "check_bridge_recipes.py"
Cohesion: 0.23
Nodes (5): load_rows(), main(), refs(), scan_jars(), show()

### Community 52 - "keybinds.py"
Cohesion: 0.47
Nodes (3): conflicts(), main(), parse()

## Knowledge Gaps
- **27 isolated node(s):** `EXEMPT`, `FALLBACK`, `ITEM`, `NAMESPACE`, `PATTERN` (+22 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 300 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **28 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MinecraftLaunchService` connect `MinecraftLaunchService` to `MainWindow`, `Launcher app and journey map`?**
  _High betweenness centrality (0.151) - this node is a cross-community bridge._
- **What connects `EXEMPT`, `FALLBACK`, `ITEM` to the rest of the system?**
  _27 weakly-connected nodes found - possible missing edges._
- **Should `Age rules and item lock` be split into smaller, more focused modules?**
  _Cohesion score 0.062342342342342344 - nodes in this community are weakly interconnected._
- **Why does `MainWindow` connect `MainWindow` to `MicrosoftAuthService`, `LoginMethodWindow`, `Launcher app and journey map`, `Launcher account storage`, `MinecraftLaunchService`, `Window`?**
  _High betweenness centrality (0.085) - this node is a cross-community bridge._
- **Should `LoginMethodWindow` be split into smaller, more focused modules?**
  _Cohesion score 0.12987012987012986 - nodes in this community are weakly interconnected._
- **Why does `AgeRules` connect `Age rules and item lock` to `.isLocked`, `net.minecraft.server.level.ServerPlayer`, `Quest-to-Age bridge`, `AgeCommands.java`?**
  _High betweenness centrality (0.076) - this node is a cross-community bridge._
- **Should `Core and client mixins` be split into smaller, more focused modules?**
  _Cohesion score 0.05450372920252438 - nodes in this community are weakly interconnected._