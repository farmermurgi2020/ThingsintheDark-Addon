// The pieces of shader of java/look as one Java class. Usage: node tools/make-glsl.js <Glsl.java> <folder: the three whole pieces, for the checks>
const fs = require("fs"), D = __dirname + "/../java/look/titd/look/", read = f => fs.readFileSync(D + f, "utf8").replace(/\r\n/g, "\n");
// The layers of the fire, the innermost first: how large (1 = as in the game's own view) and how dark. SKIN: how dark the innermost flames are where they lick over its body: hardly, its belly must stay visible (owner, test VD1).
const SIZE = [.43, .59, .78, 1], DARK = [1, .88, .74, .6], SKIN = .2;
const num = x => x.toFixed(3), list = l => `float[${l.length}](${l.map(num).join(", ")})`;
const plain = t => t.split("\n").filter(l => l && !/^\s*\/\//.test(l) || /^\s*\/\/(WHERE|DARK|LAYERS|BLAZE)$/.test(l)).map(l => l.replace(/ {10}\/\/.*/, "")).join("\n") + "\n";
const put = (text, mark, what) => { const m = text.match(new RegExp("^( *)//" + mark + "\\n", "m")); if (!m) throw Error("no place for " + mark); return text.replace(m[0], () => what.split("\n").filter(l => l).map(l => m[1] + l + "\n").join("")); };
const layers = clock => put(plain(read("layers.glsl")), "BLAZE", read("blaze.glsl")).replace(/\bSIZES\b/g, list(SIZE)).replace(/\bDARKS\b/g, list(DARK)).replace(/\bLAYERS\b/g, String(SIZE.length)).replace(/\bCLOCK\b/g, clock);
const dark = put(plain(read("dark.glsl")), "LAYERS", layers("mimicSize.w")), where = plain(read("where.glsl"));
const out = {
  MIMIC: put(put(plain(read("mimic.glsl")), "WHERE", where), "BLAZE", read("blaze.glsl")).replace(/\bSKIN\b/g, num(SKIN)).replace(/\bLEAST\b/g, num(SIZE[0])),
  SURFACE: put(plain(read("dark_surface.glsl")), "DARK", dark),
  BODY: put(put(read("dark_body.glsl"), "WHERE", where), "DARK", dark),
  SKY_VERT: read("sky.vert"), SKY_FRAG: put(read("sky.frag"), "LAYERS", layers("fClock")),
};
fs.writeFileSync(process.argv[2], "package titd.look;\n\nfinal class Glsl {\n" + Object.entries(out).map(([k, t]) => `    static final String ${k} = """\n${t.replace(/\\/g, "\\\\")}""";\n`).join("") + "}\n");
if (process.argv[3]) for (const k of ["MIMIC", "SURFACE", "BODY"]) fs.writeFileSync(process.argv[3] + "/" + k.toLowerCase() + ".glsl", out[k]);
