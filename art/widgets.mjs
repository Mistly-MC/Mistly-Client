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
// Writes the game's own widgets in Mistly's black (assets/minecraft/textures/gui): buttons, sliders,
// tabs, text fields, check boxes, scroll bars and the backgrounds of its menus. They are pictures of
// a resource pack: a player's own pack still replaces them. Each one is four times the size the game
// gives it, so that its corners are smooth at the usual interface scales. Run from art/: node widgets.mjs

import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { deflateSync, inflateSync } from 'node:zlib';

const GUI = '../src/main/resources/assets/minecraft/textures/gui/';
const WIDGET = `${GUI}sprites/widget/`;
/** Pixels for one of the interface. */
const K = 4;
const WHITE = 0xffffff;

const clamp = (v) => Math.min(1, Math.max(0, v));

/** A picture w × h interface pixels, drawn in shapes given by their distance. */
class Picture {
	constructor(w, h, k = K) {
		this.k = k;
		this.w = w * k;
		this.h = h * k;
		this.rgba = new Float32Array(this.w * this.h * 4);
	}

	/** Paints where {@code distance} is negative, with a smooth edge. */
	paint(distance, color, alpha = 1, only = null) {
		const { k, w, h, rgba } = this, r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
		for (let y = 0; y < h; y++) {
			for (let x = 0; x < w; x++) {
				const px = (x + 0.5) / k, py = (y + 0.5) / k;
				if (only && (px < only[0] || py < only[1] || px >= only[2] || py >= only[3])) continue;
				const a = clamp(0.5 - distance(px, py) * k) * alpha;
				if (!(a > 0)) continue;
				const i = (y * w + x) * 4, under = rgba[i + 3] * (1 - a), all = a + under;
				rgba[i] = (r * a + rgba[i] * under) / all;
				rgba[i + 1] = (g * a + rgba[i + 1] * under) / all;
				rgba[i + 2] = (b * a + rgba[i + 2] * under) / all;
				rgba[i + 3] = all;
			}
		}
		return this;
	}

	/** A card with a thin edge of light inside. */
	card(x, y, w, h, radius, color, alpha, edge, thickness = 0.5, only = null) {
		this.paint(box(x, y, w, h, radius), color, alpha, only);
		if (edge > 0) this.paint(ring(box(x, y, w, h, radius), thickness), WHITE, edge, only);
		return this;
	}

	save(file) {
		const bytes = new Uint8Array(this.rgba.length);
		for (let i = 0; i < bytes.length; i += 4) {
			bytes[i] = Math.round(this.rgba[i]);
			bytes[i + 1] = Math.round(this.rgba[i + 1]);
			bytes[i + 2] = Math.round(this.rgba[i + 2]);
			bytes[i + 3] = Math.round(this.rgba[i + 3] * 255);
		}
		mkdirSync(file.slice(0, file.lastIndexOf('/')), { recursive: true });
		writeFileSync(file, png(this.w, this.h, bytes));
		return this;
	}
}

// ── shapes: the distance to their edge, negative inside ──

const box = (x, y, w, h, r) => (px, py) => {
	const dx = Math.abs(px - x - w / 2) - w / 2 + r, dy = Math.abs(py - y - h / 2) - h / 2 + r;
	return Math.hypot(Math.max(dx, 0), Math.max(dy, 0)) + Math.min(Math.max(dx, dy), 0) - r;
};
/** The inside edge of a shape. */
const ring = (shape, thickness) => (px, py) => {
	const d = shape(px, py);
	return Math.max(d, -thickness - d);
};
/** A line with round ends through some points. */
const line = (points, width) => (px, py) => {
	let best = Infinity;
	for (let i = 1; i < points.length; i++) {
		const [ax, ay] = points[i - 1], [bx, by] = points[i], ux = bx - ax, uy = by - ay, long = ux * ux + uy * uy;
		// two points at the same place: no direction to follow
		const t = long > 0 ? clamp(((px - ax) * ux + (py - ay) * uy) / long) : 0;
		best = Math.min(best, Math.hypot(px - ax - ux * t, py - ay - uy * t));
	}
	return best - width / 2;
};
const arc = (cx, cy, r, from, to) => Array.from({ length: 17 }, (_, i) => {
	const a = from + (to - from) * i / 16;
	return [cx + Math.cos(a) * r, cy + Math.sin(a) * r];
});

// ── PNG ──

const CRC = Uint32Array.from({ length: 256 }, (_, n) => {
	for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ n >>> 1 : n >>> 1;
	return n >>> 0;
});

