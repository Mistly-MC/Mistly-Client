//  ███╗   ███╗██╗███████╗████████╗██╗     ██╗   ██╗
//  ████╗ ████║██║██╔════╝╚══██╔══╝██║     ╚██╗ ██╔╝
//  ██╔████╔██║██║███████╗   ██║   ██║      ╚████╔╝
//  ██║╚██╔╝██║██║╚════██║   ██║   ██║       ╚██╔╝
//  ██║ ╚═╝ ██║██║███████║   ██║   ███████╗   ██║
//  ╚═╝     ╚═╝╚═╝╚══════╝   ╚═╝   ╚══════╝   ╚═╝
//
//  Mistly Client · https://mistly.cc
//  Code : https://github.com/Mistly-MC/Mistly-Client
//  Discord : https://discord.mistly.cc
//  Contact : hi@mistly.cc
//  Misty License 1.0 : free to use, modify and share, not to sell (LICENSE.txt)
//
// Checks that every translation key is in every language: each lang/ folder of the mod
// (src/ and legacy/*/) must have the same keys in all its files (JSON for Fabric, .lang
// for Forge). Run from the root of the repo: node .github/scripts/check-lang.js

const fs = require("fs");
const path = require("path");

const LANGUAGES = ["en_us", "fr_fr", "es_es", "it_it", "ru_ru"];
const roots = ["src", ...fs.readdirSync("legacy").map(v => path.join("legacy", v, "src"))];

function keys(file) {
  const text = fs.readFileSync(file, "utf8").replace(/^﻿/, "");
  if (file.endsWith(".json")) return new Set(Object.keys(JSON.parse(text)));
  return new Set(text.split(/\r?\n/)
    .filter(line => line.trim() && !line.startsWith("#") && line.includes("="))
    .map(line => line.slice(0, line.indexOf("=")).trim()));
}

let problems = 0;
for (const root of roots) {
  const dir = path.join(root, "main", "resources", "assets", "misty", "lang");
  if (!fs.existsSync(dir)) continue;
  const files = fs.readdirSync(dir);
  const ext = files.some(f => f.endsWith(".json")) ? ".json" : ".lang";
  const sets = {};
  const names = {};
  for (const lang of LANGUAGES) {
    // before 1.11 the game names them en_US.lang: compare without case
    const name = files.find(f => f.toLowerCase() === lang + ext);
    if (!name) {
      console.log(`::error file=${path.join(dir, lang + ext)}::missing language file`);
      problems++;
      continue;
    }
    names[lang] = name;
    sets[lang] = keys(path.join(dir, name));
  }
  const all = new Set(Object.values(sets).flatMap(s => [...s]));
  for (const [lang, set] of Object.entries(sets)) {
    const missing = [...all].filter(k => !set.has(k)).sort();
    for (const key of missing) {
      console.log(`::error file=${path.join(dir, names[lang])}::missing key ${key}`);
    }
    problems += missing.length;
  }
  console.log(`${dir}: ${all.size} keys, ${Object.keys(sets).length} languages`);
}

if (problems) {
  console.log(`${problems} missing translation(s)`);
  process.exit(1);
}
console.log("Every key is in every language");
