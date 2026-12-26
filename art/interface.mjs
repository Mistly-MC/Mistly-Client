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
// Writes the interface's outlines, drawn in game at the exact size needed (see draw/Outlines.java):
// the Geist font (three weights, Latin and Cyrillic, with its kerning) and the icons (icons.json,
// Lucide's paths). Run from art/: node interface.mjs

import { readFileSync, writeFileSync } from 'node:fs';

const OUT = '../shared/src/main/resources/assets/misty/ui/outlines.bin';
const WEIGHTS = ['Regular', 'Medium', 'SemiBold'];
/** ASCII, Latin-1, Latin Extended-A, Romanian, Cyrillic, then the punctuation of the interface. */
const RANGES = [[0x20, 0x7e], [0xa0, 0xff], [0x100, 0x17f], [0x218, 0x21b], [0x400, 0x45f], [0x490, 0x491], [0x2010, 0x2015], [0x2018, 0x201e], [0x2022, 0x2022], [0x2026, 0x2026], [0x2039, 0x203a], [0x20ac, 0x20ac], [0x2116, 0x2116], [0x2122, 0x2122], [0x2190, 0x2193], [0x2212, 0x2212]];

// ── the font ──
class Font {
	constructor(file) {
		const b = this.b = readFileSync(file);
		this.t = {};
		for (let i = 0, n = b.readUInt16BE(4); i < n; i++) this.t[b.toString('latin1', 12 + i * 16, 16 + i * 16)] = b.readUInt32BE(20 + i * 16);
		this.em = b.readUInt16BE(this.t.head + 18);
		this.long = b.readInt16BE(this.t.head + 50) === 1;
		this.ascent = b.readInt16BE(this.t.hhea + 4);
		this.descent = b.readInt16BE(this.t.hhea + 6);
		this.metrics = b.readUInt16BE(this.t.hhea + 34);
		this.cap = b.readInt16BE(this.t['OS/2'] + 88);
		this.map = new Map();
		const c = this.t.cmap;
		for (let i = 0, n = b.readUInt16BE(c + 2); i < n; i++) {
			const s = c + b.readUInt32BE(c + 8 + i * 8), f = b.readUInt16BE(s);
			if (f === 12) for (let g = 0, k = b.readUInt32BE(s + 12); g < k; g++) { const o = s + 16 + g * 12, a = b.readUInt32BE(o), z = b.readUInt32BE(o + 4), first = b.readUInt32BE(o + 8); for (let p = a; p <= z; p++) this.map.set(p, first + p - a); }
			if (f === 4) {
				const k = b.readUInt16BE(s + 6) / 2;
				for (let g = 0; g < k; g++) {
					const end = b.readUInt16BE(s + 14 + g * 2), start = b.readUInt16BE(s + 16 + k * 2 + g * 2), delta = b.readInt16BE(s + 16 + k * 4 + g * 2), ro = s + 16 + k * 6 + g * 2, r = b.readUInt16BE(ro);
					for (let p = start; p <= end && p < 0xffff; p++) { let id = r ? b.readUInt16BE(ro + r + (p - start) * 2) : p; if (r && !id) continue; id = (id + delta) & 0xffff; if (id && !this.map.has(p)) this.map.set(p, id); }
				}
			}
		}
	}
	advance(id) { return this.b.readUInt16BE(this.t.hmtx + Math.min(id, this.metrics - 1) * 4); }
	/** The contours of a glyph: lists of [x, y, on the curve]. */
	contours(id) {
		const b = this.b, l = this.t.loca, at = i => this.long ? b.readUInt32BE(l + i * 4) : b.readUInt16BE(l + i * 2) * 2;
		if (at(id) === at(id + 1)) return [];
		let o = this.t.glyf + at(id); const n = b.readInt16BE(o); o += 10;
		if (n < 0) {
			const out = [];
			for (let flags = 32; flags & 32;) {
				flags = b.readUInt16BE(o); const g = b.readUInt16BE(o + 2); o += 4;
				let dx, dy; if (flags & 1) { dx = b.readInt16BE(o); dy = b.readInt16BE(o + 2); o += 4; } else { dx = b.readInt8(o); dy = b.readInt8(o + 1); o += 2; }
				if (!(flags & 2)) throw Error('composite glyph placed by points');
				let m = [1, 0, 0, 1]; const f = () => { const v = b.readInt16BE(o) / 16384; o += 2; return v; };
				if (flags & 8) { const s = f(); m = [s, 0, 0, s]; } else if (flags & 64) m = [f(), 0, 0, f()]; else if (flags & 128) m = [f(), f(), f(), f()];
				for (const c of this.contours(g)) { const r = c.map(([x, y, on]) => [Math.round(x * m[0] + y * m[2] + dx), Math.round(x * m[1] + y * m[3] + dy), on]); out.push(m[0] * m[3] - m[1] * m[2] < 0 ? r.reverse() : r); }
			}
			return out;
		}
		const ends = Array.from({ length: n }, (_, i) => b.readUInt16BE(o + i * 2)); o += n * 2; o += 2 + b.readUInt16BE(o);
		const total = ends[n - 1] + 1, flags = [];
		while (flags.length < total) { const f = b[o++]; flags.push(f); if (f & 8) for (let r = b[o++]; r--;) flags.push(f); }
		const axis = (short, same) => { let v = 0; return flags.map(f => { if (f & short) v += f & same ? b[o++] : -b[o++]; else if (!(f & same)) { v += b.readInt16BE(o); o += 2; } return v; }); };
		const xs = axis(2, 16), ys = axis(4, 32); let from = 0;
		return ends.map(e => { const c = []; for (let i = from; i <= e; i++) c.push([xs[i], ys[i], flags[i] & 1]); from = e + 1; return c; });
	}
	/** The kerning between two glyphs (the "kern" feature: pairs, by glyph or by class). */
	kerning() {
		const b = this.b, u = o => b.readUInt16BE(o), g = this.t.GPOS, features = g + u(g + 6), lookups = g + u(g + 8), wanted = new Set();
		for (let i = 0; i < u(features); i++) if (b.toString('latin1', features + 2 + i * 6, features + 6 + i * 6) === 'kern') { const f = features + u(features + 6 + i * 6); for (let k = 0; k < u(f + 2); k++) wanted.add(u(f + 4 + k * 2)); }
		const coverage = o => { const m = new Map(); if (u(o) === 1) for (let i = 0; i < u(o + 2); i++) m.set(u(o + 4 + i * 2), i); else for (let i = 0; i < u(o + 2); i++) for (let k = u(o + 4 + i * 6), z = u(o + 6 + i * 6), n = u(o + 8 + i * 6); k <= z; k++) m.set(k, n++); return m; };
		const classes = o => { const m = new Map(); if (u(o) === 1) for (let i = 0; i < u(o + 4); i++) m.set(u(o + 2) + i, u(o + 6 + i * 2)); else for (let i = 0; i < u(o + 2); i++) for (let k = u(o + 4 + i * 6); k <= u(o + 6 + i * 6); k++) m.set(k, u(o + 8 + i * 6)); return m; };
		const size = f => { let n = 0; for (let i = 0; i < 8; i++) if (f >> i & 1) n += 2; return n; }, tables = [];
		for (const l of [...wanted].sort((a, z) => a - z)) {
			const o = lookups + u(lookups + 2 + l * 2), subs = [];
			for (let i = 0; i < u(o + 4); i++) { let s = o + u(o + 6 + i * 2), type = u(o); if (type === 9) { type = u(s + 2); s += b.readUInt32BE(s + 4); } if (type === 2) subs.push(s); }
			tables.push(subs.map(s => {
				const cov = coverage(s + u(s + 2)), f1 = u(s + 4), f2 = u(s + 6), z1 = size(f1), z2 = size(f2), at = (f1 & 1 ? 2 : 0) + (f1 & 2 ? 2 : 0);
				if (u(s) === 1) { const sets = [...cov.values()].map(i => { const p = s + u(s + 10 + i * 2), m = new Map(); for (let k = 0; k < u(p); k++) { const r = p + 2 + k * (2 + z1 + z2); m.set(u(r), f1 & 4 ? b.readInt16BE(r + 2 + at) : 0); } return m; }); return (x, y) => cov.has(x) ? sets[cov.get(x)].get(y) : undefined; }
				const c1 = classes(s + u(s + 8)), c2 = classes(s + u(s + 10)), n2 = u(s + 14);
				return (x, y) => cov.has(x) ? (f1 & 4 ? b.readInt16BE(s + 16 + ((c1.get(x) || 0) * n2 + (c2.get(y) || 0)) * (z1 + z2) + at) : 0) : undefined;
			}));
		}
		return (x, y) => { let v = 0; for (const subs of tables) for (const f of subs) { const k = f(x, y); if (k !== undefined) { v += k; break; } } return v; };
	}
}