function chunk(type, data) {
	const out = Buffer.alloc(data.length + 12);
	out.writeUInt32BE(data.length, 0);
	out.write(type, 4, 'latin1');
	Buffer.from(data).copy(out, 8);
	let c = 0xffffffff;
	for (let i = 4; i < data.length + 8; i++) c = CRC[(c ^ out[i]) & 255] ^ c >>> 8;
	out.writeUInt32BE((c ^ 0xffffffff) >>> 0, data.length + 8);
	return out;
}

function png(w, h, rgba) {
	const rows = Buffer.alloc((w * 4 + 1) * h);
	for (let y = 0; y < h; y++) {
		// each row as its difference with the one above
		rows[y * (w * 4 + 1)] = 2;
		for (let x = 0; x < w * 4; x++) rows[y * (w * 4 + 1) + 1 + x] = rgba[y * w * 4 + x] - (y > 0 ? rgba[(y - 1) * w * 4 + x] : 0);
	}
	const head = Buffer.alloc(13);
	head.writeUInt32BE(w, 0);
	head.writeUInt32BE(h, 4);
	head.set([8, 6, 0, 0, 0], 8);
	return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), chunk('IDAT', deflateSync(rows, { level: 9 })), chunk('IEND', Buffer.alloc(0))]);
}

// ── the widgets ──

const BUTTON = 0x1c1c20, OVER = 0x2c2c33, OFF = 0x101012, GROOVE = 0x0d0d10, GROOVE_OVER = 0x16161a;
const RADIUS = 5;
const scaling = (width, height, border) => `${JSON.stringify({ gui: { scaling: { type: 'nine_slice', width, height, border } } }, null, 2)}\n`;

/** A widget, and how the game stretches it: its corners as they are, its middle repeated. */
function widget(name, w, h, border, draw) {
	const picture = new Picture(w, h);
	draw(picture);
	picture.save(`${WIDGET}${name}.png`);
	if (border !== null) writeFileSync(`${WIDGET}${name}.png.mcmeta`, scaling(w, h, border));
}

const button = (p, x, y, w) => p.card(x, y, w, 20, RADIUS, BUTTON, 1, 0.1);
const buttonOver = (p, x, y, w) => p.card(x, y, w, 20, RADIUS, OVER, 1, 0.42);
const buttonOff = (p, x, y, w) => p.card(x, y, w, 20, RADIUS, OFF, 0.92, 0.05);
/** A slider: its line runs under its text, so that the knob never hides a letter. */
const slider = (p, x, y, w) => p.card(x, y, w, 20, RADIUS, GROOVE, 0.96, 0.12).paint(box(x + 3, y + 16, w - 6, 1, 0.5), WHITE, 0.2);
const sliderOver = (p, x, y, w) => p.card(x, y, w, 20, RADIUS, GROOVE_OVER, 1, 0.42).paint(box(x + 3, y + 16, w - 6, 1, 0.5), WHITE, 0.3);
const knob = (p, x, y, only = null) => p.paint(box(x - 3, y + 15.25, 6, 2.5, 1.25), 0xdadade, 1, only);
const knobOver = (p, x, y, only = null) => p.paint(box(x - 3.5, y + 15, 7, 3, 1.5), WHITE, 1, only);

widget('button', 200, 20, 6, (p) => button(p, 0, 0, 200));
widget('button_highlighted', 200, 20, 6, (p) => buttonOver(p, 0, 0, 200));
widget('button_disabled', 200, 20, 6, (p) => buttonOff(p, 0, 0, 200));
widget('slider', 200, 20, 6, (p) => slider(p, 0, 0, 200));
widget('slider_highlighted', 200, 20, 6, (p) => sliderOver(p, 0, 0, 200));
widget('slider_handle', 8, 20, { left: 2, top: 2, right: 2, bottom: 3 }, (p) => knob(p, 4, 0));
widget('slider_handle_highlighted', 8, 20, { left: 2, top: 2, right: 2, bottom: 3 }, (p) => knobOver(p, 4, 0));
widget('text_field', 200, 20, 5, (p) => p.card(0, 0, 200, 20, 4, 0x0b0b0d, 1, 0.16));
widget('text_field_highlighted', 200, 20, 5, (p) => p.card(0, 0, 200, 20, 4, 0x0b0b0d, 1, 0.7));

// a tab goes under the edge of the picture: only its top is round
const TAB = { left: 6, top: 6, right: 6, bottom: 0 };
widget('tab', 130, 24, TAB, (p) => p.card(0, 0, 130, 34, RADIUS, OFF, 0.9, 0.05));
widget('tab_highlighted', 130, 24, TAB, (p) => p.card(0, 0, 130, 34, RADIUS, OVER, 0.9, 0.2));
widget('tab_selected', 130, 24, TAB, (p) => p.card(0, 0, 130, 34, RADIUS, BUTTON, 1, 0.12));
widget('tab_selected_highlighted', 130, 24, TAB, (p) => p.card(0, 0, 130, 34, RADIUS, OVER, 1, 0.42));

