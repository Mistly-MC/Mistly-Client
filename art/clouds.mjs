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

// Bakes the clouds of the interface out of clouds.bbmodel (open it in Blockbench to change them):
//   node clouds.mjs            a quick draft
//   node clouds.mjs --fine     the real one, about 20 seconds
// For each brick: a lit picture (soft light, the shadows of its neighbours), its place and, for the
// bricks of the logo, the way it comes from. They go to shared/src/main/resources/assets/misty/ui/:
//   clouds.png   every picture side by side, 1 pixel apart
//   clouds.bin   big-endian, lengths in pixels of clouds.png:
//     u16 width, height, u16 pixels for one pixel of the logo
//     the unlit logo                    a place: i16 x, y, u16 w, h, u16 u, v
//     u8 bars                           a place, u16 u, v of the empty bar, i16 middle x, y
//     u8 logo bricks, the back first    a place, u16 u, v of the brick alone, i16 middle x, y,
//                                       u16 the progress it comes at (× 10000), i16 where from x, y,
//                                       u8 neighbours, their numbers
//     for front, left and right: u8 bricks    a place, i16 middle x, i16 depth × 10
//   The logo is placed around the middle of its foot, a bank of clouds around the middle of its base.
import { Worker, isMainThread, parentPort, workerData } from 'node:worker_threads';
import { readFileSync, writeFileSync } from 'node:fs';
import { deflateSync, inflateSync } from 'node:zlib';
import os from 'node:os';

const S = 16;                      // pixels for one Blockbench unit (a pixel of the logo is 2 units)
const AX = .40, AY = .44;          // oblique view: what is behind goes up and to the right
const DARK = [.115, .125, .16];    // the glass of the bricks that are not lit yet
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
const unit = a => { const n = Math.hypot(...a); return a.map(v => v / n); };
const CAMERA = [-AX, AY, -1];      // towards the camera (the front is north, -Z)
const SUN = unit([.5, .85, -.8]);
const onScreen = p => [-(p[0] - AX * p[2]) * S, -(p[1] + AY * p[2]) * S];
const flat = l => { const f = new Float64Array(l.length * 6); l.forEach((b, i) => { f.set(b.from, i * 6); f.set(b.to, i * 6 + 3); }); return f; };
const corners = b => [0, 1, 2, 3, 4, 5, 6, 7].map(i => [i & 1 ? b.to[0] : b.from[0], i & 2 ? b.to[1] : b.from[1], i & 4 ? b.to[2] : b.from[2]]);

// ── light ──

function blocked(f, ox, oy, oz, dx, dy, dz, max) {
	const ix = 1 / dx, iy = 1 / dy, iz = 1 / dz;
	for (let i = 0; i < f.length; i += 6) {
		let a = (f[i] - ox) * ix, c = (f[i + 3] - ox) * ix;
		let t0 = a < c ? a : c, t1 = a < c ? c : a;
		a = (f[i + 1] - oy) * iy; c = (f[i + 4] - oy) * iy;
		let m = a < c ? a : c, M = a < c ? c : a;
		if (m > t0) t0 = m;
		if (M < t1) t1 = M;
		if (t0 >= t1) continue;
		a = (f[i + 2] - oz) * iz; c = (f[i + 5] - oz) * iz;
		m = a < c ? a : c; M = a < c ? c : a;
		if (m > t0) t0 = m;
		if (M < t1) t1 = M;
		if (t0 < t1 && t1 > 1e-4 && t0 < max) return true;
	}
	return false;
}