// ── the icons: SVG paths, as polylines ──
function polylines(d) {
	const n = d.match(/[a-zA-Z]|-?(?:\d+\.?\d*|\.\d+)(?:e-?\d+)?/g), out = []; let i = 0, x = 0, y = 0, sx = 0, sy = 0, line = null, c = '', last = '', px = 0, py = 0;
	const num = () => +n[i++], to = (a, b) => { line.p.push([a, b]); x = a; y = b; };
	/* an arc's two flags may be glued to the next number ("01-1.2") */
	const flag = () => { const t = n[i]; if (t.length === 1) { i++; return +t; } n[i] = t.slice(1); return +t[0]; };
	const cubic = (x1, y1, x2, y2, x3, y3) => { const x0 = x, y0 = y, m = 14; for (let k = 1; k <= m; k++) { const t = k / m, q = 1 - t; line.p.push([q * q * q * x0 + 3 * q * q * t * x1 + 3 * q * t * t * x2 + t * t * t * x3, q * q * q * y0 + 3 * q * q * t * y1 + 3 * q * t * t * y2 + t * t * t * y3]); } x = x3; y = y3; px = x2; py = y2; };
	const arc = (rx, ry, turn, large, sweep, ex, ey) => {
		if (rx !== ry || turn) throw Error('only round arcs'); const dx = (x - ex) / 2, dy = (y - ey) / 2, d2 = dx * dx + dy * dy, r = Math.max(rx, Math.sqrt(d2));
		const k = (large === sweep ? -1 : 1) * Math.sqrt(Math.max(0, (r * r - d2) / d2)), cx = k * dy + (x + ex) / 2, cy = -k * dx + (y + ey) / 2;
		let a = Math.atan2(y - cy, x - cx), z = Math.atan2(ey - cy, ex - cx); if (sweep && z < a) z += 2 * Math.PI; if (!sweep && z > a) z -= 2 * Math.PI;
		const m = Math.max(2, Math.ceil(Math.abs(z - a) * Math.sqrt(r) * 3)); for (let s = 1; s <= m; s++) line.p.push([cx + r * Math.cos(a + (z - a) * s / m), cy + r * Math.sin(a + (z - a) * s / m)]); x = ex; y = ey;
	};
	while (i < n.length) {
		if (/[a-zA-Z]/.test(n[i])) c = n[i++]; else if (c === 'M') c = 'L'; else if (c === 'm') c = 'l';
		const r = c === c.toLowerCase(), ox = r ? x : 0, oy = r ? y : 0;
		switch (c.toUpperCase()) {
			case 'M': x = ox + num(); y = oy + num(); sx = x; sy = y; out.push(line = { p: [[x, y]] }); break;
			case 'L': { const a = ox + num(); to(a, oy + num()); break; }
			case 'H': to(ox + num(), y); break;
			case 'V': to(x, oy + num()); break;
			case 'C': { const v = [num(), num(), num(), num(), num(), num()].map((k, j) => k + (j % 2 ? oy : ox)); cubic(...v); break; }
			case 'S': { const v = [num(), num(), num(), num()].map((k, j) => k + (j % 2 ? oy : ox)); cubic(...(/[cs]/i.test(last) ? [2 * x - px, 2 * y - py] : [x, y]), ...v); break; }
			case 'A': { const rx = num(), ry = num(), turn = num(), large = flag(), sweep = flag(), a = ox + num(); arc(rx, ry, turn, large, sweep, a, oy + num()); break; }
			case 'Z': to(sx, sy); out.push(line = { p: [[sx, sy]] }); break;
			default: throw Error('path command ' + c);
		}
		last = c;
	}
	/* fewer points: those on a straight line (0.02 of 24) are left out */
	const thin = p => { if (p.length < 3) return p; const [a, z] = [p[0], p[p.length - 1]], l = Math.hypot(z[0] - a[0], z[1] - a[1]); let far = 0, at = 0; for (let k = 1; k < p.length - 1; k++) { const q = p[k], e = l < 1e-6 ? Math.hypot(q[0] - a[0], q[1] - a[1]) : Math.abs((z[0] - a[0]) * (a[1] - q[1]) - (a[0] - q[0]) * (z[1] - a[1])) / l; if (e > far) { far = e; at = k; } } return far > .02 ? [...thin(p.slice(0, at + 1)), ...thin(p.slice(at)).slice(1)] : [a, z]; };
	return out.map(l => thin(l.p)).filter((p, k, all) => p.length > 1 || all.length === 1);
}
/* the other shapes of an icon, as paths */
const rect = (x, y, w, h, r) => `M${x + r} ${y}H${x + w - r}A${r} ${r} 0 0 1 ${x + w} ${y + r}V${y + h - r}A${r} ${r} 0 0 1 ${x + w - r} ${y + h}H${x + r}A${r} ${r} 0 0 1 ${x} ${y + h - r}V${y + r}A${r} ${r} 0 0 1 ${x + r} ${y}Z`;
const circle = (x, y, r) => `M${x - r} ${y}A${r} ${r} 0 1 1 ${x + r} ${y}A${r} ${r} 0 1 1 ${x - r} ${y}Z`;