const check = line([[4.6, 8.8], [7.3, 11.5], [12.4, 5.9]], 1.7);
widget('checkbox', 17, 17, null, (p) => p.card(0, 0, 17, 17, 4.5, GROOVE, 1, 0.24));
widget('checkbox_highlighted', 17, 17, null, (p) => p.card(0, 0, 17, 17, 4.5, GROOVE_OVER, 1, 0.7));
widget('checkbox_selected', 17, 17, null, (p) => p.card(0, 0, 17, 17, 4.5, 0xdadade, 1, 0).paint(check, 0x09090b));
widget('checkbox_selected_highlighted', 17, 17, null, (p) => p.card(0, 0, 17, 17, 4.5, WHITE, 1, 0).paint(check, 0x09090b));

widget('scroller', 6, 32, { left: 1, top: 3, right: 1, bottom: 3 }, (p) => p.paint(box(1, 0, 4, 32, 2), 0x52525b));
widget('scroller_background', 6, 32, { left: 1, top: 3, right: 1, bottom: 3 }, (p) => p.paint(box(1, 0, 4, 32, 2), WHITE, 0.05));

// the lock of the world's difficulty
const LOCKED = line([[7, 9.5], [7, 7.4], ...arc(10, 7.4, 3, Math.PI, 2 * Math.PI), [13, 9.5]], 1.4);
const UNLOCKED = line([[7, 9.5], [7, 6.4], ...arc(10, 6.4, 3, Math.PI, 1.86 * Math.PI)], 1.4);
for (const [name, shackle] of [['locked_button', LOCKED], ['unlocked_button', UNLOCKED]]) {
	widget(name, 20, 20, null, (p) => lock(button(p, 0, 0, 20), 0, 0, shackle, 0xe4e4e7));
	widget(`${name}_highlighted`, 20, 20, null, (p) => lock(buttonOver(p, 0, 0, 20), 0, 0, shackle, WHITE));
	widget(`${name}_disabled`, 20, 20, null, (p) => lock(buttonOff(p, 0, 0, 20), 0, 0, shackle, 0x5a5a63));
}

function lock(p, x, y, shackle, color) {
	const at = (shape) => (px, py) => shape(px - x, py - y);
	return p.paint(at(shackle), color).paint(at(box(5.4, 9, 9.2, 6.6, 1.6)), color);
}

// a question over a menu (1.20.3 and later)
new Picture(236, 34).card(0, 0, 236, 34, 7, 0x0b0b0d, 1, 0.14).save(`${GUI}sprites/popup/background.png`);
writeFileSync(`${GUI}sprites/popup/background.png.mcmeta`, scaling(236, 34, 8));

// ── the backgrounds: flat, over Mistly's clouds (menu/MistyBackground.java) ──

const flat = (name, color, alpha) => new Picture(16, 16, 1).paint(() => -1, color, alpha).save(`${GUI}${name}.png`);
flat('menu_background', 0x000000, 0.3);
flat('menu_list_background', 0x000000, 0.45);
flat('tab_header_background', 0x000000, 0.55);
// before 1.20.5: the dirt behind the lists, then behind the pages of a new world
flat('options_background', 0x0c0c0e, 1);
flat('light_dirt_background', 0x0c0c0e, 1);
// the line over and under a list (a plain grey: before 1.20.5 it is drawn without transparency)
new Picture(32, 2, 1).paint(box(-1, 1, 34, 1, 0), 0x1c1c20).save(`${GUI}header_separator.png`);
new Picture(32, 2, 1).paint(box(-1, 0, 34, 1, 0), 0x1c1c20).save(`${GUI}footer_separator.png`);

// ── before 1.20.2: every widget in one picture ──

/** The other half of a widget: the game puts the left and right ends of a row together. */
const ends = (draw, p, y, x = 200) => {
	draw(p, 4, y, [0, y, 4, y + 20]);
	draw(p, x - 4, y, [x - 4, y, x, y + 20]);
};
const sliders = new Picture(256, 256);
slider(sliders, 0, 0, 200);
sliderOver(sliders, 0, 20, 200);
ends(knob, sliders, 40);
ends(knobOver, sliders, 60);
sliders.save(`${GUI}slider.png`);

