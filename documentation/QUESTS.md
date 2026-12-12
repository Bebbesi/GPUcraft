# Quest authoring

Quest sources are the sixteen JSON files in `quests/content/age_01.json` through `age_16.json`. The generated runtime files are in `config/ftbquests/quests/chapters/` and `config/ftbquests/quests/lang/`.

Each chapter has an entry quest, connected mandatory and optional branches, and a final quest. The final quest depends on every other mandatory quest in that Age and asks for that Age's relic. Finishing the final quest is what advances the Age. Quest progression is shared through FTB Teams; the core mod also checks a player's team progress on login.

To change quest content:

1. Edit the appropriate `quests/content/age_NN.json` source.
2. Run `python scripts/gen_quests.py` to regenerate the FTB Quests chapters, translations, and `config/oalgocraft/age_unlock_quests.json`.
3. Run `python scripts/check_quest_content.py` to check dependencies, reachability, task IDs, age assignments, and chapter structure.

Keep item tasks compatible with the intended Age. Current relic tasks are non-consuming so players can retain relics for the final catalyst. Quest files are generated output; make changes in the JSON source rather than hand-editing generated SNBT.

The checks validate the generated data statically. FTB Quests has not been loaded in-game in this handoff, so changes still require a runtime check before release.
