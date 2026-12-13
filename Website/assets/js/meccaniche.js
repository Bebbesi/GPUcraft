/* OalgoCraft — meccaniche.html: the key bindings the pack sets, with search. */
(function () {
  "use strict";
  var OC = window.OC;
  var body = document.querySelector("#keys tbody");
  if (!OC || !body) return;
  var D = OC.D, el = OC.el;

  function norm(s) { return String(s).toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, ""); }

  var rows = D.keys.map(function (k) {
    var keys = k.key.split(" + ").map(function (part, i) {
      return [i ? " + " : null, el("kbd", {text: part})];
    });
    var tr = el("tr", null, [
      el("td", {class: "nowrap"}, keys),
      el("td", {text: k.label}),
      el("td", {text: k.mod})
    ]);
    body.appendChild(tr);
    return {tr: tr, text: norm([k.key, k.label, k.mod].join(" "))};
  });

  var search = document.getElementById("k-search");
  if (search) search.addEventListener("input", function () {
    var words = norm(search.value).split(/\s+/).filter(Boolean);
    rows.forEach(function (r) {
      r.tr.hidden = !words.every(function (w) { return r.text.indexOf(w) >= 0; });
    });
  });

  OC.revealHash();
})();