// ── the file ──
const parts = [], u8 = v => parts.push(Buffer.from([v])), u16 = v => { const b = Buffer.alloc(2); b.writeUInt16BE(v); parts.push(b); }, i16 = v => { const b = Buffer.alloc(2); b.writeInt16BE(Math.round(v)); parts.push(b); };
const fonts = WEIGHTS.map(w => new Font(`fonts/Geist-${w}.ttf`)), first = fonts[0], missing = [];
u16(first.em); i16(first.ascent); i16(first.descent); i16(first.cap); u8(fonts.length);
const chars = RANGES.flatMap(([a, z]) => Array.from({ length: z - a + 1 }, (_, i) => a + i)).filter(c => fonts.every(f => f.map.has(c)) || (missing.push(c), false));
for (const f of fonts) {
	if (f.em !== first.em) throw Error('the weights must have the same em');
	u16(chars.length);
	for (const c of chars) {
		const id = f.map.get(c), contours = f.contours(id);
		u16(c); u16(f.advance(id)); u8(contours.length);
		for (const k of contours) { u8(k.length); for (const [x, y, on] of k) { i16(x * 2 + (on ? 1 : 0)); i16(y); } }
	}
}
const heavy = fonts[2], kern = heavy.kerning(), pairs = [];
for (let a = 0x21; a < 0x7f; a++) for (let b = 0x21; b < 0x7f; b++) { const v = kern(heavy.map.get(a), heavy.map.get(b)); if (v) pairs.push([a, b, v]); }
u16(pairs.length); for (const [a, b, v] of pairs) { u8(a); u8(b); i16(v); }
const icons = JSON.parse(readFileSync('icons.json', 'utf8')), names = Object.keys(icons); let points = 0;
u8(names.length);
for (const n of names) {
	const lines = icons[n].flatMap(s => typeof s === 'string' ? polylines(s) : s.r === undefined || s.w ? polylines(rect(s.x, s.y, s.w, s.h, s.r || 0)) : polylines(circle(s.x, s.y, s.r)));
	parts.push(Buffer.from([n.length]), Buffer.from(n, 'latin1')); u8(lines.length);
	for (const p of lines) { u8(p.length); points += p.length; for (const [x, y] of p) { i16(x * 1000); i16(y * 1000); } }
}
const out = Buffer.concat(parts);
writeFileSync(OUT, out);
console.log(`${chars.length} characters in ${fonts.length} weights, ${pairs.length} kerning pairs, ${names.length} icons (${points} points): ${(out.length / 1024).toFixed(0)} KB`);
console.log(`em ${first.em}, ascent ${first.ascent}, descent ${first.descent}, capitals ${first.cap}; not in the font: ${missing.map(c => c.toString(16)).join(' ') || 'none'}`);