// the tabs of a new world (1.19.4 to 1.20.1): the game keeps 2 pixels of their ends and repeats the
// rest, so their corners are smaller; from the top: chosen, chosen under the mouse, not chosen, under the mouse
const tabs = new Picture(256, 256);
[[BUTTON, 0.12], [OVER, 0.42], [OFF, 0.05], [OVER, 0.2]].forEach(([color, edge], i) => tabs.card(0, i * 24, 130, 34, 2, color, 1, edge, 0.5, [0, i * 24, 130, i * 24 + 24]));
tabs.save(`${GUI}tab_button.png`);

const boxes = new Picture(64, 64);
for (const [x, y, on, over] of [[0, 0, false, false], [20, 0, false, true], [0, 20, true, false], [20, 20, true, true]]) {
	boxes.card(x + 1, y + 1, 18, 18, 4.5, on ? over ? WHITE : 0xdadade : over ? GROOVE_OVER : GROOVE, 1, on ? 0 : over ? 0.7 : 0.24);
	if (on) boxes.paint(line([[x + 6.1, y + 10.3], [x + 8.8, y + 13], [x + 13.9, y + 7.4]], 1.7), 0x09090b);
}
boxes.save(`${GUI}checkbox.png`);

// widgets.png also holds the hotbar and a few icons: those stay as they are in the file, only the
// three rows of buttons and the locks are Mistly's
const old = read(`${GUI}widgets.png`), all = new Picture(256, 256);
for (let i = 0; i < all.w * all.h; i++) {
	const x = i % all.w, y = Math.floor(i / all.w), at = (Math.floor(y * old.h / all.h) * old.w + Math.floor(x * old.w / all.w)) * 4;
	const row = y / K >= 46 && y / K < 106 && x / K < 200 || y / K >= 146 && y / K < 206 && x / K < 40;
	for (let c = 0; c < 4; c++) all.rgba[i * 4 + c] = row ? 0 : old.rgba[at + c] / (c === 3 ? 255 : 1);
}
buttonOff(all, 0, 46, 200);
button(all, 0, 66, 200);
buttonOver(all, 0, 86, 200);
for (const [x, shackle] of [[0, LOCKED], [20, UNLOCKED]]) {
	lock(button(all, x, 146, 20), x, 146, shackle, 0xe4e4e7);
	lock(buttonOver(all, x, 166, 20), x, 166, shackle, WHITE);
	lock(buttonOff(all, x, 186, 20), x, 186, shackle, 0x5a5a63);
}
all.save(`${GUI}widgets.png`);

/** Reads a PNG of 8 bits a channel, with or without a palette. */
function read(file) {
	const b = readFileSync(file);
	let w = 0, h = 0, type = 6, depth = 8, palette = null, clear = null;
	const data = [];
	for (let o = 8; o < b.length;) {
		const size = b.readUInt32BE(o), name = b.toString('latin1', o + 4, o + 8), body = b.subarray(o + 8, o + 8 + size);
		if (name === 'IHDR') { w = body.readUInt32BE(0); h = body.readUInt32BE(4); depth = body[8]; type = body[9]; }
		if (name === 'PLTE') palette = body;
		if (name === 'tRNS') clear = body;
		if (name === 'IDAT') data.push(body);
		o += size + 12;
	}
	const channels = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[type], bits = channels * depth, step = Math.max(1, bits >> 3), line = Math.ceil(w * bits / 8);
	const raw = inflateSync(Buffer.concat(data)), px = Buffer.alloc(line * h), rgba = new Uint8Array(w * h * 4);
	for (let y = 0; y < h; y++) {
		const filter = raw[y * (line + 1)];
		for (let x = 0; x < line; x++) {
			const left = x >= step ? px[y * line + x - step] : 0, up = y > 0 ? px[(y - 1) * line + x] : 0, corner = x >= step && y > 0 ? px[(y - 1) * line + x - step] : 0;
			const p = left + up - corner, pa = Math.abs(p - left), pb = Math.abs(p - up), pc = Math.abs(p - corner);
			px[y * line + x] = raw[y * (line + 1) + 1 + x] + [0, left, up, left + up >> 1, pa <= pb && pa <= pc ? left : pb <= pc ? up : corner][filter];
		}
	}
	for (let i = 0; i < w * h; i++) {
		const x = i % w, y = Math.floor(i / w), at = y * line + x * step;
		const v = depth < 8 ? px[y * line + (x * depth >> 3)] >> 8 - depth - (x * depth & 7) & (1 << depth) - 1 : px[at];
		rgba.set(type === 3 ? [palette[v * 3], palette[v * 3 + 1], palette[v * 3 + 2], clear && v < clear.length ? clear[v] : 255]
			: type === 6 ? px.subarray(at, at + 4) : type === 2 ? [px[at], px[at + 1], px[at + 2], 255] : type === 4 ? [v, v, v, px[at + 1]] : [v, v, v, 255], i * 4);
	}
	return { w, h, rgba };
}