function bake(b, neighbours, tex, { rays, sun, dark }) {
	const pts = corners(b).map(onScreen);
	const x0 = Math.floor(Math.min(...pts.map(p => p[0]))) - 1, x1 = Math.ceil(Math.max(...pts.map(p => p[0]))) + 1;
	const y0 = Math.floor(Math.min(...pts.map(p => p[1]))) - 1, y1 = Math.ceil(Math.max(...pts.map(p => p[1]))) + 1;
	const w = x1 - x0, h = y1 - y0, px = Buffer.alloc(w * h * 4), N = 3;
	const far = flat(neighbours), near = flat(neighbours.filter(v => [0, 1, 2].every(k => v.from[k] < b.to[k] + 20 && v.to[k] > b.from[k] - 20)));
	let seed = 0x12345678;
	const r = () => { seed ^= seed << 13; seed ^= seed >>> 17; seed ^= seed << 5; return (seed >>> 0) / 4294967296; };
	const F = [AX, -AY, 1], n = [0, 0, 0], p = [0, 0, 0], o = [0, 0, 0];
	for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
		let cr = 0, cg = 0, cb = 0, hits = 0;
		for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) {
			o[0] = -(x0 + x + (i + .5) / N) / S - AX * 400; o[1] = -(y0 + y + (j + .5) / N) / S + AY * 400; o[2] = -400;
			let t0 = -1e9, t1 = 1e9, axis = 0;
			for (let k = 0; k < 3; k++) {
				let a = (b.from[k] - o[k]) / F[k], c = (b.to[k] - o[k]) / F[k];
				if (a > c) [a, c] = [c, a];
				if (a > t0) { t0 = a; axis = k; }
				if (c < t1) t1 = c;
			}
			if (t0 >= t1) continue;
			for (let k = 0; k < 3; k++) { p[k] = o[k] + F[k] * t0; n[k] = 0; }
			n[axis] = F[axis] < 0 ? 1 : -1;
			const c = dark || colour(b, p, axis, n[axis], tex);
			const X = p[0] + n[0] * .01, Y = p[1] + n[1] * .01, Z = p[2] + n[2] * .01;
			// the sky: rays all around, blue where a neighbour is in the way
			const k1 = axis === 0 ? 1 : 0, k2 = axis === 2 ? 1 : 2, d = [0, 0, 0], turn = r();
			let ar = 0, ag = 0, ab = 0;
			for (let m = 0; m < rays; m++) {
				const u1 = (m + r()) / rays, ph = 6.2831853 * ((m * .618034 + turn) % 1), rr = Math.sqrt(u1);
				d[axis] = n[axis] * Math.sqrt(1 - u1) || 1e-9; d[k1] = rr * Math.cos(ph) || 1e-9; d[k2] = rr * Math.sin(ph) || 1e-9;
				if (near.length && blocked(near, X, Y, Z, d[0], d[1], d[2], 22)) { ar += .34; ag += .42; ab += .66; continue; }
				const e = d[1] * .5 + .5;
				ar += .36 + .6 * e; ag += .46 + .52 * e; ab += .78 + .26 * e;
			}
			ar /= rays; ag /= rays; ab /= rays;
			let s = 0;
			const facing = n[0] * SUN[0] + n[1] * SUN[1] + n[2] * SUN[2];
			if (facing > 0) {
				for (let m = 0; m < sun; m++) if (!far.length || !blocked(far, X, Y, Z, SUN[0] + (r() - .5) * .3, SUN[1] + (r() - .5) * .3, SUN[2] + (r() - .5) * .3, 90)) s++;
				s = s / sun * facing;
			}
			// the top edge a little lighter: the block looks sharp
			const g = dark ? .5 : 1, edge = axis !== 1 && b.to[1] - p[1] < .22 ? .16 * g : 0;
			cr += Math.min(1, c[0] * (ar * .80 + s * .54 * g) + edge);
			cg += Math.min(1, c[1] * (ag * .80 + s * .52 * g) + edge);
			cb += Math.min(1, c[2] * (ab * .80 + s * .45 * g) + edge);
			hits++;
		}
		if (!hits) continue;
		const q = (y * w + x) * 4;
		px[q] = Math.round(cr / hits * 255); px[q + 1] = Math.round(cg / hits * 255); px[q + 2] = Math.round(cb / hits * 255); px[q + 3] = Math.round(hits / (N * N) * 255);
	}
	return { x: x0, y: y0, w, h, px };
}

