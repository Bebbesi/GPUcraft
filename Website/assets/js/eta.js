/* OalgoCraft — eta.html: one block per Age, built from data.js. */
(function () {
  "use strict";
  var OC = window.OC;

  /* Gear and relic recipes take the whole tag, the quest takes one item. */
  var MATERIAL_NOTE = {
    4: "Equipaggiamento e reliquia accettano qualsiasi lingotto di bronzo (#c:ingots/bronze).",
    6: "Equipaggiamento e reliquia accettano qualsiasi lingotto d'acciaio (#c:ingots/steel), per esempio quello di Epic Knights, che si ottiene fondendo un lingotto di ferro nell'altoforno."
  };
  var root = document.getElementById("ages");
  if (!OC || !root) return;
  var D = OC.D, el = OC.el;

  var navList = document.getElementById("age-nav");
  var navLinks = [];
  root.textContent = "";

  function pad2(n) { return n < 10 ? "0" + n : String(n); }

  function row(label, value) {
    return el("tr", null, [el("th", {scope: "row", text: label}), el("td", null, value)]);
  }

  function joinNodes(nodes, sep) {
    var out = [];
    nodes.forEach(function (n, i) { if (i) out.push(sep); out.push(n); });
    return out;
  }

  function bossLine(a, b) {
    var finalBoss = a.n === 16 && b.entity === "cataclysm:ender_guardian";
    var name = finalBoss ? "The Singularity" : OC.entityName(b.entity);
    var link = el("a", {href: finalBoss ? "boss.html#finale" : "boss.html#boss-" + a.n}, name);
    return el("span", null, [
      link,
      finalBoss ? el("span", {class: "muted", text: " (" + OC.entityName(b.entity) + ")"}) : null,
      b.mandatory ? null : [" ", el("span", {class: "badge opt", text: "facoltativo"})]
    ]);
  }

  function rulesCell(a) {
    if (!a.rules.length) return el("span", {class: "muted", text: "nessuna"});
    var items = [], patterns = [];
    a.rules.forEach(function (r) {
      if (r.kind === "item") items.push(OC.chip(r.value));
      else patterns.push(el("code", {title: r.kind === "tag" ? "tag: tutti gli oggetti con questo tag" : "schema: * sta per qualsiasi testo", text: r.value}));
    });
    return el("div", {class: "rules"}, [
      patterns.length ? el("p", {class: "small"}, joinNodes(patterns, " ")) : null,
      items.length ? el("div", {class: "chips"}, items) : null
    ]);
  }

  function modsCell(a) {
    var titles = [];
    a.namespaces.forEach(function (ns) {
      var t = OC.modTitle(ns);
      if (titles.indexOf(t) < 0) titles.push(t);
    });
    titles.sort(function (x, y) { return x.toLowerCase() < y.toLowerCase() ? -1 : 1; });
    if (!titles.length) return el("span", {class: "muted", text: "nessuna"});
    return el("p", {class: "mods-line"}, [
      el("strong", {text: titles.length + " mod: "}),
      titles.join(" · ")
    ]);
  }

  function dimsCell(a) {
    var parts = [];
    if (a.dimensions.length) parts.push(el("span", null, joinNodes(a.dimensions.map(OC.dimLink), ", ")));
    else parts.push(el("span", {class: "muted", text: "nessuna nuova dimensione"}));
    var sigil = "oalgocraft:attunement_age" + pad2(a.n);
    if (D.items[sigil]) {
      parts.push(el("div", {class: "small", style: "margin-top:6px"}, ["Si raggiunge con: ", OC.chip(sigil)]));
    }
    return parts;
  }

  function recipeCard(title, recipe, note) {
    var g = OC.recipeGrid(recipe);
    return el("div", {class: "recipe-card"}, [el("h4", {text: title}), g.grid, g.legend, note || null]);
  }

  D.ages.forEach(function (a) {
    var id = "eta-" + a.n;
    var gear = D.gear.filter(function (g) { return g.age === a.n; })[0];
    var material = D.recipes.materials.filter(function (r) { return r.output === a.signature; })[0];
    var relic = D.recipes.relics.filter(function (r) { return r.output === a.relic; })[0];

    // side navigation
    if (navList) {
      var link = el("a", {href: "#" + id}, [
        el("span", {class: "n", text: a.n}), OC.swatch(a.n), el("span", {text: OC.shortAge(a.name)})
      ]);
      navLinks.push(link);
      navList.appendChild(el("li", null, link));
    }

    var table = el("table", {class: "kv"}, el("tbody", null, [
      row("Quest", [
        a.count + " in tutto: " + a.mandatory + " obbligatorie, " + a.optional + " facoltative. ",
        el("a", {href: "quest.html#eta-" + a.n}, "Apri il capitolo")
      ]),
      row("Materiale dell'Età", OC.chip(a.signature)),
      row("Reliquia", OC.chip(a.relic)),
      row("Boss", el("span", null, joinNodes(a.bosses.map(function (b) { return bossLine(a, b); }), el("br")))),
      row("Equipaggiamento", gear ? [
        el("a", {href: "ricette.html#tier-" + a.n}, gear.name_it), " · 14 pezzi"
      ] : el("span", {class: "muted", text: "—"})),
      row("Dimensioni sbloccate", dimsCell(a)),
      row("Eccezioni", rulesCell(a)),
      row("Mod sbloccate", modsCell(a))
    ]));

    var side = [];
    if (material) side.push(recipeCard("Materiale: " + OC.itemName(a.signature), material,
      a.n === 16 ? el("p", {class: "small muted", text: "Un Nucleo della Singolarità cade anche dal boss finale."}) : null));
    else {
      var ns = a.signature.split(":")[0];
      side.push(el("div", {class: "recipe-card"}, [
        el("h4", {text: "Materiale: " + OC.itemName(a.signature)}),
        el("p", {class: "small"}, [
          OC.chip(a.signature), " ",
          ns === "minecraft"
            ? "è un materiale di Minecraft e si ottiene come sempre."
            : "viene da " + OC.modTitle(ns) + ". La quest del materiale vuole proprio questo lingotto."
        ]),
        MATERIAL_NOTE[a.n] ? el("p", {class: "small muted", text: MATERIAL_NOTE[a.n]}) : null
      ]));
    }
    if (relic) side.push(recipeCard("Reliquia: " + OC.itemName(a.relic), relic));

    root.appendChild(el("section", {class: "age-block", id: id, "aria-labelledby": id + "-t"}, [
      el("header", {class: "age-head"}, [
        el("span", {class: "age-num", style: "--c:" + a.color, text: a.n}),
        el("h2", {id: id + "-t", text: a.name}),
        el("p", null, [a.subtitle, " ", el("span", {class: "muted", lang: "en", text: "· " + a.name_en})])
      ]),
      el("div", {class: "age-grid"}, [
        table,
        el("div", {class: "age-side"}, side)
      ])
    ]));
  });

  OC.sideNav(navLinks);
  OC.revealHash();
})();
