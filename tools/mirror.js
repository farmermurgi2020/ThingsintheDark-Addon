// Mirror the mod folder to Zomboid\mods without wiping it first (2026-12-19: rm -rf stopped halfway on sound files the
// running game held open and left the copy without its Lua). Copies only files whose bytes differ, then removes files
// the repo no longer has. A file the game holds open is reported, not fatal; the run exits 1 if the copy isn't exact.
//   node tools/mirror.js <src> <dest>
const fs = require("fs");
const path = require("path");

const [src, dest] = process.argv.slice(2);
if (!src || !dest) { console.error("usage: node tools/mirror.js <src> <dest>"); process.exit(2); }

function walk(dir, base = dir, out = []) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walk(p, base, out); else out.push(path.relative(base, p));
  }
  return out;
}
const same = (a, b) => { try { return fs.readFileSync(a).equals(fs.readFileSync(b)); } catch { return false; } };

let copied = 0, removed = 0;
const problems = [];
const want = new Set(walk(src));
for (const rel of want) {
  const s = path.join(src, rel), d = path.join(dest, rel);
  if (same(s, d)) continue;
  try { fs.mkdirSync(path.dirname(d), { recursive: true }); fs.copyFileSync(s, d); copied++; }
  catch (e) { problems.push(`could not copy ${rel}: ${e.code || e.message}`); }
}
if (fs.existsSync(dest)) for (const rel of walk(dest)) {
  if (want.has(rel)) continue;
  try { fs.unlinkSync(path.join(dest, rel)); removed++; }
  catch (e) { problems.push(`could not remove ${rel}: ${e.code || e.message}`); }
}
console.log(`   ${want.size} files: ${copied} copied, ${removed} removed, ${want.size - copied} already the same`);
for (const p of problems) console.log("   ! " + p + " (is the game running? close it and ship again)");
process.exit(problems.length ? 1 : 0);