// the colour of the model's texture at the point hit
function colour(b, p, axis, way, tex) {
	const face = axis === 1 ? (way > 0 ? 'up' : 'down') : axis === 2 ? (way > 0 ? 'south' : 'north') : (way > 0 ? 'east' : 'west');
	const uv = b.faces[face].uv, f = k => (p[k] - b.from[k]) / (b.to[k] - b.from[k]);
	const fu = axis === 0 ? f(2) : 1 - f(0), fv = axis === 1 ? f(2) : 1 - f(1);
	const u = uv[0] + (uv[2] - uv[0]) * fu, v = uv[1] + (uv[3] - uv[1]) * fv;
	const tx = Math.max(0, Math.min(tex.w - 1, Math.floor(u))), y = Math.max(0, Math.min(tex.h - 1.001, v - .5)), y0 = Math.max(0, Math.floor(y)), t = Math.max(0, y - y0), y2 = Math.min(tex.h - 1, y0 + 1);
	return [0, 1, 2].map(k => (tex.px[(y0 * tex.w + tx) * 4 + k] * (1 - t) + tex.px[(y2 * tex.w + tx) * 4 + k] * t) / 255);
}

// ── PNG ──

const TABLE = Array.from({ length: 256 }, (_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ n >>> 1 : n >>> 1; return n >>> 0; });
const crc = b => { let c = ~0; for (const v of b) c = TABLE[(c ^ v) & 255] ^ c >>> 8; return ~c >>> 0; };
const paeth = (a, c, e) => { const q = a + c - e, pa = Math.abs(q - a), pb = Math.abs(q - c), pc = Math.abs(q - e); return pa <= pb && pa <= pc ? a : pb <= pc ? c : e; };

function png(w, h, px) {
	const chunk = (t, d) => { const b = Buffer.alloc(12 + d.length); b.writeUInt32BE(d.length, 0); b.write(t, 4, 'latin1'); d.copy(b, 8); b.writeUInt32BE(crc(b.subarray(4, 8 + d.length)), 8 + d.length); return b; };
	const head = Buffer.alloc(13);
	head.writeUInt32BE(w, 0); head.writeUInt32BE(h, 4); head[8] = 8; head[9] = 6;
	const W = w * 4, l = Buffer.alloc((W + 1) * h), row = Buffer.alloc(W);
	for (let y = 0; y < h; y++) {
		// each row with the filter that leaves the smallest numbers
		let best = Infinity;
		for (const f of [0, 1, 2, 3, 4]) {
			let sum = 0;
			for (let x = 0; x < W; x++) {
				const v = px[y * W + x], a = x >= 4 ? px[y * W + x - 4] : 0, c = y ? px[(y - 1) * W + x] : 0, e = x >= 4 && y ? px[(y - 1) * W + x - 4] : 0;
				row[x] = v - [0, a, c, a + c >> 1, paeth(a, c, e)][f];
				sum += Math.min(row[x], 256 - row[x]);
			}
			if (sum < best) { best = sum; l[y * (W + 1)] = f; row.copy(l, y * (W + 1) + 1); }
		}
	}
	return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), chunk('IDAT', deflateSync(l, { level: 9, memLevel: 9 })), chunk('IEND', Buffer.alloc(0))]);
}

function readPng(b) {
	let p = 8, w, h, type;
	const data = [];
	while (p < b.length) {
		const n = b.readUInt32BE(p), t = b.toString('latin1', p + 4, p + 8), d = b.subarray(p + 8, p + 8 + n);
		if (t === 'IHDR') { w = d.readUInt32BE(0); h = d.readUInt32BE(4); type = d[9]; if (d[8] !== 8 || type !== 6 && type !== 2) throw Error('this PNG is not read here'); }
		if (t === 'IDAT') data.push(d);
		p += 12 + n;
	}
	const o = type === 6 ? 4 : 3, W = w * o, l = inflateSync(Buffer.concat(data)), raw = Buffer.alloc(W * h), px = Buffer.alloc(w * h * 4, 255);
	for (let y = 0; y < h; y++) for (let x = 0; x < W; x++) {
		const a = x >= o ? raw[y * W + x - o] : 0, c = y ? raw[(y - 1) * W + x] : 0, e = x >= o && y ? raw[(y - 1) * W + x - o] : 0;
		raw[y * W + x] = l[y * (W + 1) + 1 + x] + [0, a, c, a + c >> 1, paeth(a, c, e)][l[y * (W + 1)]];
	}
	for (let i = 0; i < w * h; i++) for (let k = 0; k < o; k++) px[i * 4 + k] = raw[i * o + k];
	return { w, h, px };
}

