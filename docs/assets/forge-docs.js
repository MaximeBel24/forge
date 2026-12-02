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

  // ---------- Filtre du sommaire : ne garder que les étapes qui contiennent le texte tapé ----------
  var filterInput = document.querySelector("[data-filter-input]");
  if (filterInput) {
    var normalize = function (text) {
      return text.toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, "");   // sans accents
    };
    var groups = Array.prototype.slice.call(document.querySelectorAll("[data-filter-group]"));
    var empty = document.querySelector(".filter-empty");
    filterInput.addEventListener("input", function () {
      var query = normalize(filterInput.value.trim());
      var anyVisible = false;
      groups.forEach(function (group) {
        var groupText = normalize(group.querySelector("header").textContent);
        var items = Array.prototype.slice.call(group.querySelectorAll("[data-filter-item]"));
        var visibleItems = 0;
        items.forEach(function (item) {
          var match = !query || groupText.indexOf(query) >= 0 || normalize(item.textContent).indexOf(query) >= 0;
          item.style.display = match ? "" : "none";
          if (match) { visibleItems++; }
        });
        var showGroup = visibleItems > 0 || (!items.length && (!query || groupText.indexOf(query) >= 0));
        group.style.display = showGroup ? "" : "none";
        if (showGroup) { anyVisible = true; }
      });
      if (empty) { empty.style.display = anyVisible ? "none" : "block"; }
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
