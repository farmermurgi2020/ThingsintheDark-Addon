// The small extra data sheet for the add-on's page: Entity 002, supplement "Voice" (owner, 2026-12-31). Same look as the main mod's sheets.
//   node tools/workshop/datasheet.js   -> Content/datasheet_mimic_voice.jpg (1280x720, git-ignored)
// Picture and fonts from the repos next door. Needs Edge and ffmpeg. Say what it does, never how to beat it.
const fs = require("fs"), path = require("path"), { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const ROOT = path.join(__dirname, "..", ".."), OUT = path.join(ROOT, "Content");
const FONTS = path.join(ROOT, "..", "FMG-ServerManagmentTool", "java", "res", "fonts");
const PIC = path.join(ROOT, "..", "FMG-Things-in-the-Dark", "content", "Image", "mimic_cctv.png");
const EDGE = "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe";
const u = (...p) => pathToFileURL(path.join(...p)).href;
// one voice, twice: the same wave on both tracks
let seed = 7; const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
const wave = Array.from({ length: 58 }, (_, i) => { const s = Math.abs(Math.sin(i / 58 * Math.PI * 4)) * Math.sin(i / 58 * Math.PI); return 3 + 44 * s * (.45 + .55 * rnd()); });
const track = (from, colour) => wave.map((h, i) => `<rect x="${from + i * 4}" y="${(27 - h / 2).toFixed(1)}" width="2.6" height="${h.toFixed(1)}" fill="${colour}"/>`).join("");
const line = (who, time, from, colour) => `<div class="t"><b style="color:${colour}">${who}</b><i>${time}</i><svg width="516" height="54"><path d="M0 27H516" stroke="#2c3542" stroke-width="2"/>${track(from, colour)}</svg></div>`;
const html = `<!doctype html><meta charset="utf-8"><style>
@font-face{font-family:Anton;src:url("${u(FONTS, "Anton-Regular.ttf")}")}
@font-face{font-family:Oswald;src:url("${u(FONTS, "Oswald-Medium.ttf")}")}
@font-face{font-family:Inter;src:url("${u(FONTS, "Inter-Medium.ttf")}")}
*{box-sizing:border-box;margin:0}
body{width:1280px;height:720px;overflow:hidden;background:#0b0f15;color:#e6e2d6;font:23px/1.4 Inter}
.sheet{position:absolute;inset:14px;border:4px solid #4c4f49;outline:3px solid #1a0d0c;background:#10151d;padding:24px 32px;display:grid;grid-template-columns:548px 1fr;grid-template-rows:auto 1fr;gap:20px 34px}
header{grid-column:1/3;display:flex;justify-content:space-between;align-items:flex-end;border-bottom:3px solid #8e1b1f;padding-bottom:12px}
h1{font:66px/1.05 Anton;letter-spacing:1.5px;text-transform:uppercase;color:#efe9da}
.k{font:20px/1.3 Oswald;letter-spacing:2px;text-transform:uppercase;color:#9fb0c6}
.no{text-align:right}.no b{display:block;font:38px/1.15 Anton;color:#d4252b}
.left{display:grid;grid-template-rows:252px 1fr;gap:18px;min-height:0}
figure{position:relative;border:3px solid #39424f;overflow:hidden;background:#05070a}
figcaption{position:absolute;left:0;top:0;background:#8e1b1f;color:#fff;font:18px/1 Oswald;letter-spacing:2px;text-transform:uppercase;padding:7px 12px 8px}
img{width:100%;height:100%;object-fit:cover;display:block}
.cam{position:absolute;left:13px;right:13px;bottom:9px;display:flex;justify-content:space-between;font:700 18px/1 Consolas,monospace;color:#e4e8f2;opacity:.85;text-shadow:2px 2px 0 #000}
.audio{padding:44px 13px 0}.t{position:relative;height:88px}.t b{font:17px/1 Oswald;letter-spacing:2px;text-transform:uppercase}.t i{position:absolute;right:0;top:0;font:700 17px/1 Consolas,monospace;color:#9fb0c6}.t svg{display:block;margin-top:5px}
.info{display:flex;flex-direction:column;justify-content:space-between;min-height:0}
h2{font:23px/1.2 Oswald;letter-spacing:2.5px;text-transform:uppercase;color:#d8474b;margin-bottom:5px}
.hint{border:3px solid #8e1b1f;background:#1b1216;padding:14px 20px}.hint p{font-size:25px;color:#fff}
</style><div class="sheet"><header><div><div class="k">Supplement to the data sheet</div><h1>The Mimic: Voice</h1></div>
<div class="no"><b>Entity 002-V</b><span class="k">Voice add-on</span></div></header>
<div class="left"><figure><img src="${pathToFileURL(PIC).href}"><div class="cam"><span>CAM 02 + AUDIO</span><span>03:14:09 AM</span></div><figcaption>On record</figcaption></figure>
<figure class="audio"><figcaption>Same voice, two sources</figcaption>${line("Survivor", "03:14:02", 8, "#8fb2dc")}${line("Entity 002", "03:14:09", 270, "#d4353a")}</figure></div>
<div class="info"><section><h2>New finding</h2><p>It no longer copies only your face. It has learned to use <b>your voice</b>.</p></section>
<section><h2>Behaviour</h2><p>Speak near your copy, and your own words come back to you, like a bad radio.</p></section>
<section><h2>After a takeover</h2><p>The body it takes keeps talking. Everyone near it hears the last things its owner said, until somebody puts it down.</p></section>
<section class="hint"><h2>Hint</h2><p>If a dead friend calls you over, think twice.</p></section></div></div>`;
fs.mkdirSync(OUT, { recursive: true });
const page = path.join(OUT, "sheet.html"), png = path.join(OUT, "sheet.png"), jpg = path.join(OUT, "datasheet_mimic_voice.jpg");
fs.writeFileSync(page, html);
execFileSync(EDGE, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", "--window-size=1280,720", "--virtual-time-budget=3000", "--screenshot=" + png, pathToFileURL(page).href], { stdio: "ignore", timeout: 60000 });
execFileSync("ffmpeg", ["-v", "error", "-y", "-i", png, "-q:v", "2", jpg]);
fs.unlinkSync(page); fs.unlinkSync(png);
console.log(jpg, Math.round(fs.statSync(jpg).size / 1024) + " KB");
