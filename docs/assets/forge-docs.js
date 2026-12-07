// Forge · comportements communs des supports de formation (version d'essai)

(function () {
  "use strict";

  // Le stockage local peut être indisponible (navigation privée, fichier local bloqué) : on ne casse rien.
  function load(key) {
    try { return localStorage.getItem(key); } catch (e) { return null; }
  }
  function store(key, value) {
    try { localStorage.setItem(key, value); } catch (e) { /* rien */ }
  }

  // ---------- Thème clair / sombre ----------
  var root = document.documentElement;
  var savedTheme = load("forge-docs-theme");
  if (savedTheme === "light" || savedTheme === "dark") {
    root.setAttribute("data-theme", savedTheme);
  }
  document.querySelectorAll("[data-theme-toggle]").forEach(function (button) {
    button.addEventListener("click", function () {
      var current = root.getAttribute("data-theme")
        || (window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
      var next = current === "dark" ? "light" : "dark";
      root.setAttribute("data-theme", next);
      store("forge-docs-theme", next);
    });
  });

  // ---------- Coloration du code ----------
  if (window.hljs) {
    window.hljs.configure({ ignoreUnescapedHTML: true });
    document.querySelectorAll("pre code[class*='language-']").forEach(function (block) {
      if (!block.querySelector("mark")) {       // les blocs annotés à la main gardent leurs marques
        window.hljs.highlightElement(block);
      }
    });
  }

  // ---------- Boutons « Copier » ----------
  function copyText(text, button) {
    var done = function () {
      var label = button.textContent;
      button.textContent = "Copié ✓";
      setTimeout(function () { button.textContent = label; }, 1400);
    };
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(done, function () {});
    }
  }
  document.querySelectorAll("figure.code").forEach(function (figure) {
    if (figure.hasAttribute("data-no-copy")) { return; }
    var pre = figure.querySelector("pre");
    var button = document.createElement("button");
    button.className = "copy-btn";
    button.type = "button";
    button.textContent = "Copier";
    button.addEventListener("click", function () { copyText(pre.innerText.trim(), button); });
    figure.appendChild(button);
  });
  document.querySelectorAll(".commit").forEach(function (line) {
    var button = document.createElement("button");
    button.className = "copy-btn";
    button.type = "button";
    button.textContent = "Copier";
    button.addEventListener("click", function () { copyText(line.querySelector("code").innerText.trim(), button); });
    line.appendChild(button);
  });

  // ---------- Sommaire : la section en cours de lecture ----------
  var tocLinks = Array.prototype.slice.call(document.querySelectorAll(".toc a[href^='#']"));
  if (tocLinks.length && "IntersectionObserver" in window) {
    var byId = {};
    tocLinks.forEach(function (link) { byId[link.getAttribute("href").slice(1)] = link; });
    var observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting && byId[entry.target.id]) {
          tocLinks.forEach(function (l) { l.classList.remove("active"); });
          byId[entry.target.id].classList.add("active");
        }
      });
    }, { rootMargin: "-20% 0px -70% 0px" });
    Object.keys(byId).forEach(function (id) {
      var section = document.getElementById(id);
      if (section) { observer.observe(section); }
    });
  }

  // ---------- Recherche dans tout le cours ----------
  // Une lettre accentuée devient sa lettre de base, en gardant la même longueur de texte,
  // pour pouvoir retrouver la position d'un mot dans le texte d'origine.
  function fold(text) {
    var out = "";
    for (var k = 0; k < text.length; k++) {
      var c = text[k].normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();
      out += c.length ? c[0] : text[k];
    }
    return out;
  }
  function escapeHtml(s) {
    return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
  }
  function terms(query) {
    return fold(query).split(/\s+/).filter(function (w) { return w.length > 0; });
  }
  function highlight(text, words) {
    var folded = fold(text), marks = [];
    words.forEach(function (w) {
      var from = 0, at;
      while ((at = folded.indexOf(w, from)) >= 0) { marks.push([at, at + w.length]); from = at + w.length; }
    });
    marks.sort(function (a, b) { return a[0] - b[0]; });
    var html = "", pos = 0;
    marks.forEach(function (m) {
      if (m[0] < pos) { return; }
      html += escapeHtml(text.slice(pos, m[0])) + "<mark>" + escapeHtml(text.slice(m[0], m[1])) + "</mark>";
      pos = m[1];
    });
    return html + escapeHtml(text.slice(pos));
  }

  // Un champ de recherche dans la barre du haut de chaque page, qui renvoie vers le sommaire.
  var brand = document.querySelector(".topbar .brand");
  var actions = document.querySelector(".topbar .actions");
  if (brand && actions && !document.querySelector("[data-search-input]")) {
    var form = document.createElement("form");
    form.className = "topsearch";
    form.action = brand.getAttribute("href");
    form.innerHTML = '<input type="search" name="q" placeholder="Rechercher…" aria-label="Rechercher dans le cours">';
    actions.insertBefore(form, actions.firstChild);
  }

  // La recherche elle-même, sur la page du sommaire.
  var searchInput = document.querySelector("[data-search-input]");
  var resultsBox = document.querySelector("[data-search-results]");
  if (searchInput && resultsBox && window.FORGE_SEARCH) {
    // Un titre d'entrée a la forme « Page › Section » : la section compte plus que la page,
    // sinon toutes les sections d'une page dont le titre contient le mot remonteraient ensemble.
    var index = window.FORGE_SEARCH.map(function (e) {
      var parts = e.t.split(" › ");
      return { e: e, fh: fold(parts[parts.length - 1]).trim(), ft: fold(e.t), fx: fold(e.x) };
    });

    var runSearch = function () {
      var query = searchInput.value.trim();
      var words = terms(query);
      if (!words.length) { resultsBox.hidden = true; resultsBox.innerHTML = ""; return; }
      var phrase = words.join(" ");

      var hits = [];
      index.forEach(function (item) {
        var score = 0;
        for (var w = 0; w < words.length; w++) {
          var inHeading = item.fh.indexOf(words[w]) >= 0;
          var inTitle = item.ft.indexOf(words[w]) >= 0;
          var count = item.fx.split(words[w]).length - 1;
          if (!inTitle && !count) { return; }                       // chaque mot doit être présent
          score += (inHeading ? 10 : inTitle ? 3 : 0) + Math.min(count, 8);
        }
        if (item.fh.indexOf(phrase) >= 0) { score += 15; }           // l'expression entière dans le titre de la section
        if (item.fh === phrase) { score += 20; }                     // … ou le titre, exactement
        if (item.e.t.indexOf("Lexique") === 0) { score += 4; }       // une définition est souvent ce qu'on cherche
        hits.push({ item: item, score: score });
      });
      hits.sort(function (a, b) { return b.score - a.score; });

      var shown = hits.slice(0, 40);
      resultsBox.hidden = false;
      if (!hits.length) {
        resultsBox.innerHTML = '<p class="search-count">Aucun résultat. Essaie un seul mot, ou le début d\'un mot : « transac », « paresseux ».</p>';
        return;
      }
      resultsBox.innerHTML = '<p class="search-count">' + hits.length + " résultat" + (hits.length > 1 ? "s" : "")
        + (hits.length > shown.length ? ", les " + shown.length + " plus pertinents" : "") + "</p>"
        + shown.map(function (h) {
          var e = h.item.e, at = Math.max(0, h.item.fx.indexOf(words[0]));
          var start = Math.max(0, at - 90);
          var snippet = (start > 0 ? "… " : "") + e.x.slice(start, start + 260) + (e.x.length > start + 260 ? " …" : "");
          var link = e.u;                                             // une page HTML : on transmet le mot, pour le surligner
          if (e.u.indexOf("assets/") !== 0) {
            var parts = e.u.split("#");
            link = parts[0] + "?q=" + encodeURIComponent(query) + (parts[1] ? "#" + parts[1] : "");
          }
          return '<a class="search-hit" href="' + link + '"><span class="hit-where">' + escapeHtml(e.m) + "</span>"
            + '<span class="hit-title">' + highlight(e.t, words) + "</span>"
            + '<span class="hit-text">' + highlight(snippet, words) + "</span></a>";
        }).join("");
    };

    var timer;
    searchInput.addEventListener("input", function () { clearTimeout(timer); timer = setTimeout(runSearch, 120); });
    var initial = new URLSearchParams(location.search).get("q");
    if (initial) {                                                  // venu du champ d'une autre page
      searchInput.value = initial;
      runSearch();
      searchInput.closest("form").scrollIntoView({ block: "start" });
    }
  }

  // Arrivé depuis un résultat : on surligne le mot cherché dans la page.
  var arrivedWith = new URLSearchParams(location.search).get("q");
  var pageContent = document.querySelector("main.content");
  if (arrivedWith && pageContent && !searchInput) {
    var words = terms(arrivedWith);
    var walker = document.createTreeWalker(pageContent, NodeFilter.SHOW_TEXT);
    var nodes = [];
    while (walker.nextNode()) { nodes.push(walker.currentNode); }
    nodes.forEach(function (node) {
      var folded = fold(node.nodeValue);
      if (!words.some(function (w) { return folded.indexOf(w) >= 0; })) { return; }
      var span = document.createElement("span");
      span.innerHTML = highlight(node.nodeValue, words);
      span.querySelectorAll("mark").forEach(function (m) { m.className = "found"; });
      node.parentNode.replaceChild(span, node);
    });
  }

  // ---------- Critères de validation cochables, mémorisés dans le navigateur ----------
  document.querySelectorAll(".checklist[data-key]").forEach(function (list) {
    var key = "forge-docs-" + list.getAttribute("data-key");
    var saved = {};
    try { saved = JSON.parse(load(key) || "{}"); } catch (e) { saved = {}; }
    var boxes = Array.prototype.slice.call(list.querySelectorAll("input[type=checkbox]"));
    var bar = document.querySelector("[data-progress-for='" + list.getAttribute("data-key") + "']");
    var label = document.querySelector("[data-progress-label-for='" + list.getAttribute("data-key") + "']");

    function refresh() {
      var done = 0;
      boxes.forEach(function (box) {
        box.closest("li").classList.toggle("done", box.checked);
        if (box.checked) { done++; }
      });
      if (bar) { bar.style.width = (100 * done / boxes.length) + "%"; }
      if (label) { label.textContent = done + " / " + boxes.length + " critères validés"; }
    }

    boxes.forEach(function (box, index) {
      if (saved[index] !== undefined) { box.checked = saved[index]; }
      box.addEventListener("change", function () {
        saved[index] = box.checked;
        store(key, JSON.stringify(saved));
        refresh();
      });
    });
    refresh();
  });
})();
