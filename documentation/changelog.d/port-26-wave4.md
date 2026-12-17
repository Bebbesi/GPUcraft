# MC 26.4 port wave 4

- **Dedicated server integration test (`port/INTEGRATION_TEST_W4.md`)**: **PASS** (`Done (1.724s)!`, 59.1s total, `rc=0`) with **81 jars together** (**69 `BUMP`** + **12 ported**: `oalgocraft-core`, `torchmaster`, `Mekanism*` x4, `noisiumforked`, `ae2`, `attributefix`, `enchantment-descriptions`, `get-it-together-drops`, `cerbons-api`). Java 25 LTS flags (`-XX:+UseCompactObjectHeaders`, `-XX:+UseStringDeduplication`, `-XX:+DisableExplicitGC`) verified live on Temurin `25.0.5.1+2-LTS`.
- **Fixed runtime bugs**: `torchmaster` (`CommandTorchmaster` `PermissionCheck.Require`, `MixinTitleScreen` `SharedConstants.getCurrentVersion().name()`, saved missing `changes.patch.txt`) and `oalgocraft-core` (`AgeCommands` `PermissionProviderCheck` + `IntegerArgument`, `20/20` JUnit tests passing).
- **6 new open-source MC 26.4 jars compiled into git-ignored `_build/port-26-jars/`** (**22 own/ported jars total**, **0** direct OpenGL/GLFW/GlStateManager hits across all 22 jars):
  - `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar` (`MIT`, 102/102 files, client mixins migrated to `SubmitNodeCollector`)
  - `charmofundying-neoforge-9.1.0+26.4.jar` (`LGPL-3.0-or-later`, 19/19 files, `ICurioRenderer.register`)
  - `better-advanced-tooltips-2604.1.1-local.1797281639.jar` (`MIT`, 9 classes)
  - `puffish_attributes-0.8.3-26.4-neoforge.jar` (`LGPL-3.0-only`, 27 classes)
  - `justenoughbreeding-neoforge-26.4-3.4.1.jar` (`MIT`, 72 classes)
  - `armoroftheages-neoforge-26.4-1.8.0.jar` (`MIT`, 91 classes)
- **QA audit (`port/REVIEW_SCASSABALLE_W4.md`)**: verified UTF-8/relative-path/license/0-GL hygiene across all Wave 3/4 outputs; stripped leftover BOM and absolute Windows headers from `noisiumforked` and `farmers-delight` patch files.
- Documented blockers/action items: 3 quarantined Wave 3 jars (`Atlas-Lib` `FuelHandler`, `rpl` `ServerEntityMixin`, `Bookshelf` `PermissionLevel`), `applied-mekanistics` (Mekanism `10.8` + AE2 `26.4` API rewrites), `better-library`, and `effortless-building`.
- The 1.21.1 pack is unchanged.
