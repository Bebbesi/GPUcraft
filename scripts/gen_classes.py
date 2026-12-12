#!/usr/bin/env python3
"""Generate the OalgoCraft class system for Pufferfish's Skills (config/puffish_skills) plus its EN/IT text.

  python scripts/gen_classes.py          # writes config/puffish_skills/** and merges keys into kubejs/assets/oalgocraft/lang

One category, "classes", with exclusive roots: a player picks ONE class (the other roots lock once one is unlocked).
Each class has three branches of three tiers and two mutually exclusive capstones (exclusive connection), so two
players of the same class still end up different. Points come from class experience (kills with an anti-farming limit, and ores mined) and from the Age quests (one command reward per Age chapter, see gen_quests.py).
Tiers are gated by points already spent in the tree, so a fresh player cannot jump to a capstone.
Every attribute used is a real registered id: vanilla, puffish_attributes (shipped with the class mod) or
irons_spellbooks; nodes that need Iron's Spells carry required_mods so the tree still loads without it.
"""
import json
import math
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "config", "puffish_skills")
LANG = os.path.join(ROOT, "kubejs", "assets", "oalgocraft", "lang")
NS = "oalgocraft.class"


def attr(a, v, op="addition"):
    return {"type": "puffish_skills:attribute", "data": {"attribute": a, "value": v, "operation": op}}


