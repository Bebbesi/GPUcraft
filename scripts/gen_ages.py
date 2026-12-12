#!/usr/bin/env python3
"""Populate the OalgoCraft item-age table from the pack registry and gear spec.

Run after refreshing _build/registry/items.txt. Existing dimension and exemption
configuration is preserved; every registered namespace gets an explicit age.
Unknown/new namespaces fail closed to Age 16 until they are reviewed.
"""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
AGES_FILE = ROOT / "config" / "oalgocraft" / "ages.json"
REGISTRY_FILE = ROOT / "_build" / "registry" / "items.txt"
GEAR_FILE = ROOT / "scripts" / "gear_spec.json"

AGE_KEYS = [
    "primitive", "stone", "copper", "bronze", "iron", "medieval",
    "renaissance", "industrial", "electrical", "atomic", "futuristic",
    "cosmic", "divine", "dimensional", "oblivion", "singularity",
]

# The age of the main progression content from each mod. Dependencies and
# decorative mods are placed in the earliest age where their content is useful.
# Anything absent here is still explicitly assigned by the fail-closed default.
NAMESPACE_AGE = {
    "minecraft": 1, "oalgocraft": 16, "kubejs": 16,
    "ftbquests": 1, "ftblibrary": 1, "ftbteams": 1, "ftbxmodcompat": 1,
    "patchouli": 1, "guideme": 1, "jei": 1, "jade": 1,
    "twigs": 1, "spearsmod": 1, "simple_flint_tools": 1,
    "notreepunchingremastered": 1, "primity": 1, "naturalist": 1,
    "wildernature": 1, "toughasnails": 1, "comforts": 1,
    "ecologics": 1, "autumnity": 1, "buzzier_bees": 1,
    "crittersandcompanions": 1, "species": 1, "rottencreatures": 1,
    "alexsmobs": 2, "cluttered": 1, "beachparty": 1,
    "bloomingnature": 1, "environmental": 2, "meadow": 2,
    "farm_and_charm": 2, "farmersdelight": 2, "brewinandchewin": 2,
    "corn_delight": 2, "minersdelight": 2, "neapolitan": 2,
    "rusticdelight": 2, "fruitsdelight": 2, "aquaculture": 2,
    "aquaculturedelight": 2, "oceansdelight": 2, "ends_delight": 6,
    "nourished": 1, "spelunkery": 3, "ironfurnaces": 3,
    "justhammers": 2, "supplementaries": 2, "suppsquared": 2,
    "handcrafted": 2, "another_furniture": 2, "quark": 2,
    "chipped": 2, "rechiseled": 2, "framedblocks": 2,
    "dramaticdoors": 2, "connectedglass": 2, "interiors": 2,
    "mcwbridges": 2, "mcwdoors": 2, "mcwfences": 2,
    "mcwfurnitures": 2, "mcwlights": 2, "mcwpaths": 2,
    "mcwroofs": 2, "mcwstairs": 2, "mcwtrpdoors": 2,
    "mcwwindows": 2, "constructionstick": 2, "copycats": 8,
    "farmingforblockheads": 2, "botanypots": 3, "botanypotstiers": 3,
    "torchmaster": 3, "trashcans": 3, "gravestone": 1,
    "lootr": 1, "waystones": 6, "the_bumblezone": 4,
    "productivebees": 4, "magistuarmory": 6, "block_factorys_bosses": 4,
    "aether": 5, "deep_aether": 5, "artifacts": 5,
    "mowziesmobs": 5, "guardvillagers": 6, "simplyswords": 6,
    "immersive_armors": 6, "armoroftheages": 6, "undergarden": 6,
    "bloxysstructures": 5, "battletowers": 5,
    "ars_nouveau": 7, "ars_additions": 7, "ars_ocultas": 7,
    "arseng": 7, "irons_spellbooks": 7, "eidolon_repraised": 7,
    "hexerei": 7, "forbidden_arcanus": 7, "malum": 7,
    "wands": 7, "occultism": 13, "goety": 15,
    "create": 8, "railways": 8, "createbigcannons": 8,
    "tfmg": 8, "immersiveengineering": 8, "pneumaticcraft": 8,
    "sophisticatedstorage": 8, "sophisticatedbackpacks": 8,
    "sophisticatedcore": 8, "storagedrawers": 8, "storagenetwork": 8,
    "immersive_aircraft": 8, "pointblank": 8,
    "create_enchantment_industry": 8, "createdieselgenerators": 8,
    "createdeco": 8, "bellsandwhistles": 8, "create_connected": 8,
    "create_dragons_plus": 8, "create_jetpack": 8,
    "create_mechanical_extruder": 8, "create_power_loader": 8,
    "create_things_and_misc": 8, "create_train_parts": 8,
    "createoreexcavation": 8, "createrailwaysnavigator": 8,
    "createsifter": 8, "mechanicals": 8, "immersive_machinery": 8,
    "createaddition": 9, "powah": 9, "enderio": 9,
    "refinedstorage": 9, "oritech": 9, "pipez": 9,
    "functionalstorage": 9, "toms_storage": 9, "merequester": 9,
    "simplemagnets": 9, "chunkloaders": 9,
    "mekanism": 10, "mekanismgenerators": 10, "mekanismtools": 10,
    "mekanismadditions": 10, "createnuclear": 10,
    "industrialforegoing": 10, "deeperdarker": 10, "enderscape": 10,
    "ad_astra": 11, "computercraft": 11, "advancedperipherals": 11,
    "ae2": 11, "ironjetpacks": 11, "cccbridge": 11,
    "ae2wtlib": 11, "sfm": 11, "extendedae": 12,
    "advanced_ae": 12, "appmek": 12, "eternal_starlight": 12,
    "draconicevolution": 14, "rftoolsbase": 14,
    "rftoolsutility": 14, "xnet": 14,
    "mysticalagriculture": 13, "mysticalagradditions": 13,
    "relics": 13, "cataclysm": 15, "cataclysm_spellbooks": 15,
    "avaritia": 16, "bosses_of_mass_destruction": 12,
    "mutantmonsters": 6, "weeping_angels": 15,
    "biomesoplenty": 4, "atmospheric": 4, "upgrade_aquatic": 3,
    "galosphere": 3, "hybrid_aquatic": 3, "garnished": 5,
    "fruitsdelight": 2, "summoningrituals": 13,
    "productivelib": 4, "libraryferret": 7, "hapi": 2,
    "moonlight": 2, "dragonlib": 4, "irons_lib": 7,
    "aces_spell_utils": 15, "modonomicon": 7,
    "cookingforblockheads": 2, "botanypotstiers": 3,
    "effortlessbuilding": 2, "itemcollectors": 3,
    "advancednetherite": 14, "amendments": 2, "aquamirae": 6,
    "born_in_chaos_v1": 10, "creeperoverhaul": 2, "dndesires": 2,
    "endermanoverhaul": 10, "expandeddelight": 2, "friendsandfoes": 2,
    "herbalbrews": 2, "legendary_monsters": 6, "mynethersdelight": 6,
    "sereneseasons": 2, "vinery": 2,
}