// ── the bricks ──

if (!isMainThread) {
	parentPort.on('message', t => parentPort.postMessage({ id: t.id, ...bake(t.b, t.neighbours, workerData, t.options) }));
} else {
	const here = new URL('.', import.meta.url), out = new URL('../shared/src/main/resources/assets/misty/ui/', here);
	const model = JSON.parse(readFileSync(new URL('clouds.bbmodel', here), 'utf8'));
	const tex = readPng(Buffer.from(model.textures[0].source.split(',')[1], 'base64'));
	const groups = Object.fromEntries([['logo', 'logo'], ['bars', 'bar'], ['front', 'front'], ['left', 'left'], ['right', 'right']].map(([name, start]) => [name, model.elements.filter(e => e.name.startsWith(start + '_'))]));
	const fine = process.argv.includes('--fine'), options = { rays: fine ? 48 : 12, sun: fine ? 12 : 4 };
	const jobs = [];
	for (const group in groups) for (const b of groups[group]) {
		const others = groups[group].filter(v => v !== b), add = (kind, neighbours, o) => jobs.push({ id: jobs.length, group, kind, b, neighbours, options: { ...options, ...o } });
		add('set', group === 'bars' ? [] : others);
		if (group === 'logo') { add('alone', [], { rays: 8, sun: 1 }); add('dark', others, { dark: DARK }); }
		if (group === 'bars') add('dark', [], { dark: DARK });
	}
	const started = Date.now(), done = [];
	await new Promise(ok => {
		let next = 0, count = 0;
		for (let n = 0; n < Math.min(10, Math.max(1, os.cpus().length - 4)); n++) {
			const worker = new Worker(new URL(import.meta.url), { workerData: tex });
			const more = () => next < jobs.length ? worker.postMessage(jobs[next++]) : worker.terminate();
			worker.on('message', m => { done[m.id] = { ...m, px: Buffer.from(m.px), job: jobs[m.id] }; more(); if (++count === jobs.length) ok(); });
			more();
		}
	});
	// drawing order: a brick is before another when a plane splits them on the camera's side
	const before = (a, b) => {
		let v = 0;
		for (let k = 0; k < 3; k++) {
			const s = a.to[k] <= b.from[k] + 1e-6 ? (CAMERA[k] < 0 ? 1 : -1) : b.to[k] <= a.from[k] + 1e-6 ? (CAMERA[k] < 0 ? -1 : 1) : 0;
			if (s && v && v !== s) return 0;
			v = s || v;
		}
		return v;
	};
	const sorted = l => { const left = [...l], s = []; while (left.length) { const i = left.findIndex(a => !left.some(b => b !== a && before(a, b) > 0)); s.push(...left.splice(Math.max(0, i), 1)); } return s; };
	const order = Object.fromEntries(Object.entries(groups).map(([name, l]) => [name, sorted(l)]));
	const find = (b, kind) => done.find(m => m.job.b === b && m.job.kind === kind);
	// the unlit logo: one picture, drawn before the bricks
	const parts = order.logo.map(b => find(b, 'dark')), gx = Math.min(...parts.map(b => b.x)), gy = Math.min(...parts.map(b => b.y));
	const glass = { x: gx, y: gy, w: Math.max(...parts.map(b => b.x + b.w)) - gx, h: Math.max(...parts.map(b => b.y + b.h)) - gy };
	glass.px = Buffer.alloc(glass.w * glass.h * 4);
	for (const b of parts) for (let j = 0; j < b.h; j++) for (let i = 0; i < b.w; i++) {
		const s = (j * b.w + i) * 4, d = ((b.y - gy + j) * glass.w + b.x - gx + i) * 4, a = b.px[s + 3] / 255, f = glass.px[d + 3] / 255, n = a + f * (1 - a);
		if (n > 0) { for (let k = 0; k < 3; k++) glass.px[d + k] = Math.round((b.px[s + k] * a + glass.px[d + k] * f * (1 - a)) / n); glass.px[d + 3] = Math.round(n * 255); }
	}
	// side by side
	const W = 2048, pictures = [...done.filter(m => m.job.group !== 'logo' || m.job.kind !== 'dark'), glass].sort((a, b) => b.h - a.h);
	let x = 1, y = 1, row = 0;
	for (const m of pictures) { if (x + m.w + 1 > W) { x = 1; y += row + 1; row = 0; } m.u = x; m.v = y; x += m.w + 1; row = Math.max(row, m.h); }
	const H = y + row + 1, all = Buffer.alloc(W * H * 4);
	for (const m of pictures) for (let j = 0; j < m.h; j++) m.px.copy(all, ((m.v + j) * W + m.u) * 4, j * m.w * 4, (j + 1) * m.w * 4);
	const image = png(W, H, all);
	writeFileSync(new URL('clouds.png', out), image);
	// where each goes
	const bytes = [], u8 = v => bytes.push(v), u16 = v => { v = Math.round(v); if (v < 0 || v > 65535) throw Error('too big: ' + v); bytes.push(v >> 8, v & 255); }, i16 = v => u16(Math.round(v) & 65535);
	const middle = b => onScreen([0, 1, 2].map(k => (b.from[k] + b.to[k]) / 2));
	const place = (m, dx = 0, dy = 0) => { i16(m.x - dx); i16(m.y - dy); u16(m.w); u16(m.h); u16(m.u); u16(m.v); };
	u16(W); u16(H); u16(S * 2); place(glass);
	u8(order.bars.length);
	for (const b of [...order.bars].sort((a, z) => find(a, 'set').x - find(z, 'set').x)) { const e = find(b, 'dark'); place(find(b, 'set')); u16(e.u); u16(e.v); middle(b).forEach(i16); }
	// the way in: the first key of each brick in the animation "loading" (3.2 seconds for 100 %)
	const ways = Object.fromEntries(Object.values(model.animations.find(a => a.name === 'loading').animators).map(a => [a.name, a.keyframes.filter(k => k.channel === 'position').sort((p, q) => p.time - q.time)[0]]));
	u8(order.logo.length);
	for (const b of order.logo) {
		const alone = find(b, 'alone'), key = ways[b.name], near = order.logo.filter(v => v !== b && [0, 1, 2].every(k => v.from[k] < b.to[k] + 2.5 && v.to[k] > b.from[k] - 2.5));
		place(find(b, 'set')); u16(alone.u); u16(alone.v); middle(b).forEach(i16); u16(key.time / 3.2 * 10000); onScreen(['x', 'y', 'z'].map(c => +key.data_points[0][c])).forEach(i16);
		u8(near.length); near.forEach(v => u8(order.logo.indexOf(v)));
	}
	for (const group of ['front', 'left', 'right']) {
		const l = order[group].map(b => [b, find(b, 'set')]);
		const dx = Math.round((Math.min(...l.map(([, m]) => m.x)) + Math.max(...l.map(([, m]) => m.x + m.w))) / 2), dy = Math.max(...l.map(([, m]) => m.y + m.h));
		u8(l.length);
		for (const [b, m] of l) { place(m, dx, dy); i16(middle(b)[0] - dx); i16(dot(b.from.map((v, k) => (v + b.to[k]) / 2), CAMERA) * 10); }
	}
	writeFileSync(new URL('clouds.bin', out), Buffer.from(bytes));
	console.log(`${pictures.length} pictures in ${((Date.now() - started) / 1000).toFixed(1)} s, ${W} × ${H}, ${(image.length / 1024).toFixed(0)} KB, ${bytes.length} bytes of places`);
	process.exit(0);
}