ISS = "irons_spellbooks"
# (key, EN name, IT name, icon item, EN desc, IT desc, root rewards, branches, capstones)
# branch: (EN, IT, icon, [tier rewards x3]); capstone: (key, EN, IT, icon, EN desc, IT desc, rewards)
CLASSES = [
    ("warrior", "Warrior", "Guerriero", "minecraft:iron_sword",
     "Front-line fighter: more health and melee damage.", "Combattente in prima linea: più vita e danno corpo a corpo.",
     [attr("minecraft:generic.max_health", 4), attr("puffish_attributes:melee_damage", 0.10, "multiply_base")],
     [("Blade", "Lama", "minecraft:iron_sword", [attr("puffish_attributes:melee_damage", 0.05, "multiply_base")] * 3),
      ("Bulwark", "Baluardo", "minecraft:shield", [attr("minecraft:generic.armor", 1), attr("minecraft:generic.armor_toughness", 1),
                                                   attr("puffish_attributes:melee_resistance", 0.05, "multiply_base")]),
      ("Vigor", "Vigore", "minecraft:golden_apple", [attr("minecraft:generic.max_health", 2)] * 3)],
     [("berserker", "Berserker", "Berserker", "minecraft:netherite_axe", "+15% melee damage, +10% attack speed, 5% life steal.",
       "+15% danno corpo a corpo, +10% velocità d'attacco, 5% furto di vita.",
       [attr("puffish_attributes:melee_damage", 0.15, "multiply_base"), attr("minecraft:generic.attack_speed", 0.10, "multiply_base"),
        attr("puffish_attributes:life_steal", 0.05)]),
      ("guardian", "Guardian", "Guardiano", "minecraft:netherite_chestplate", "+4 armor, +6 health, +30% knockback resistance.",
       "+4 armatura, +6 vita, +30% resistenza al contraccolpo.",
       [attr("minecraft:generic.armor", 4), attr("minecraft:generic.max_health", 6),
        attr("minecraft:generic.knockback_resistance", 0.3)])]),
    ("ranger", "Ranger", "Ranger", "minecraft:bow",
     "Bows and crossbows: ranged damage and mobility.", "Archi e balestre: danno a distanza e mobilità.",
     [attr("puffish_attributes:ranged_damage", 0.15, "multiply_base"), attr("puffish_attributes:bow_projectile_speed", 0.10, "multiply_base")],
     [("Marksman", "Tiratore", "minecraft:arrow", [attr("puffish_attributes:ranged_damage", 0.06, "multiply_base")] * 3),
      ("Pathfinder", "Esploratore", "minecraft:leather_boots", [attr("puffish_attributes:sprinting_speed", 0.05, "multiply_base"),
                                                               attr("puffish_attributes:jump", 0.05, "multiply_base"),
                                                               attr("puffish_attributes:fall_reduction", 0.15, "multiply_base")]),
      ("Hunter", "Cacciatore", "minecraft:crossbow", [attr("puffish_attributes:crossbow_projectile_speed", 0.10, "multiply_base"),
                                                      attr("puffish_attributes:bow_projectile_speed", 0.10, "multiply_base"),
                                                      attr("puffish_attributes:tamed_damage", 0.20, "multiply_base")])],
     [("sniper", "Sniper", "Cecchino", "minecraft:spectral_arrow", "+25% ranged damage, +20% bow projectile speed.",
       "+25% danno a distanza, +20% velocità dei proiettili dell'arco.",
       [attr("puffish_attributes:ranged_damage", 0.25, "multiply_base"), attr("puffish_attributes:bow_projectile_speed", 0.20, "multiply_base")]),
      ("beastmaster", "Beastmaster", "Domatore", "minecraft:lead", "Tamed animals deal +50% damage and take 25% less.",
       "Gli animali addomesticati fanno +50% danno e ne subiscono il 25% in meno.",
       [attr("puffish_attributes:tamed_damage", 0.50, "multiply_base"), attr("puffish_attributes:tamed_resistance", 0.25, "multiply_base")])]),
    ("mage", "Mage", "Mago", "minecraft:enchanted_book",
     "Spellcaster: more mana and spell power.", "Incantatore: più mana e potere magico.",
     [attr(ISS + ":max_mana", 50), attr(ISS + ":spell_power", 0.05, "multiply_base")],
     [("Arcana", "Arcano", "minecraft:amethyst_shard", [attr(ISS + ":spell_power", 0.04, "multiply_base")] * 3),
      ("Wellspring", "Sorgente", "minecraft:lapis_lazuli", [attr(ISS + ":max_mana", 40), attr(ISS + ":mana_regen", 0.10, "multiply_base"),
                                                           attr(ISS + ":max_mana", 60)]),
      ("Focus", "Concentrazione", "minecraft:clock", [attr(ISS + ":cooldown_reduction", 0.04, "multiply_base"),
                                                     attr(ISS + ":cast_time_reduction", 0.05, "multiply_base"),
                                                     attr(ISS + ":casting_movespeed", 0.10, "multiply_base")])],
     [("elementalist", "Elementalist", "Elementalista", "minecraft:blaze_powder", "+15% fire, ice and lightning spell power.",
       "+15% potere degli incantesimi di fuoco, ghiaccio e fulmine.",
       [attr(ISS + ":fire_spell_power", 0.15, "multiply_base"), attr(ISS + ":ice_spell_power", 0.15, "multiply_base"),
        attr(ISS + ":lightning_spell_power", 0.15, "multiply_base")]),
      ("occultist", "Occultist", "Occultista", "minecraft:wither_rose", "+15% blood, eldritch and ender spell power.",
       "+15% potere degli incantesimi di sangue, eldritch ed ender.",
       [attr(ISS + ":blood_spell_power", 0.15, "multiply_base"), attr(ISS + ":eldritch_spell_power", 0.15, "multiply_base"),
        attr(ISS + ":ender_spell_power", 0.15, "multiply_base")])]),
    ("rogue", "Rogue", "Furfante", "minecraft:ender_pearl",
     "Fast and hard to see: attack speed, stealth and evasion.", "Rapido e difficile da vedere: velocità d'attacco, furtività, schivata.",
     [attr("minecraft:generic.attack_speed", 0.10, "multiply_base"), attr("puffish_attributes:stealth", 0.10, "multiply_base")],
     [("Shadow", "Ombra", "minecraft:black_dye", [attr("puffish_attributes:stealth", 0.08, "multiply_base")] * 3),
      ("Swiftness", "Rapidità", "minecraft:feather", [attr("minecraft:generic.movement_speed", 0.03, "multiply_base"),
                                                      attr("puffish_attributes:sprinting_speed", 0.06, "multiply_base"),
                                                      attr("minecraft:generic.attack_speed", 0.05, "multiply_base")]),
      ("Cutpurse", "Borseggiatore", "minecraft:gold_nugget", [attr("puffish_attributes:fortune", 1),
                                                             attr("puffish_attributes:life_steal", 0.03),
                                                             attr("puffish_attributes:armor_shred", 0.10, "multiply_base")])],
     [("assassin", "Assassin", "Assassino", "minecraft:netherite_sword", "+20% melee damage, +20% armor shred.",
       "+20% danno corpo a corpo, +20% perforazione dell'armatura.",
       [attr("puffish_attributes:melee_damage", 0.20, "multiply_base"), attr("puffish_attributes:armor_shred", 0.20, "multiply_base")]),
      ("phantom", "Phantom", "Fantasma", "minecraft:phantom_membrane", "+30% stealth, -50% fall damage, +5% speed.",
       "+30% furtività, -50% danno da caduta, +5% velocità.",
       [attr("puffish_attributes:stealth", 0.30, "multiply_base"), attr("puffish_attributes:fall_reduction", 0.50, "multiply_base"),
        attr("minecraft:generic.movement_speed", 0.05, "multiply_base")])]),
    ("cleric", "Cleric", "Chierico", "minecraft:golden_apple",
     "Healer and protector: healing, regeneration and holy magic.", "Guaritore e protettore: cure, rigenerazione e magia sacra.",
     [attr("puffish_attributes:healing", 0.20, "multiply_base"), attr("puffish_attributes:natural_regeneration", 0.20, "multiply_base")],
     [("Grace", "Grazia", "minecraft:glistering_melon_slice", [attr("puffish_attributes:healing", 0.10, "multiply_base")] * 3),
      ("Sanctity", "Santità", "minecraft:totem_of_undying", [attr("puffish_attributes:magic_resistance", 0.06, "multiply_base"),
                                                            attr(ISS + ":spell_resist", 0.05, "multiply_base"),
                                                            attr("minecraft:generic.max_health", 2)]),
      ("Devotion", "Devozione", "minecraft:beacon", [attr(ISS + ":holy_spell_power", 0.06, "multiply_base"),
                                                    attr(ISS + ":nature_spell_power", 0.06, "multiply_base"),
                                                    attr(ISS + ":max_mana", 40)])],
     [("paladin", "Paladin", "Paladino", "minecraft:golden_sword", "+4 armor, +10% melee damage, +15% holy spell power.",
       "+4 armatura, +10% danno corpo a corpo, +15% potere sacro.",
       [attr("minecraft:generic.armor", 4), attr("puffish_attributes:melee_damage", 0.10, "multiply_base"),
        attr(ISS + ":holy_spell_power", 0.15, "multiply_base")]),
      ("druid", "Druid", "Druido", "minecraft:oak_sapling", "+20% nature spell power, +30% natural regeneration.",
       "+20% potere della natura, +30% rigenerazione naturale.",
       [attr(ISS + ":nature_spell_power", 0.20, "multiply_base"), attr("puffish_attributes:natural_regeneration", 0.30, "multiply_base")])]),
    ("artisan", "Artisan", "Artigiano", "minecraft:iron_pickaxe",
     "Gatherer and builder: mining speed, fortune and cheaper repairs.", "Raccoglitore e costruttore: scavo, fortuna e riparazioni economiche.",
     [attr("puffish_attributes:mining_speed", 0.10, "multiply_base"), attr("minecraft:player.block_interaction_range", 0.5)],
     [("Prospector", "Cercatore", "minecraft:diamond_pickaxe", [attr("puffish_attributes:pickaxe_speed", 0.08, "multiply_base"),
                                                               attr("puffish_attributes:fortune", 1),
                                                               attr("puffish_attributes:pickaxe_speed", 0.08, "multiply_base")]),
      ("Woodsman", "Boscaiolo", "minecraft:iron_axe", [attr("puffish_attributes:axe_speed", 0.10, "multiply_base"),
                                                     attr("puffish_attributes:shovel_speed", 0.10, "multiply_base"),
                                                     attr("puffish_attributes:consuming_speed", 0.15, "multiply_base")]),
      ("Smith", "Fabbro", "minecraft:anvil", [attr("puffish_attributes:repair_cost", -0.10, "multiply_base"),
                                             attr("puffish_attributes:experience", 0.10, "multiply_base"),
                                             attr("minecraft:player.block_interaction_range", 0.5)])],
     [("miner", "Deep Miner", "Minatore Profondo", "minecraft:netherite_pickaxe", "+25% mining speed, +1 fortune.",
       "+25% velocità di scavo, +1 fortuna.",
       [attr("puffish_attributes:mining_speed", 0.25, "multiply_base"), attr("puffish_attributes:fortune", 1)]),
      ("engineer", "Engineer", "Ingegnere", "minecraft:piston", "+1.5 block reach, -20% repair cost, +15% experience.",
       "+1,5 portata, -20% costo di riparazione, +15% esperienza.",
       [attr("minecraft:player.block_interaction_range", 1.5), attr("puffish_attributes:repair_cost", -0.20, "multiply_base"),
        attr("puffish_attributes:experience", 0.15, "multiply_base")])]),
]