SIGNATURE_ITEMS = {
    1: "minecraft:flint", 2: "minecraft:stone", 3: "minecraft:copper_ingot",
    4: "mekanism:ingot_bronze", 5: "oalgocraft:wrought_iron_ingot",
    6: "immersiveengineering:ingot_steel", 7: "oalgocraft:arcane_steel_ingot",
    8: "oalgocraft:industrial_steel_ingot", 9: "oalgocraft:voltaic_alloy_ingot",
    10: "oalgocraft:irradiated_alloy_ingot", 11: "oalgocraft:titanium_ingot",
    12: "oalgocraft:quantum_crystal", 13: "oalgocraft:celestial_gold_ingot",
    14: "oalgocraft:dimensional_alloy_ingot", 15: "oalgocraft:abyssal_ingot",
    16: "oalgocraft:singularity_core",
}

# First match wins. More specific resource families precede broader families.
VANILLA_PATTERNS = [
    {"pattern": "minecraft:stone_*", "age": 2},
    {"pattern": "minecraft:cobblestone_*", "age": 2},
    {"pattern": "minecraft:stone", "age": 2},
    {"pattern": "minecraft:cobblestone", "age": 2},
    {"pattern": "minecraft:raw_copper", "age": 3},
    {"pattern": "minecraft:copper_*", "age": 3},
    {"pattern": "minecraft:lightning_rod", "age": 3},
    {"pattern": "minecraft:spyglass", "age": 3},
    {"pattern": "minecraft:iron_*", "age": 5},
    {"pattern": "minecraft:raw_iron", "age": 5},
    {"pattern": "minecraft:iron_ingot", "age": 5},
    {"pattern": "minecraft:diamond_*", "age": 5},
    {"pattern": "minecraft:diamond", "age": 5},
    {"pattern": "minecraft:bucket", "age": 5},
    {"pattern": "minecraft:shears", "age": 5},
    {"pattern": "minecraft:anvil", "age": 5},
    {"pattern": "minecraft:shield", "age": 5},
    {"pattern": "minecraft:crossbow", "age": 5},
    {"pattern": "minecraft:netherite_*", "age": 6},
    {"pattern": "minecraft:ancient_debris", "age": 6},
    {"pattern": "minecraft:blaze_*", "age": 6},
    {"pattern": "minecraft:nether_wart", "age": 6},
    {"pattern": "minecraft:quartz", "age": 6},
    {"pattern": "minecraft:glowstone_*", "age": 6},
    {"pattern": "minecraft:amethyst_*", "age": 7},
    {"pattern": "minecraft:enchanted_book", "age": 7},
    {"pattern": "minecraft:ender_*", "age": 10},
    {"pattern": "minecraft:echo_shard", "age": 10},
    {"pattern": "minecraft:sculk_*", "age": 10},
    {"pattern": "minecraft:elytra", "age": 10},
    {"pattern": "minecraft:dragon_*", "age": 10},
    {"pattern": "minecraft:nether_star", "age": 13},
    {"pattern": "minecraft:beacon", "age": 13},
]


