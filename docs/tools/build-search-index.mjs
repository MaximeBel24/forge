// Construit l'index de recherche de la formation : docs/assets/search-index.js
// À relancer après chaque nouveau cours ou TP :  node docs/tools/build-search-index.mjs
//
// Chaque section (titre h2 ou h3) d'un cours ou d'un TP devient une entrée, avec son lien direct.
// S'y ajoutent les lignes des lexiques des modules et les ADR. Le résultat est un fichier JavaScript,
// et non du JSON : il se charge avec une balise <script>, même quand la page est ouverte par double-clic.
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const DOCS = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const FORMATION = path.join(DOCS, "formation");
const entries = [];

const decode = (s) => s.replace(/&nbsp;/g, " ").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, "\"")
  .replace(/&#39;/g, "'").replace(/&amp;/g, "&");
// Les balises en ligne (code, em, a…) disparaissent sans laisser d'espace, les autres deviennent un espace.
const INLINE = /<\/?(a|b|code|em|i|kbd|mark|small|span|strong|sub|sup)\b[^>]*>/g;
const text = (html) => decode(html.replace(/<(script|style)[\s\S]*?<\/\1>/g, " ").replace(INLINE, "").replace(/<[^>]+>/g, " "))
  .replace(/\s+/g, " ").trim();
const mdText = (md) => md.replace(/`/g, "").replace(/\*/g, "").replace(/\[([^\]]+)\]\([^)]*\)/g, "$1").trim();

function moduleTitle(moduleDir) {
  const readme = fs.readFileSync(path.join(FORMATION, moduleDir, "README.md"), "utf8").replace(/\r/g, "");
  return readme.split("\n")[0].replace(/^#\s*/, "").trim();
}

// ---------- Les cours et les TP, section par section ----------
for (const moduleDir of fs.readdirSync(FORMATION).sort()) {
  const mPath = path.join(FORMATION, moduleDir);
  if (!fs.statSync(mPath).isDirectory()) continue;
  const mNum = +moduleDir.match(/module-(\d+)/)[1];

  for (const stepDir of fs.readdirSync(mPath).sort()) {
    for (const kind of ["cours", "tp"]) {
      const file = path.join(mPath, stepDir, `${kind}.html`);
      if (!fs.existsSync(file)) continue;
      const html = fs.readFileSync(file, "utf8");
      const url = `formation/${moduleDir}/${stepDir}/${kind}.html`;
      const pageTitle = text((html.match(/<h1[^>]*>([\s\S]*?)<\/h1>/) || [, stepDir])[1]);
      const sNum = +stepDir.match(/^(\d+)/)[1];
      const where = `Module ${mNum} · Étape ${sNum} · ${kind === "cours" ? "Cours" : "TP"}`;

      const start = html.indexOf('<main class="content">');
      const end = html.indexOf('<nav class="page-nav">');
      const main = html.slice(start, end > start ? end : undefined);

      // On découpe aux titres qui ont un identifiant, ou aux sections qui en ont un.
      const marks = [...main.matchAll(/<(h2|h3|section)\b[^>]*\bid="([^"]+)"[^>]*>/g)];
      const heroEnd = main.indexOf("</section>");
      entries.push({ t: pageTitle, m: where, u: url, x: text(main.slice(0, heroEnd)).slice(0, 600) });

      marks.forEach((mark, n) => {
        const from = mark.index;
        const to = n + 1 < marks.length ? marks[n + 1].index : main.length;
        const chunk = main.slice(from, to);
        const heading = text((chunk.match(/<h[23][^>]*>([\s\S]*?)<\/h[23]>/) || [, ""])[1].replace(/<span class="num">[^<]*<\/span>/, ""));
        const body = text(chunk.replace(/<h[23][^>]*>[\s\S]*?<\/h[23]>/, ""));
        if (!heading && !body) return;
        entries.push({ t: heading ? `${pageTitle} › ${heading.replace(/^\d+\.?\s+/, "")}` : pageTitle, m: where, u: `${url}#${mark[2]}`, x: body });
      });
    }
  }

  // ---------- Le lexique du module ----------
  const readme = fs.readFileSync(path.join(mPath, "README.md"), "utf8").replace(/\r/g, "");
  const lexicon = readme.split(/^## Lexique\s*$/m)[1];
  if (lexicon) {
    for (const row of lexicon.split("\n")) {
      const cells = row.match(/^\|(.+)\|(.+)\|\s*$/);
      if (!cells || /^[-\s|]+$/.test(row) || /Terme/.test(cells[1])) continue;
      entries.push({ t: `Lexique › ${mdText(cells[1])}`, m: moduleTitle(moduleDir), u: `assets/md.html?f=formation/${moduleDir}/README.md#lexique`, x: mdText(cells[2]) });
    }
  }
}

// ---------- Les décisions (ADR) ----------
const decisions = path.join(DOCS, "decisions");
for (const f of fs.readdirSync(decisions).sort()) {
  if (!f.endsWith(".md")) continue;
  const md = fs.readFileSync(path.join(decisions, f), "utf8").replace(/\r/g, "");
  const title = md.split("\n")[0].replace(/^#\s*/, "");
  entries.push({ t: `ADR ${title}`, m: "Les décisions", u: `assets/md.html?f=decisions/${f}`, x: mdText(md.split("\n").slice(1).join(" ")).replace(/\s+/g, " ") });
}

const out = path.join(DOCS, "assets", "search-index.js");
fs.writeFileSync(out, "// Généré par docs/tools/build-search-index.mjs : ne pas modifier à la main.\nwindow.FORGE_SEARCH = "
  + JSON.stringify(entries) + ";\n");
console.log(`${entries.length} entrées, ${(fs.statSync(out).size / 1024).toFixed(0)} Ko → ${path.relative(DOCS, out)}`);