TIER_COST = (1, 2, 3)
TIER_SPENT = (0, 4, 10)      # points that must already be spent in the tree before the tier opens
CAP_COST, CAP_SPENT = 5, 18


def text(key, en):
    return {"translate": key, "fallback": en}


def describe(rewards):
    parts = []
    for r in rewards:
        d = r["data"]
        name = d["attribute"].split(":")[-1].replace("generic.", "").replace("player.", "").replace("_", " ")
        v = d["value"]
        if d["operation"] == "addition" and name in ("life steal", "knockback resistance"):
            parts.append(f"{'+' if v >= 0 else ''}{v * 100:g}% {name}")
        elif d["operation"] == "addition":
            parts.append(f"{'+' if v >= 0 else ''}{v:g} {name}")
        else:
            parts.append(f"{'+' if v >= 0 else ''}{v * 100:g}% {name}")
    return ", ".join(parts)


def describe_it(rewards):
    return describe(rewards)  # attribute names stay in English in the tooltip line; the node title is translated


def main():
    defs, skills, normal, exclusive, lang_en, lang_it = {}, {}, [], [], {}, {}
    n = len(CLASSES)
    for ci, (key, en, it, icon, den, dit, root_rw, branches, caps) in enumerate(CLASSES):
        needs_iss = any(ISS in json.dumps(x) for x in (root_rw, branches, caps))
        req = {"required_mods": [ISS]} if needs_iss else {}
        ang = 2 * math.pi * ci / n - math.pi / 2
        ux, uy = math.cos(ang), math.sin(ang)
        px, py = -uy, ux  # perpendicular

        def pos(r, off):
            return int(round(ux * r + px * off)), int(round(uy * r + py * off))

        rid = f"{key}_root"
        k = f"{NS}.{key}"
        lang_en[k], lang_it[k] = en, it
        lang_en[k + ".desc"], lang_it[k + ".desc"] = den, dit
        defs[rid] = {"title": text(k, en), "description": text(k + ".desc", den),
                     "extra_description": {"text": describe(root_rw)}, "icon": {"type": "item", "data": {"item": icon}},
                     "frame": {"type": "advancement", "data": {"frame": "challenge"}}, "rewards": root_rw +
                     [{"type": "puffish_skills:tag", "data": {"tag": "oalgocraft_class_" + key}}], "cost": 1, **req}
        x, y = pos(50, 0)
        skills[rid] = {"definition": rid, "x": x, "y": y, "root": True}
        last = []
        for bi, (ben, bit, bicon, tiers) in enumerate(branches):
            prev = rid
            for ti, rw in enumerate(tiers):
                rw = [rw] if isinstance(rw, dict) else rw   # each tier is one reward or a list of them
                did = f"{key}_b{bi}_t{ti}"
                bk = f"{NS}.{key}.branch{bi}"
                lang_en[bk], lang_it[bk] = ben, bit
                roman = ("I", "II", "III")[ti]
                defs[did] = {"title": {"translate": bk, "fallback": ben, "extra": [{"text": " " + roman}]},
                             "description": {"text": describe(rw)}, "icon": {"type": "item", "data": {"item": bicon}},
                             "frame": {"type": "advancement", "data": {"frame": "task" if ti < 2 else "goal"}},
                             "rewards": rw, "cost": TIER_COST[ti], "required_spent_points": TIER_SPENT[ti], **req}
                x, y = pos(50 + 45 * (ti + 1), (bi - 1) * 42)
                skills[did] = {"definition": did, "x": x, "y": y}
                normal.append([prev, did])
                prev = did
            last.append(prev)
        cap_ids = []
        for qi, (qk, qen, qit, qicon, qden, qdit, qrw) in enumerate(caps):
            did = f"{key}_cap_{qk}"
            ck = f"{NS}.{key}.{qk}"
            lang_en[ck], lang_it[ck] = qen, qit
            lang_en[ck + ".desc"], lang_it[ck + ".desc"] = qden, qdit
            defs[did] = {"title": text(ck, qen), "description": text(ck + ".desc", qden),
                         "extra_description": {"text": describe(qrw)}, "icon": {"type": "item", "data": {"item": qicon}},
                         "frame": {"type": "advancement", "data": {"frame": "challenge"}},
                         "rewards": qrw + [{"type": "puffish_skills:tag", "data": {"tag": "oalgocraft_subclass_" + qk}}],
                         "cost": CAP_COST, "required_spent_points": CAP_SPENT, **req}
            x, y = pos(50 + 45 * 4 + 10, (qi * 2 - 1) * 30)
            skills[did] = {"definition": did, "x": x, "y": y}
            cap_ids.append(did)
        # capstone A from branches 0/1, capstone B from branches 1/2; they exclude each other
        normal += [[last[0], cap_ids[0]], [last[1], cap_ids[0]], [last[1], cap_ids[1]], [last[2], cap_ids[1]]]
        exclusive.append([cap_ids[0], cap_ids[1]])

    lang_en[f"{NS}.category"], lang_it[f"{NS}.category"] = "Class", "Classe"
    lang_en[f"{NS}.category.desc"] = "Pick one class. Earn points from fighting, mining, crafting and from every Age you complete."
    lang_it[f"{NS}.category.desc"] = "Scegli una classe. Guadagni punti combattendo, scavando, creando e completando ogni Era."
    cat = os.path.join(OUT, "categories", "classes")
    os.makedirs(cat, exist_ok=True)
    w = lambda p, o: open(p, "w", encoding="utf-8", newline="\n").write(json.dumps(o, indent=1, ensure_ascii=False) + "\n")
    w(os.path.join(OUT, "config.json"), {"version": 3, "show_warnings": True, "categories": ["classes"]})
    w(os.path.join(cat, "category.json"), {
        "title": text(f"{NS}.category", "Class"), "description": text(f"{NS}.category.desc", lang_en[f"{NS}.category.desc"]),
        "icon": {"type": "item", "data": {"item": "minecraft:netherite_sword"}},
        "background": "textures/gui/advancements/backgrounds/adventure.png",
        "unlocked_by_default": True, "exclusive_root": True, "starting_points": 1})
    w(os.path.join(cat, "definitions.json"), defs)
    w(os.path.join(cat, "skills.json"), skills)
    w(os.path.join(cat, "connections.json"), {"normal": {"bidirectional": normal}, "exclusive": {"bidirectional": exclusive}})
    anti = {"limit_per_chunk": 20, "reset_after_seconds": 300}
    w(os.path.join(cat, "experience.json"), {
        "experience_per_level": {"type": "expression", "data": {"expression": "min(40 + level * 12, 700)"}},
        "level_limit": 60,
        "sources": [
            {"type": "puffish_skills:kill_entity", "data": {
                "variables": {"max_health": {"operations": [{"type": "get_killed_living_entity"}, {"type": "get_max_health"}]}},
                "experience": "max_health / 4", "anti_farming": anti}},
            {"type": "puffish_skills:mine_block", "data": {
                "variables": {"ore": {"operations": [{"type": "get_mined_block_state"},
                                                     {"type": "puffish_skills:test", "data": {"block": "#c:ores"}}]}},
                "experience": "ore * 2"}},
        ]})
    for code, extra in (("en_us", lang_en), ("it_it", lang_it)):
        p = os.path.join(LANG, code + ".json")
        cur = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {}
        cur = {k: v for k, v in cur.items() if not k.startswith(NS + ".")}
        cur.update(extra)
        w(p, dict(sorted(cur.items())))
    print(f"classes: {len(CLASSES)}, skills: {len(skills)}, connections: {len(normal)} normal + {len(exclusive)} exclusive")


if __name__ == "__main__":
    main()