def item_ids() -> set[str]:
    ids = set()
    if REGISTRY_FILE.is_file():
        ids.update(line.strip() for line in REGISTRY_FILE.read_text(encoding="utf-8").splitlines()
                   if line.strip() and ":" in line)
    if GEAR_FILE.is_file():
        ids.update(json.loads(GEAR_FILE.read_text(encoding="utf-8")))
    for key in AGE_KEYS:
        ids.add(f"oalgocraft:relic_{key}")
    for age in (7, 9, 13, 14, 15, 16):
        ids.add(f"oalgocraft:attunement_age{age:02d}")
    ids.update({"oalgocraft:age_guide", "oalgocraft:singularity_catalyst"})
    return ids


def main() -> None:
    if not AGES_FILE.is_file():
        raise SystemExit(f"missing {AGES_FILE}")
    config = json.loads(AGES_FILE.read_text(encoding="utf-8"))
    registered = item_ids()
    namespaces = sorted({item.split(":", 1)[0] for item in registered})
    config["fallback_age"] = 16
    config["exempt_creative"] = True
    config["items"] = {item: data["age"] for item, data in json.loads(GEAR_FILE.read_text(encoding="utf-8")).items()}
    config["items"].update({item: 1 for item in ("oalgocraft:age_guide",)})
    config["items"].update({f"oalgocraft:relic_{key}": age for age, key in enumerate(AGE_KEYS, 1)})
    config["items"].update({f"oalgocraft:attunement_age{age:02d}": age for age in (7, 9, 13, 14, 15, 16)})
    config["items"]["oalgocraft:singularity_catalyst"] = 16
    config["items"]["oalgocraft:singularity_core"] = 16
    config["items"].update({
        "mekanism:ingot_bronze": 4,
        "immersiveengineering:ingot_steel": 6,
        "ars_nouveau:source_gem": 7,
        "create:andesite_alloy": 8,
        "computercraft:computer_normal": 11,
        "eternal_starlight:starlit_diamond": 12,
        "draconicevolution:awakened_draconium_ingot": 14,
        "avaritia:infinity_ingot": 16,
    })
    config["patterns"] = VANILLA_PATTERNS
    config["tags"] = {
        "c:ingots/copper": 3, "c:ingots/bronze": 4, "c:ingots/iron": 5,
        "c:ingots/steel": 6, "c:ingots/tin": 3, "c:ingots/lead": 10,
        "c:ingots/uranium": 10, "c:ingots/titanium": 11,
    }
    config["namespaces"] = {ns: NAMESPACE_AGE.get(ns, 16) for ns in namespaces}
    config.setdefault("_comment", "Age locks resolve exempt_items -> exact item -> ordered patterns -> tags -> namespace -> fallback. Unknown namespaces default to Age 16 until mapped.")
    AGES_FILE.write_text(json.dumps(config, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    unknown = [ns for ns in namespaces if ns not in NAMESPACE_AGE]
    print(f"Wrote {AGES_FILE.relative_to(ROOT)}: {len(registered)} known items, {len(namespaces)} explicit namespaces, {len(unknown)} fail-closed namespace defaults, 16 Ages.")
    if unknown:
        print("Review fail-closed namespaces: " + ", ".join(unknown))


if __name__ == "__main__":
    main()
