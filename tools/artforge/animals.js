// Lantern Leap artforge — playable animal characters (original cartoon designs, all drawn by code).
// Every animal is built from the same 6 rig parts as Rufi, with the same pivots (see hero.js / rig.js):
//   head  — pivot = neck point; faces right (3/4 view). No eyes/mouth: the engine overlays the shared
//           rufi_eye_* / rufi_mouth_* sprites (back eye (-7,34), front eye (22,34), mouth (15,15), y up).
//   ear   — pivot = ear base; drawn twice by the rig (back ear behind the head, front ear in front).
//   body  — pivot = hips.   arm — pivot = shoulder.   leg — pivot = hip, foot points right.
//   tail  — pivot = tail base; extends left/behind and up.
// Parts are drawn in Rufi's canvas coordinates (so the pivots are identical) on a padded canvas and then
// trimmed to their opaque pixels (pivot shifted accordingly) to keep the atlas compact.
'use strict';

// ---------- frames: Rufi basis size, basis pivot, padding [left, top, right, bottom] ----------
const AN_FRAME = {
  head: { size: [100, 88], pv: [50, 80], pad: [56, 74, 64, 36] },
  ear: { size: [40, 44], pv: [20, 40], pad: [48, 64, 48, 16] },
  body: { size: [62, 58], pv: [31, 52], pad: [64, 60, 40, 16] },
  arm: { size: [26, 36], pv: [12, 8], pad: [34, 16, 30, 30] },
  leg: { size: [34, 36], pv: [14, 6], pad: [16, 12, 24, 12] },
  tail: { size: [92, 96], pv: [82, 78], pad: [44, 96, 30, 40] },
};

/** Crop a sprite to its visible pixels (1px margin); the pivot keeps its exact position. */
function trimSprite(s) {
  const d = s.canvas.getContext('2d').getImageData(0, 0, s.w, s.h).data;
  let x0 = s.w, y0 = s.h, x1 = -1, y1 = -1;
  for (let y = 0; y < s.h; y++) {
    const row = y * s.w * 4;
    for (let x = 0; x < s.w; x++) if (d[row + x * 4 + 3] > 3) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y; }
  }
  if (x1 < 0) return sprite(s.name, 2, 2, () => { }, [1, 1]); // nothing drawn (no ears / no tail)
  x0 = Math.max(0, x0 - 1); y0 = Math.max(0, y0 - 1); x1 = Math.min(s.w - 1, x1 + 1); y1 = Math.min(s.h - 1, y1 + 1);
  const w = x1 - x0 + 1, h = y1 - y0 + 1;
  const c = document.createElement('canvas'); c.width = w; c.height = h; c.getContext('2d').drawImage(s.canvas, -x0, -y0);
  return { name: s.name, canvas: c, w, h, px: s.px - x0, py: s.py - y0 };
}
function anSprite(name, part, draw) {
  const F = AN_FRAME[part], [pl, pt, pr, pb] = F.pad;
  const s = spriteSS(name, F.size[0] + pl + pr, F.size[1] + pt + pb, (ctx) => {
    ctx.translate(pl, pt); ctx.lineJoin = 'round'; ctx.lineCap = 'round'; draw(ctx);
  }, [F.pv[0] + pl, F.pv[1] + pt]);
  return trimSprite(s);
}

// ---------- drawing helpers ----------
function bboxOf(pts) {
  let x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
  for (const [x, y] of pts) { if (x < x0) x0 = x; if (y < y0) y0 = y; if (x > x1) x1 = x; if (y > y1) y1 = y; }
  return [x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0)];
}
/** Re-apply paint()'s rim shade + highlight on top of clipped markings so they sit in the volume. */
function reshade(ctx, box, base, amt = 0.2, hl = 0.12) {
  const [bx, by, bw, bh] = box;
  ctx.fillStyle = rad(ctx, bx + bw * 0.25, by + bh * 0.2, Math.min(bw, bh) * 0.3, bx + bw * 0.4, by + bh * 0.35, Math.max(bw, bh) * 0.95,
    [[0, 'rgba(0,0,0,0)'], [0.75, 'rgba(0,0,0,0)'], [1, rgba(outlineOf(base), amt)]]);
  ctx.fillRect(bx - 8, by - 8, bw + 16, bh + 16);
  if (hl > 0) {
    ctx.fillStyle = rad(ctx, bx + bw * 0.32, by + bh * 0.22, 0, bx + bw * 0.32, by + bh * 0.22, Math.max(bw, bh) * 0.5, [[0, `rgba(255,255,255,${hl})`], [1, 'rgba(255,255,255,0)']]);
    ctx.fillRect(bx - 8, by - 8, bw + 16, bh + 16);
  }
}
/** Glossy storybook fill of a closed shape (points or path fn); `inside(box)` draws clipped details; outline on top. */
function shape(ctx, pts, base, o = {}, inside) {
  const fn = typeof pts === 'function';
  const p = fn ? pts : () => smoothPoly(ctx, pts);
  const box = o.box || bboxOf(pts);
  paint(ctx, p, Object.assign({ hl: 0.3, shadeAmt: 0.3 }, o, { base, box, noOutline: true }));
  if (inside) { ctx.save(); p(); ctx.clip(); inside(box); if (o.reshade !== false) reshade(ctx, box, base, 0.18, o.reHl ?? 0.1); ctx.restore(); }
  if (!o.noOutline) { p(); ctx.lineWidth = o.lw ?? 4; ctx.lineJoin = 'round'; ctx.lineCap = 'round'; ctx.strokeStyle = o.outline || outlineOf(base); ctx.stroke(); }
  return p;
}
/** Union of several sub-paths (circles / blobs) with one clean outer outline (wool, clouds, manes). */
function union(ctx, paths, base, o = {}, inside) {
  const all = () => { ctx.beginPath(); for (const p of paths) p(true); };
  const box = o.box;
  ctx.save(); all(); ctx.lineWidth = (o.lw ?? 4) * 2; ctx.lineJoin = 'round'; ctx.strokeStyle = o.outline || outlineOf(base); ctx.stroke(); ctx.restore();
  paint(ctx, all, Object.assign({ hl: 0.35, shadeAmt: 0.3 }, o, { base, box, noOutline: true }));
  if (inside) { ctx.save(); all(); ctx.clip(); inside(box); ctx.restore(); }
}
const circ = (ctx, x, y, r) => (cont) => { if (!cont) ctx.beginPath(); ctx.moveTo(x + r, y); ctx.arc(x, y, r, 0, Math.PI * 2); };
const poly = (ctx, pts) => (cont) => {
  const n = pts.length, P = i => pts[(i + n) % n];
  if (!cont) ctx.beginPath();
  ctx.moveTo(P(0)[0], P(0)[1]);
  for (let i = 0; i < n; i++) {
    const p0 = P(i - 1), p1 = P(i), p2 = P(i + 1), p3 = P(i + 2);
    ctx.bezierCurveTo(p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6, p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6, p2[0], p2[1]);
  }
  ctx.closePath();
};
function cloudBox(circles) { let x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (const [x, y, r] of circles) { x0 = Math.min(x0, x - r); y0 = Math.min(y0, y - r); x1 = Math.max(x1, x + r); y1 = Math.max(y1, y + r); } return [x0, y0, x1 - x0, y1 - y0]; }
function cloud(ctx, circles, base, o = {}, inside) { union(ctx, circles.map(([x, y, r]) => circ(ctx, x, y, r)), base, Object.assign({ box: cloudBox(circles) }, o), inside); }

/** Tube polygon around a centre line with per-point half widths (tails, trunks, horns). */
function tube(pts, ws, tip = 0.9) {
  const n = pts.length, L = [], Rr = [];
  for (let i = 0; i < n; i++) {
    const a = pts[Math.max(0, i - 1)], b = pts[Math.min(n - 1, i + 1)];
    let dx = b[0] - a[0], dy = b[1] - a[1]; const d = Math.hypot(dx, dy) || 1; dx /= d; dy /= d;
    L.push([pts[i][0] - dy * ws[i], pts[i][1] + dx * ws[i]]);
    Rr.push([pts[i][0] + dy * ws[i], pts[i][1] - dx * ws[i]]);
  }
  const out = L.slice();
  if (tip > 0) { const e = pts[n - 1], a = pts[n - 2]; const dx = e[0] - a[0], dy = e[1] - a[1], d = Math.hypot(dx, dy) || 1; out.push([e[0] + dx / d * ws[n - 1] * tip, e[1] + dy / d * ws[n - 1] * tip]); }
  return out.concat(Rr.reverse());
}
/** Open smooth curve through points (clamped Catmull-Rom). */
function openCurve(ctx, pts) {
  const n = pts.length, P = i => pts[Math.max(0, Math.min(n - 1, i))];
  ctx.beginPath(); ctx.moveTo(pts[0][0], pts[0][1]);
  for (let i = 0; i < n - 1; i++) {
    const p0 = P(i - 1), p1 = P(i), p2 = P(i + 1), p3 = P(i + 2);
    ctx.bezierCurveTo(p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6, p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6, p2[0], p2[1]);
  }
}
/** Bands across a tube (ring tails, stripes): a fat dashed stroke along the centre line (clip first). */
function bands(ctx, pts, col, on, off, offset = 0, width = 90) {
  ctx.save(); ctx.setLineDash([on, off]); ctx.lineDashOffset = offset; ctx.lineCap = 'butt'; ctx.lineWidth = width; ctx.strokeStyle = col; openCurve(ctx, pts); ctx.stroke(); ctx.restore();
}
function curveLen(pts) { let L = 0; for (let i = 1; i < pts.length; i++) L += Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]); return L; }
function dots(ctx, col, list) { ctx.fillStyle = col; for (const d of list) { ellipse(ctx, d[0], d[1], d[2], d[3] ?? d[2], d[4] ?? 0); ctx.fill(); } }
function blades(ctx, col, list) { ctx.fillStyle = col; for (const [x, y, len, w, a] of list) { leafPath(ctx, x, y, len, w, a); ctx.fill(); } }
function rosettes(ctx, dark, mid, list) {
  for (const [x, y, r] of list) {
    ctx.fillStyle = mid; circle(ctx, x, y, r * 0.78); ctx.fill();
    ctx.fillStyle = dark;
    for (let i = 0; i < 5; i++) { if (i === 3) continue; const a = i / 5 * Math.PI * 2 + x * 0.37; ellipse(ctx, x + Math.cos(a) * r, y + Math.sin(a) * r, r * 0.46, r * 0.3, a + Math.PI / 2); ctx.fill(); }
  }
}
function strokeCurve(ctx, pts, col, lw) { ctx.save(); ctx.strokeStyle = col; ctx.lineWidth = lw; ctx.lineCap = 'round'; ctx.lineJoin = 'round'; openCurve(ctx, pts); ctx.stroke(); ctx.restore(); }
/** Outlined stroke (antlers, thin legs): dark wide stroke, then the colour on top. */
function bone(ctx, pts, col, w, lw = 3.2, out) {
  strokeCurve(ctx, pts, out || outlineOf(col), w + lw * 2);
  strokeCurve(ctx, pts, col, w);
}
function soft(ctx, x, y, r, col, a = 1) { ctx.fillStyle = rad(ctx, x, y, 0, x, y, r, [[0, rgba(col, a)], [0.55, rgba(col, a * 0.75)], [1, rgba(col, 0)]]); ctx.fillRect(x - r, y - r, r * 2, r * 2); }
function featherLines(ctx, col, list) { ctx.save(); ctx.strokeStyle = col; ctx.lineWidth = 1.6; ctx.lineCap = 'round'; for (const [x0, y0, x1, y1] of list) { ctx.beginPath(); ctx.moveTo(x0, y0); ctx.lineTo(x1, y1); ctx.stroke(); } ctx.restore(); }
const seq = (...fns) => (ctx, c) => { for (const f of fns) if (f) f(ctx, c); };

// =====================================================================================================
// HEAD
// =====================================================================================================
const AN_HEADS = {
  tuft: [[44, 9], [72, 13], [90, 30], [95, 52], [99, 62], [88, 70], [70, 79], [50, 82], [30, 79], [12, 70], [3, 61], [7, 50], [10, 30], [24, 14]],
  round: [[46, 9], [72, 11], [89, 24], [96, 42], [95, 60], [84, 74], [62, 82], [38, 82], [17, 75], [5, 61], [3, 42], [11, 24], [26, 12]],
  chubby: [[47, 10], [73, 12], [90, 24], [97, 40], [100, 57], [94, 72], [74, 82], [46, 85], [20, 80], [4, 67], [0, 49], [6, 28], [24, 14]],
  fluffy: [[45, 9], [71, 11], [88, 24], [95, 40], [101, 51], [95, 57], [101, 65], [89, 74], [68, 82], [48, 84], [29, 81], [12, 75], [2, 70], [7, 63], [-1, 55], [4, 40], [11, 24], [26, 12]],
  oval: [[50, 6], [75, 10], [91, 24], [97, 44], [94, 63], [81, 77], [59, 84], [37, 83], [18, 76], [5, 61], [3, 41], [12, 21], [30, 9]],
  long: [[46, 9], [71, 11], [87, 23], [94, 40], [95, 58], [90, 72], [74, 82], [50, 85], [28, 81], [12, 70], [4, 52], [7, 30], [24, 13]],
  wide: [[50, 20], [78, 20], [96, 31], [105, 48], [101, 66], [84, 79], [58, 84], [34, 83], [14, 76], [0, 62], [-4, 46], [6, 30], [24, 21]],
  frog: [[22, 40], [24, 28], [32, 20], [43, 18], [54, 23], [62, 20], [73, 16], [84, 20], [91, 30], [99, 44], [104, 58], [98, 71], [82, 80], [58, 84], [35, 83], [15, 77], [1, 64], [0, 50], [9, 41]],
  dino: [[42, 10], [64, 10], [82, 17], [96, 27], [112, 31], [124, 37], [128, 47], [124, 57], [110, 63], [90, 69], [74, 77], [52, 82], [32, 82], [14, 74], [4, 58], [4, 40], [12, 23], [25, 13]],
  croc: [[40, 15], [62, 13], [80, 22], [97, 33], [118, 37], [136, 41], [142, 49], [137, 57], [118, 61], [93, 67], [74, 76], [52, 82], [32, 82], [14, 74], [4, 58], [4, 41], [12, 27], [24, 18]],
};

function muzzle(ctx, type, c) {
  if (!type) return;
  const col = c.muzzle || c.cream;
  const g = (y0, y1) => lin(ctx, 0, y0, 0, y1, [[0, shade(col, 0.15)], [1, shade(col, -0.08)]]);
  if (type === 'mask') { smoothPoly(ctx, [[10, 52], [28, 48], [44, 54], [54, 50], [62, 54], [80, 48], [96, 54], [90, 72], [68, 82], [48, 84], [26, 80], [8, 68]]); ctx.fillStyle = g(48, 84); ctx.fill(); }
  else if (type === 'patch') { ellipse(ctx, 61, 66, 21, 14); ctx.fillStyle = g(52, 80); ctx.fill(); }
  else if (type === 'bigpatch') { ellipse(ctx, 61, 68, 27, 17); ctx.fillStyle = g(52, 84); ctx.fill(); }
  else if (type === 'puffs') { ctx.fillStyle = g(56, 79); ellipse(ctx, 52, 65, 11, 8.5); ctx.fill(); ellipse(ctx, 70, 64.5, 12, 8.5); ctx.fill(); ellipse(ctx, 61, 72, 9, 6); ctx.fill(); }
  else if (type === 'lower') { ellipse(ctx, 58, 79, 46, 22); ctx.fillStyle = g(57, 86); ctx.fill(); }
  else if (type === 'cheeks') { smoothPoly(ctx, [[0, 50], [20, 52], [40, 58], [52, 54], [60, 58], [70, 54], [84, 56], [102, 50], [100, 86], [0, 86]]); ctx.fillStyle = g(50, 86); ctx.fill(); }
}
function noseAt(ctx, type, c, H) {
  if (!type || type === 'none') return;
  const [ox, oy] = H.noseOff || [0, 0], s = H.noseScale || 1, col = c.nose;
  ctx.save(); ctx.translate(57 + ox, 58 + oy); ctx.scale(s, s);
  if (type === 'tri') {
    flat(ctx, () => smoothPoly(ctx, [[-6, -3], [6, -3], [0, 4]]), col, null);
    ctx.fillStyle = 'rgba(255,255,255,0.6)'; ellipse(ctx, -2, -1.5, 2.6, 1.4); ctx.fill();
  } else if (type === 'button') {
    paint(ctx, () => smoothPoly(ctx, [[-8, -4.5], [8, -4.5], [5, 3], [0, 5], [-5, 3]]), { base: col, box: [-8, -5, 16, 10], lw: 2, outline: shade(col, -0.5), hl: 0.15 });
    ctx.fillStyle = 'rgba(255,255,255,0.65)'; ellipse(ctx, -2.5, -2.2, 3, 1.6); ctx.fill();
  } else if (type === 'small') {
    flat(ctx, () => smoothPoly(ctx, [[-4.5, -2.5], [4.5, -2.5], [0, 2.8]]), col, null);
    ctx.fillStyle = 'rgba(255,255,255,0.55)'; ellipse(ctx, -1.5, -1.3, 1.8, 1); ctx.fill();
  } else if (type === 'dots') {
    ctx.fillStyle = col; ellipse(ctx, -3.5, -1, 1.7, 2.3, 0.3); ctx.fill(); ellipse(ctx, 4, -1.5, 1.7, 2.3, -0.3); ctx.fill();
  } else if (type === 'koala') {
    paint(ctx, () => smoothPoly(ctx, [[-7, -9], [7, -9], [9, 0], [6, 7], [0, 9], [-6, 7], [-9, 0]]), { base: col, box: [-9, -9, 18, 18], lw: 2, outline: shade(col, -0.5), hl: 0.25 });
    ctx.fillStyle = 'rgba(255,255,255,0.55)'; ellipse(ctx, -3, -5, 3, 2); ctx.fill();
  }
  ctx.restore();
}
function whiskers(ctx, col) {
  ctx.save(); ctx.strokeStyle = col; ctx.lineWidth = 1.7; ctx.lineCap = 'round';
  for (const [x0, y0, x1, y1] of [[30, 62, 2, 57], [30, 65, 0, 65], [31, 68, 3, 73], [87, 61, 106, 56], [87, 64, 108, 64], [86, 67, 105, 71]]) {
    ctx.beginPath(); ctx.moveTo(x0, y0); ctx.quadraticCurveTo((x0 + x1) / 2, (y0 + y1) / 2 - 2, x1, y1); ctx.stroke();
  }
  ctx.restore();
}
function blush(ctx, col = '#FF6F8E', a = 0.42) { soft(ctx, 31, 65, 9, col, a); soft(ctx, 88, 64, 8, col, a); }
function teeth(ctx, n = 2, y = 63) {
  const xs = n === 2 ? [61.5, 67.5] : [65];
  for (const x of xs) flat(ctx, () => rrect(ctx, x - 3, y, 6, 6.5, [1, 1, 2.5, 2.5]), '#FFFFFF', '#5A4A4A', 1.5);
}

function anHead(sp) {
  const H = sp.head || {}, c = sp.c;
  return anSprite(`an_${sp.id}_head`, 'head', (ctx) => {
    const pts = H.pts || AN_HEADS[H.shape || 'round'];
    const base = c.head || c.fur;
    if (H.back) H.back(ctx, c);
    shape(ctx, pts, base, { light: c.headL || c.furL, hl: 0.35, shadeAmt: 0.3, lw: 4, outline: c.out, reHl: 0.06 }, () => {
      if (H.under) H.under(ctx, c);
      muzzle(ctx, H.muzzle, c);
      if (H.marks) H.marks(ctx, c);
      ctx.fillStyle = rad(ctx, 54, 22, 0, 54, 22, 30, [[0, 'rgba(255,255,255,0.22)'], [1, 'rgba(255,255,255,0)']]); ctx.fillRect(0, -10, 110, 60);
    });
    // blush sits under beaks/trunks/horns, but on top of big muzzles (blushOver)
    if (H.blush !== false && !H.blushOver) blush(ctx, H.blushCol, H.blushA);
    if (H.front) H.front(ctx, c);
    if (H.blush !== false && H.blushOver) blush(ctx, H.blushCol, H.blushA);
    noseAt(ctx, H.nose === undefined ? 'tri' : H.nose, c, H);
    if (H.whiskers) whiskers(ctx, H.whiskers === true ? rgba(outlineOf(base), 0.5) : H.whiskers);
    if (H.top) H.top(ctx, c);
  });
}

// ---- shared head features (head basis coords) ----
function floppyNear(ctx, col, len = 0, w = 0) {
  shape(ctx, [[31, 13], [16, 10], [3, 17], [-5 - w, 33], [-7 - w, 52 + len * 0.6], [-3 - w, 65 + len], [7, 70 + len], [16, 60 + len], [19, 41], [25, 25]], col, { lw: 3.8, hl: 0.3 });
}
function floppyFar(ctx, col, len = 0, w = 0) {
  shape(ctx, [[66, 12], [83, 9], [98, 16], [107 + w, 32], [110 + w, 50 + len * 0.6], [106 + w, 62 + len], [97, 62 + len], [92, 44], [84, 26]], col, { lw: 3.8, hl: 0.2 });
}
function sideEars(ctx, col, inner, o = {}) {
  const s = o.s || 1, len = o.len || 0;
  const L = [[6, -7], [-10, -9], [-24 - len, -5], [-31 - len, 1], [-23 - len, 7], [-8, 9], [6, 7]];
  const Li = [[2, -3], [-10, -4], [-24 - len, 0], [-12, 4], [2, 3]];
  ctx.save(); ctx.translate(o.lx ?? 12, o.ly ?? 36); ctx.rotate(o.rotL ?? 0.3); ctx.scale(s, s);
  shape(ctx, L, col, { lw: 3.6 }, () => flat(ctx, () => smoothPoly(ctx, Li), inner, null));
  ctx.restore();
  ctx.save(); ctx.translate(o.rx ?? 90, o.ry ?? 32); ctx.rotate(o.rotR ?? -0.3); ctx.scale(-s * 0.9, s * 0.9);
  shape(ctx, L, col, { lw: 3.6 }, () => flat(ctx, () => smoothPoly(ctx, Li), inner, null));
  ctx.restore();
}
function roundEarsInHead(ctx, col, inner, r = 13) {
  for (const [x, y, rr] of [[22, 16, r], [74, 12, r * 0.95]]) shape(ctx, () => circle(ctx, x, y, rr), col, { box: [x - rr, y - rr, rr * 2, rr * 2], lw: 3.6 }, () => { ctx.fillStyle = inner; circle(ctx, x + 1, y + 2, rr * 0.55); ctx.fill(); });
}
function bigMuzzle(ctx, col, o = {}) {
  const dy = o.dy || 0, dx = o.dx || 0, k = o.k || 1;
  const pts = [[37, 63], [48, 55], [64, 52], [82, 53], [95, 60], [98, 71], [89, 80], [68, 84], [47, 82], [35, 75]].map(([x, y]) => [61 + (x - 61) * k + dx, 68 + (y - 68) * k + dy]);
  shape(ctx, pts, col, { lw: 3.6, hl: 0.4, light: o.light });
  if (o.nostrils !== false) nostrils(ctx, o.nostrilCol || shade(col, -0.45), o.at || [[45 + dx, 64 + dy], [82 + dx, 62 + dy]]);
}
function nostrils(ctx, col, at) { ctx.fillStyle = col; for (const [x, y] of at) { ellipse(ctx, x, y, 2.5, 3.6, x < 62 ? 0.5 : -0.5); ctx.fill(); } }
function hairTuft(ctx, col, pts, lw = 3.6) { shape(ctx, pts, col, { lw, hl: 0.35 }); }

// =====================================================================================================
// EAR (basis 40x44, pivot (20,40); drawn twice by the rig)
// =====================================================================================================
const EARS = {
  none() { },
  custom(ctx, c, E) { E.draw(ctx, c); },
  pointy(ctx, c, E) {
    const pts = [[6, 42], [8, 18], [18, 3], [28, 9], [34, 26], [34, 42]];
    shape(ctx, pts, E.col || c.fur, { light: E.col ? undefined : c.furL, lw: 3.5 }, () => {
      if (E.tip) { ctx.fillStyle = lin(ctx, 0, 0, 0, 22, [[0, E.tip], [0.55, E.tip], [1, rgba(E.tip, 0)]]); ctx.fillRect(-4, -4, 48, 28); }
      flat(ctx, () => smoothPoly(ctx, [[12, 44], [13, 21], [19, 11], [26, 16], [29, 28], [28, 44]]), E.inner || c.inner || c.cream, null);
      if (E.inner2) flat(ctx, () => smoothPoly(ctx, [[15, 44], [16, 25], [20, 17], [25, 21], [26, 31], [25, 44]]), E.inner2, null);
    });
  },
  cat(ctx, c, E) {
    const pts = [[5, 43], [7, 22], [13, 7], [19, 1], [25, 8], [34, 24], [36, 43]];
    shape(ctx, pts, E.col || c.fur, { light: E.col ? undefined : c.furL, lw: 3.5 }, () => {
      if (E.tip) { ctx.fillStyle = lin(ctx, 0, 0, 0, 20, [[0, E.tip], [0.5, E.tip], [1, rgba(E.tip, 0)]]); ctx.fillRect(-4, -4, 48, 26); }
      flat(ctx, () => smoothPoly(ctx, [[11, 44], [12, 25], [18, 11], [23, 15], [29, 28], [30, 44]]), E.inner || c.inner, null);
    });
  },
  round(ctx, c, E) {
    const r = E.r || 14, cy = 40 - r + 2;
    shape(ctx, () => circle(ctx, 20, cy, r), E.col || c.fur, { box: [20 - r, cy - r, r * 2, r * 2], lw: 3.5, light: E.col ? undefined : c.furL }, () => {
      if (E.rim) { ctx.fillStyle = E.rim; circle(ctx, 20, cy, r + 4); ctx.fill(); ctx.fillStyle = E.col || c.fur; circle(ctx, 20, cy + 3, r - 1); ctx.fill(); }
      ctx.fillStyle = E.inner || c.inner || c.cream; circle(ctx, 20.5, cy + 2.5, r * 0.56); ctx.fill();
    });
  },
  mouse(ctx, c, E) {
    shape(ctx, () => circle(ctx, 20, 20, 20), E.col || c.fur, { box: [0, 0, 40, 40], lw: 3.5, light: c.furL }, () => {
      ctx.fillStyle = lin(ctx, 0, 8, 0, 36, [[0, shade(E.inner || c.inner, 0.2)], [1, E.inner || c.inner]]); circle(ctx, 21, 22, 13); ctx.fill();
    });
  },
  koala(ctx, c, E) {
    const cs = [[20, 21, 18]];
    for (let i = 0; i < 7; i++) { const a = -Math.PI * 1.0 + i / 6 * Math.PI * 2.0; cs.push([20 + Math.cos(a) * 16, 22 + Math.sin(a) * 16, 8.5]); }
    cloud(ctx, cs, E.col || c.fur, { lw: 3.5, light: c.furL, hl: 0.3 }, () => {
      ctx.fillStyle = rad(ctx, 21, 23, 2, 21, 23, 17, [[0, '#FFFFFF'], [0.55, 'rgba(255,255,255,0.9)'], [1, 'rgba(255,255,255,0)']]); circle(ctx, 21, 23, 17); ctx.fill();
      ctx.strokeStyle = 'rgba(160,168,184,0.6)'; ctx.lineWidth = 1.4; for (const a of [-2.4, -1.6, -0.8, 0]) { ctx.beginPath(); ctx.moveTo(21 + Math.cos(a) * 6, 23 + Math.sin(a) * 6); ctx.lineTo(21 + Math.cos(a) * 13, 23 + Math.sin(a) * 13); ctx.stroke(); }
    });
  },
  long(ctx, c, E) {
    const pts = [[11, 44], [8, 22], [8, 2], [12, -15], [19, -23], [26, -16], [31, 0], [32, 22], [29, 44]];
    shape(ctx, pts, E.col || c.fur, { lw: 3.6, light: c.furL }, () => {
      flat(ctx, () => smoothPoly(ctx, [[15, 46], [13, 22], [13, 3], [16, -10], [20, -15], [24, -9], [26, 6], [26, 24], [25, 46]]), E.inner || c.inner, null);
      if (E.tip) { ctx.fillStyle = lin(ctx, 0, -24, 0, -4, [[0, E.tip], [0.6, E.tip], [1, rgba(E.tip, 0)]]); ctx.fillRect(0, -30, 40, 28); }
    });
  },
  tuft(ctx, c, E) {
    EARS.cat(ctx, c, E);
    shape(ctx, [[15, 8], [13, -4], [17, -14], [19, -4], [22, -12], [24, -2], [23, 8]], E.tuftCol || E.col || c.fur, { lw: 3, hl: 0.3 });
  },
  bat(ctx, c, E) {
    const pts = [[2, 44], [0, 20], [5, 0], [13, -14], [21, -6], [31, 8], [38, 26], [38, 44]];
    shape(ctx, pts, E.col || c.fur, { lw: 3.6, light: c.furL }, () => {
      flat(ctx, () => smoothPoly(ctx, [[8, 46], [7, 22], [11, 4], [15, -5], [21, 2], [29, 14], [32, 30], [32, 46]]), E.inner || c.inner, null);
      ctx.strokeStyle = rgba(outlineOf(E.inner || c.inner), 0.35); ctx.lineWidth = 1.6; for (const y of [12, 22, 32]) { ctx.beginPath(); ctx.moveTo(12, y + 4); ctx.quadraticCurveTo(20, y - 2, 30, y + 2); ctx.stroke(); }
    });
  },
  horse(ctx, c, E) {
    const pts = [[10, 44], [8, 26], [12, 10], [19, -2], [26, 8], [31, 24], [30, 44]];
    shape(ctx, pts, E.col || c.fur, { lw: 3.5, light: c.furL }, () => {
      flat(ctx, () => smoothPoly(ctx, [[15, 46], [13, 26], [16, 12], [19, 6], [23, 13], [26, 27], [25, 46]]), E.inner || c.inner, null);
      if (E.tip) { ctx.fillStyle = lin(ctx, 0, -2, 0, 16, [[0, E.tip], [0.6, E.tip], [1, rgba(E.tip, 0)]]); ctx.fillRect(0, -6, 40, 22); }
    });
  },
  pig(ctx, c, E) {
    const pts = [[5, 44], [6, 26], [13, 12], [26, 2], [37, 1], [36, 14], [32, 28], [33, 44]];
    shape(ctx, pts, E.col || c.fur, { lw: 3.5, light: c.furL }, () => {
      flat(ctx, () => smoothPoly(ctx, [[11, 46], [12, 28], [18, 16], [28, 9], [31, 16], [28, 30], [28, 46]]), E.inner || c.inner, null);
    });
    shape(ctx, [[26, 2], [37, 1], [42, 12], [38, 20], [33, 12]], shade(E.col || c.fur, -0.06), { lw: 3, hl: 0.2 });
  },
  horn(ctx, c, E) {
    const col = E.col || c.horn;
    shape(ctx, [[12, 44], [12, 30], [14, 18], [18, 7], [23, 0], [26, 5], [27, 17], [28, 30], [28, 44]], col, { lw: 3.4, hl: 0.5 }, () => {
      ctx.fillStyle = lin(ctx, 0, 0, 0, 16, [[0, shade(col, -0.3)], [1, rgba(shade(col, -0.3), 0)]]); ctx.fillRect(0, -4, 40, 20);
    });
  },
  goathorn(ctx, c, E) {
    const col = E.col || c.horn, cl = [[22, 42], [20, 28], [15, 15], [7, 5], [-3, 1], [-10, 5]];
    const p = tube(cl, [8, 7.5, 6.5, 5, 3.5, 2], 0.6);
    shape(ctx, p, col, { lw: 3.4, hl: 0.45 }, () => {
      ctx.strokeStyle = rgba(outlineOf(col), 0.45); ctx.lineWidth = 1.6;
      for (const [x, y, a] of [[19, 30, 0.2], [17, 22, 0.5], [12, 14, 0.8], [6, 8, 1.1]]) { ctx.save(); ctx.translate(x, y); ctx.rotate(a); ctx.beginPath(); ctx.moveTo(-9, 0); ctx.lineTo(9, 0); ctx.stroke(); ctx.restore(); }
    });
  },
  antler(ctx, c, E) {
    const col = E.col || c.antler;
    for (const br of [[[19, 44], [18, 28], [14, 14], [8, 2]], [[17, 26], [26, 18], [30, 8]], [[14, 13], [21, 4], [22, -6]], [[16, 20], [9, 14]]]) bone(ctx, br, col, 5.5, 3, outlineOf(col));
    for (const br of [[[19, 44], [18, 28], [14, 14], [8, 2]], [[17, 26], [26, 18], [30, 8]], [[14, 13], [21, 4], [22, -6]], [[16, 20], [9, 14]]]) strokeCurve(ctx, br, col, 5.5);
    ctx.save(); ctx.globalAlpha = 0.5; for (const br of [[[18, 36], [17, 26], [13, 14]], [[19, 24], [25, 18]]]) strokeCurve(ctx, br, shade(col, 0.4), 1.8); ctx.restore();
  },
  moose(ctx, c, E) {
    const col = E.col || c.antler;
    const pts = [[16, 44], [15, 32], [12, 24], [3, 18], [-7, 12], [-13, 3], [-10, -4], [-5, -1], [-4, -10], [1, -13], [4, -4], [8, -14], [13, -15], [14, -5], [19, -12], [24, -10], [24, 0], [29, -6], [32, 0], [28, 12], [24, 22], [24, 44]];
    shape(ctx, pts, col, { lw: 3.4, hl: 0.4 }, () => { ctx.strokeStyle = rgba(outlineOf(col), 0.3); ctx.lineWidth = 1.6; ctx.beginPath(); ctx.moveTo(19, 40); ctx.quadraticCurveTo(14, 20, 2, 6); ctx.stroke(); });
  },
  ossicone(ctx, c, E) {
    shape(ctx, () => rrect(ctx, 15, 14, 10, 32, 5), E.col || c.fur, { box: [15, 14, 10, 32], lw: 3.2 });
    shape(ctx, () => circle(ctx, 20, 12, 7), E.knob || c.dark, { box: [13, 5, 14, 14], lw: 3.2, hl: 0.4 });
  },
  trihorn(ctx, c, E) {
    const col = E.col || c.horn;
    const p = tube([[20, 44], [21, 30], [24, 16], [29, 2], [34, -10]], [8, 7, 5.5, 3.5, 1.2], 1);
    shape(ctx, p, col, { lw: 3.4, hl: 0.5 }, () => { ctx.fillStyle = lin(ctx, 0, 28, 0, 46, [[0, rgba(c.fur, 0)], [0.4, c.fur], [1, c.fur]]); ctx.fillRect(0, 28, 40, 20); });
  },
  dragonhorn(ctx, c, E) {
    const col = E.col || c.horn;
    const p = tube([[20, 44], [18, 30], [13, 18], [6, 9], [-3, 4]], [8, 7, 5.5, 3.5, 1.2], 1);
    shape(ctx, p, col, { lw: 3.4, hl: 0.5 }, () => { ctx.strokeStyle = rgba(outlineOf(col), 0.4); ctx.lineWidth = 1.5; for (const [x, y] of [[18, 32], [14, 22], [9, 14]]) { ctx.beginPath(); ctx.moveTo(x - 8, y - 2); ctx.lineTo(x + 7, y + 3); ctx.stroke(); } });
  },
  gills(ctx, c, E) {
    for (const [a, len] of [[-0.75, 26], [-0.1, 31], [0.55, 25]]) {
      ctx.save(); ctx.translate(20, 42); ctx.rotate(a);
      const cl = [[0, 0], [0, -len * 0.35], [1, -len * 0.7], [0, -len]];
      const pts = tube(cl, [3, 4.5, 4.5, 3.2], 0.8);
      const fr = [];
      for (let i = 1; i <= 5; i++) { const y = -len * (0.18 + i * 0.15); fr.push([-5.5, y, 4.2], [5.5, y + 2, 4.2]); }
      union(ctx, [poly(ctx, pts), ...fr.map(([x, y, r]) => circ(ctx, x, y, r))], E.col || c.gill, { box: [-10, -len - 4, 20, len + 4], lw: 3, hl: 0.4 });
      ctx.restore();
    }
  },
  tufts(ctx, c, E) {
    const col = E.col || c.fur;
    shape(ctx, [[8, 44], [8, 28], [11, 14], [14, 0], [19, 8], [23, 2], [26, 14], [31, 28], [32, 44]], col, { lw: 3.4, light: c.furL }, () => {
      featherLines(ctx, rgba(outlineOf(col), 0.45), [[14, 30, 15, 12], [21, 32, 22, 16], [27, 34, 27, 22]]);
    });
  },
  crest(ctx, c, E) {
    const col = E.col || c.fur, n = E.n || 3, len = E.len || 22;
    for (let i = 0; i < n; i++) {
      const a = -Math.PI / 2 + (i - (n - 1) / 2) * 0.42 + 0.25, l = len * (i === (n - 1) / 2 ? 1.1 : 0.85);
      shape(ctx, () => leafPath(ctx, 20, 42, l, 6.5, a), E.cols ? E.cols[i % E.cols.length] : col, { box: [20 + Math.cos(a) * l * 0.5 - 8, 42 + Math.sin(a) * l * 0.5 - 8, 16, 16], lw: 3, hl: 0.4 });
    }
  },
  curl(ctx, c, E) {
    const col = E.col || c.fur;
    const p = tube([[20, 44], [21, 34], [25, 25], [31, 19], [33, 12], [29, 7], [24, 9]], [5, 5, 4.5, 4, 3.5, 2.6, 1.6], 0.6);
    shape(ctx, p, col, { lw: 3, hl: 0.4 });
  },
  spikes(ctx, c, E) {
    shape(ctx, [[8, 44], [11, 26], [18, 10], [22, 4], [26, 12], [31, 28], [32, 44]], E.col || c.fur, { lw: 3.4, light: c.furL });
  },
};
function anEar(sp) {
  const E = sp.ear || { type: 'none' }, c = sp.c;
  return anSprite(`an_${sp.id}_ear`, 'ear', (ctx) => {
    const s = E.scale || 1;
    ctx.translate(20, 40); ctx.scale(s, s); ctx.translate(-20, -40);
    EARS[E.type || 'none'](ctx, c, E);
  });
}

// =====================================================================================================
// BODY (basis 62x58, pivot (31,52)). The scarf knot covers y<~28 (chest), arms hang from (23,14)/(42,15).
// =====================================================================================================
const AN_BODIES = {
  std: [[16, 54], [8, 40], [10, 22], [20, 9], [34, 5], [46, 10], [53, 24], [54, 40], [46, 54], [30, 57]],
  plump: [[13, 56], [3, 40], [4, 22], [15, 8], [32, 3], [49, 8], [58, 22], [59, 40], [50, 55], [31, 58]],
};
function belly(ctx, type, c, B) {
  if (!type) return;
  const col = B.bellyCol || c.belly || c.cream;
  if (type === 'front') { ctx.fillStyle = lin(ctx, 0, 14, 0, 58, [[0, rgba(col, 0.2)], [0.35, col], [1, shade(col, -0.06)]]); ellipse(ctx, 38, 38, 14, 21); ctx.fill(); }
  else if (type === 'full') { ctx.fillStyle = lin(ctx, 0, 8, 0, 60, [[0, shade(col, 0.1)], [1, shade(col, -0.06)]]); ellipse(ctx, 40, 35, 19, 28); ctx.fill(); }
  else if (type === 'under') { ctx.fillStyle = lin(ctx, 0, 36, 0, 58, [[0, rgba(col, 0)], [0.35, rgba(col, 0.85)], [1, col]]); ellipse(ctx, 33, 56, 26, 18); ctx.fill(); }
}
function anBody(sp) {
  const B = sp.body || {}, c = sp.c;
  return anSprite(`an_${sp.id}_body`, 'body', (ctx) => {
    const pts = B.pts || AN_BODIES[B.shape || 'std'];
    if (B.back) B.back(ctx, c);
    const base = c.body || c.fur;
    if (B.draw) B.draw(ctx, c, pts);
    else shape(ctx, pts, base, { light: c.bodyL || (c.body ? undefined : c.furL), hl: 0.3, outline: c.out }, () => { belly(ctx, B.belly, c, B); if (B.marks) B.marks(ctx, c); });
    if (B.front) B.front(ctx, c);
  });
}

// =====================================================================================================
// ARM (basis 26x36, pivot (12,8))
// =====================================================================================================
const ARM_PTS = [[6, 5], [19, 4], [20, 16], [22, 26], [15, 33], [6, 31], [4, 22], [5, 13]];
const ARMS = {
  paw(ctx, c, A) {
    const col = A.col || c.limb;
    shape(ctx, A.pts || ARM_PTS, col, { lw: 3.2, hl: 0.3, outline: A.out }, () => {
      if (A.paw) { ctx.fillStyle = A.paw; ellipse(ctx, 13, 31, 11, 7); ctx.fill(); }
      else { ctx.fillStyle = rgba('#FFFFFF', 0.14); ellipse(ctx, 13, 27, 6, 4); ctx.fill(); }
      if (A.marks) A.marks(ctx, c);
    });
    if (A.claws) { ctx.strokeStyle = rgba(outlineOf(col), 0.55); ctx.lineWidth = 1.4; ctx.beginPath(); ctx.moveTo(11, 33); ctx.lineTo(11, 30); ctx.moveTo(15, 32.5); ctx.lineTo(15, 29.5); ctx.stroke(); }
  },
  big(ctx, c, A) { ARMS.paw(ctx, c, Object.assign({ pts: [[3, 4], [21, 3], [24, 16], [27, 30], [21, 41], [8, 41], [2, 31], [2, 15]] }, A)); },
  hoof(ctx, c, A) {
    const col = A.col || c.limb;
    shape(ctx, [[6, 5], [19, 4], [20, 16], [21, 26], [20, 34], [6, 34], [5, 22], [5, 13]], col, { lw: 3.2, hl: 0.3 }, () => {
      ctx.fillStyle = lin(ctx, 0, 26, 0, 35, [[0, shade(c.hoof, 0.15)], [1, c.hoof]]); ctx.fillRect(0, 27, 30, 10);
      ctx.strokeStyle = rgba(outlineOf(c.hoof), 0.8); ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(4, 27); ctx.lineTo(24, 27); ctx.stroke();
      if (A.marks) A.marks(ctx, c);
    });
  },
  wing(ctx, c, A) {
    const col = A.col || c.wing || c.fur;
    const pts = [[4, 3], [18, 2], [23, 12], [24, 26], [20, 38], [15, 33], [11, 39], [6, 31], [3, 17]];
    shape(ctx, pts, col, { lw: 3.2, hl: 0.35 }, () => {
      if (A.tip) { ctx.fillStyle = lin(ctx, 0, 22, 0, 36, [[0, rgba(A.tip, 0)], [0.35, A.tip], [1, A.tip]]); ctx.fillRect(-2, 18, 30, 24); }
      if (A.band) { ctx.fillStyle = A.band; ctx.fillRect(-2, 15, 30, 8); }
      featherLines(ctx, rgba(outlineOf(col), 0.4), [[15, 18, 15, 33], [10, 20, 9, 31], [19, 16, 20, 30]]);
    });
  },
  flipper(ctx, c, A) {
    const col = A.col || c.limb;
    shape(ctx, [[5, 3], [19, 3], [22, 14], [22, 28], [17, 41], [10, 39], [5, 26], [4, 12]], col, { lw: 3.2, hl: 0.35 }, () => { if (A.under) { ctx.fillStyle = A.under; ellipse(ctx, 18, 26, 4, 14, -0.15); ctx.fill(); } });
  },
  batwing(ctx, c, A) {
    const col = A.col || c.wing;
    const mem = [[12, 4], [19, 6], [19, 18], [16, 32], [14, 44], [8, 38], [3, 44], [-2, 37], [-8, 41], [-10, 30], [-6, 18], [2, 8]];
    shape(ctx, mem, col, { lw: 3.2, hl: 0.3 }, () => { ctx.strokeStyle = rgba(shade(col, 0.35), 0.8); ctx.lineWidth = 1.8; for (const [x, y] of [[8, 38], [-2, 37], [-9, 30]]) { ctx.beginPath(); ctx.moveTo(14, 10); ctx.lineTo(x, y); ctx.stroke(); } });
    shape(ctx, [[8, 4], [19, 4], [20, 14], [17, 22], [12, 22], [8, 14]], A.arm || c.fur, { lw: 3, hl: 0.3 });
  },
  tiny(ctx, c, A) {
    const col = A.col || c.limb;
    shape(ctx, [[7, 4], [18, 4], [20, 12], [18, 19], [10, 20], [6, 13]], col, { lw: 3.2, hl: 0.3 });
    for (const [x, y] of [[13, 21], [18, 20]]) flat(ctx, () => smoothPoly(ctx, [[x - 2, y - 2], [x + 2, y - 2], [x + 1, y + 4]]), '#FFF6E0', '#6A5A4A', 1.4);
  },
  claw(ctx, c, A) {
    ARMS.paw(ctx, c, A);
    for (const x of [9, 13, 17]) flat(ctx, () => { ctx.beginPath(); ctx.moveTo(x - 2, 31); ctx.quadraticCurveTo(x - 1, 40, x + 2.5, 44); ctx.quadraticCurveTo(x + 2, 37, x + 2, 31); ctx.closePath(); }, A.clawCol || '#F4E8D2', '#5A4A3A', 1.5);
  },
  mitten(ctx, c, A) { // chameleon: thin arm with a two-toed grip
    const col = A.col || c.limb;
    shape(ctx, [[7, 5], [18, 5], [19, 18], [18, 26], [11, 27], [7, 18]], col, { lw: 3.2, hl: 0.3 });
    shape(ctx, () => { ellipse(ctx, 10, 30, 4.5, 4); }, col, { box: [5, 26, 10, 8], lw: 2.6 });
    shape(ctx, () => { ellipse(ctx, 18, 30, 4.5, 4); }, col, { box: [13, 26, 10, 8], lw: 2.6 });
  },
};
function anArm(sp) { const A = sp.arm || {}, c = sp.c; return anSprite(`an_${sp.id}_arm`, 'arm', (ctx) => ARMS[A.type || 'paw'](ctx, c, A)); }

// =====================================================================================================
// LEG (basis 34x36, pivot (14,6)); feet stand on y~34 and point right
// =====================================================================================================
const LEG_PTS = [[8, 3], [20, 3], [21, 18], [24, 24], [31, 27], [31, 33], [18, 34], [8, 33], [6, 18]];
const LEGS = {
  paw(ctx, c, L) {
    const col = L.col || c.limb;
    shape(ctx, L.pts || LEG_PTS, col, { lw: 3.2, hl: 0.25, outline: L.out }, () => {
      if (L.foot) { ctx.fillStyle = L.foot; ellipse(ctx, 21, 33, 14, 7); ctx.fill(); }
      if (L.marks) L.marks(ctx, c);
    });
    ctx.strokeStyle = rgba('#000000', 0.25); ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(24, 30); ctx.lineTo(24, 34); ctx.moveTo(28, 29); ctx.lineTo(28, 33); ctx.stroke();
  },
  big(ctx, c, L) { LEGS.paw(ctx, c, Object.assign({ pts: [[8, 3], [20, 3], [21, 16], [24, 23], [36, 26], [39, 33], [18, 34], [8, 33], [6, 18]] }, L)); },
  hoof(ctx, c, L) {
    const col = L.col || c.limb;
    shape(ctx, [[8, 3], [20, 3], [21, 18], [23, 26], [24, 34], [7, 34], [6, 25], [6, 16]], col, { lw: 3.2, hl: 0.25 }, () => {
      ctx.fillStyle = lin(ctx, 0, 26, 0, 35, [[0, shade(c.hoof, 0.15)], [1, c.hoof]]); ctx.fillRect(0, 27, 34, 10);
      ctx.strokeStyle = rgba(outlineOf(c.hoof), 0.8); ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(4, 27); ctx.lineTo(26, 27); ctx.stroke();
      if (L.marks) L.marks(ctx, c);
    });
  },
  bird(ctx, c, L) {
    const col = L.col || c.foot;
    bone(ctx, [[14, 2], [14, 16], [15, 29]], col, 4.5, 2.6);
    for (const t of [[[15, 30], [22, 31], [29, 33]], [[15, 30], [20, 26], [25, 25]], [[15, 30], [9, 33]]]) bone(ctx, t, col, 3.4, 2.4);
    for (const t of [[[15, 30], [22, 31], [29, 33]], [[15, 30], [20, 26], [25, 25]], [[15, 30], [9, 33]], [[14, 2], [14, 16], [15, 29]]]) strokeCurve(ctx, t, col, t.length === 3 && t[0][1] === 2 ? 4.5 : 3.4);
    if (L.thigh) shape(ctx, () => ellipse(ctx, 14, 8, 8, 8), L.thigh, { box: [6, 0, 16, 16], lw: 3 });
  },
  webbed(ctx, c, L) {
    const col = L.col || c.foot, leg = L.leg || col;
    bone(ctx, [[14, 2], [14, 14], [15, 24]], leg, 5, 2.8);
    strokeCurve(ctx, [[14, 2], [14, 14], [15, 24]], leg, 5);
    shape(ctx, [[9, 28], [14, 23], [22, 23], [32, 26], [35, 32], [30, 35], [12, 35], [8, 32]], col, { lw: 3, hl: 0.4 }, () => {
      ctx.strokeStyle = rgba(outlineOf(col), 0.45); ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(18, 27); ctx.lineTo(24, 34); ctx.moveTo(23, 26); ctx.lineTo(31, 33); ctx.stroke();
    });
  },
  dino(ctx, c, L) {
    const col = L.col || c.limb;
    shape(ctx, [[5, 1], [22, 1], [24, 15], [26, 22], [31, 24], [34, 29], [33, 35], [8, 35], [4, 22], [3, 10]], col, { lw: 3.4, hl: 0.3 }, () => { if (L.marks) L.marks(ctx, c); });
    for (const [x, y] of [[33, 31], [28, 33.5]]) flat(ctx, () => smoothPoly(ctx, [[x - 3, y - 3], [x + 3, y - 1], [x + 1.5, y + 3]]), '#FFF6E0', '#6A5A4A', 1.4);
  },
  flipper(ctx, c, L) {
    const col = L.col || c.limb;
    shape(ctx, [[8, 3], [20, 3], [21, 14], [24, 22], [33, 26], [36, 33], [24, 35], [10, 34], [6, 20]], col, { lw: 3.2, hl: 0.3 }, () => {
      ctx.strokeStyle = rgba(outlineOf(col), 0.4); ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(22, 27); ctx.lineTo(30, 33); ctx.moveTo(18, 28); ctx.lineTo(22, 34); ctx.stroke();
    });
  },
};
function anLeg(sp) { const L = sp.leg || {}, c = sp.c; return anSprite(`an_${sp.id}_leg`, 'leg', (ctx) => LEGS[L.type || 'paw'](ctx, c, L)); }

// =====================================================================================================
// TAIL (basis 92x96, pivot (82,78)); extends left/behind and up. Ground is at y≈108.
// =====================================================================================================
const TAIL_LINES = {
  plume: [[[86, 78], [70, 80], [52, 74], [36, 62], [25, 46], [21, 30], [24, 16]], [5, 10, 14, 16.5, 16, 12, 4]],
  fluffy: [[[86, 78], [70, 80], [50, 74], [33, 60], [22, 43], [20, 27], [25, 14]], [6, 12, 17, 20, 20, 15, 5]],
  thin: [[[86, 78], [72, 82], [56, 79], [44, 68], [39, 52], [41, 37], [37, 24], [29, 17]], [5, 5.5, 6, 6, 6, 5.8, 5.4, 4.6]],
  long: [[[86, 78], [70, 84], [52, 84], [36, 76], [26, 62], [24, 46], [28, 32]], [7, 8, 8.5, 8.5, 8, 7.5, 6]],
  curl: [[[86, 76], [76, 70], [64, 66], [53, 58], [49, 46], [55, 35], [67, 33], [73, 41], [69, 49], [61, 49]], [6, 9, 11, 12, 12, 11, 9, 7, 5, 2.5]],
  squirrel: [[[86, 78], [70, 82], [52, 78], [38, 64], [33, 46], [38, 28], [49, 13], [55, 0], [50, -11], [39, -14]], [6, 11, 16, 19, 21, 21, 20, 17, 13, 6]],
  monkey: [[[86, 78], [70, 85], [52, 84], [38, 72], [32, 56], [34, 41], [44, 33], [53, 38], [51, 47], [43, 47]], [5, 5, 5, 5, 4.8, 4.6, 4.4, 4, 3.6, 3]],
  reptile: [[[88, 72], [72, 78], [54, 83], [36, 85], [20, 82], [7, 75]], [12, 12.5, 11.5, 9, 6, 2.5]],
  big: [[[90, 70], [74, 76], [54, 82], [34, 86], [16, 86], [0, 80]], [16, 16, 14.5, 11.5, 7.5, 3]],
  kangaroo: [[[86, 74], [74, 82], [58, 90], [40, 96], [22, 100], [6, 102]], [11, 12, 11, 9.5, 7, 3.5]],
  otter: [[[86, 76], [70, 82], [50, 84], [30, 82], [14, 76], [3, 68]], [10, 11, 10, 8, 5, 2]],
  tuft: [[[86, 78], [74, 82], [62, 80], [53, 72], [48, 62], [47, 54]], [4, 4.2, 4.2, 4, 3.8, 3.6]],
  skunk: [[[86, 78], [70, 80], [54, 72], [42, 56], [36, 38], [38, 20], [48, 6], [58, 0], [64, 4]], [6, 11, 16, 20, 22, 21, 18, 13, 6]],
};
function tailTube(ctx, key, base, o = {}, inside) {
  const [cl, ws] = o.line || (Array.isArray(key) ? key : TAIL_LINES[key]);
  const k = o.wk || 1;
  const pts = tube(cl, ws.map(w => w * k), o.tip ?? 0.9);
  return { p: shape(ctx, pts, base, Object.assign({ lw: 4, hl: 0.3, light: o.light }, o.paint || {}), inside ? () => inside(cl, ws) : null), cl, ws, pts };
}
const TAILS = {
  none() { },
  custom(ctx, c, T) { T.draw(ctx, c); },
  plume(ctx, c, T) {
    tailTube(ctx, T.line || 'plume', T.col || c.fur, { light: c.furL, wk: T.wk }, (cl) => {
      const e = cl[cl.length - 1];
      if (T.tip) { ctx.fillStyle = rad(ctx, e[0], e[1], 0, e[0], e[1], T.tipR || 22, [[0, T.tip], [0.62, T.tip], [0.8, rgba(T.tip, 0)]]); ctx.fillRect(e[0] - 40, e[1] - 40, 80, 80); }
      if (T.stripe) strokeCurve(ctx, cl.slice(1), T.stripe, 9);
      ctx.strokeStyle = rgba('#ffffff', 0.25); ctx.lineWidth = 2; for (let i = 1; i < cl.length - 2; i += 2) { const p = cl[i]; ctx.beginPath(); ctx.arc(p[0] + 4, p[1] + 4, 8, 3.6, 4.4); ctx.stroke(); }
      if (T.marks) T.marks(ctx, c, cl);
    });
  },
  ringed(ctx, c, T) {
    const key = T.line || 'plume';
    tailTube(ctx, key, T.col || c.fur, { light: c.furL, wk: T.wk }, (cl) => {
      const L = curveLen(cl);
      bands(ctx, cl, T.ring, T.on || L / 9, T.off || L / 9, T.offset || 0);
      if (T.tip) { const e = cl[cl.length - 1]; ctx.fillStyle = T.tip; circle(ctx, e[0], e[1], T.tipR || 10); ctx.fill(); }
      if (T.marks) T.marks(ctx, c, cl);
    });
  },
  curl(ctx, c, T) {
    tailTube(ctx, 'curl', T.col || c.fur, { light: c.furL, wk: T.wk }, (cl) => {
      if (T.under) { ctx.save(); ctx.translate(3, 3); strokeCurve(ctx, cl.slice(1, 8), T.under, 9); ctx.restore(); }
      ctx.strokeStyle = rgba('#ffffff', 0.3); ctx.lineWidth = 2; ctx.beginPath(); ctx.arc(62, 46, 9, 3.4, 4.6); ctx.stroke();
    });
  },
  stub(ctx, c, T) {
    const r = T.r || 9;
    shape(ctx, () => circle(ctx, 80, 70, r), T.col || c.fur, { box: [80 - r, 70 - r, r * 2, r * 2], lw: 3.6, light: c.furL });
  },
  cotton(ctx, c, T) {
    const cs = [[78, 68, 8], [72, 62, 7], [80, 59, 7], [71, 71, 6.5], [85, 66, 6]];
    cloud(ctx, cs, T.col || '#FFFFFF', { lw: 3.4, hl: 0.4 });
  },
  wool(ctx, c, T) { cloud(ctx, [[78, 64, 8], [72, 57, 7], [80, 54, 6.5], [70, 66, 6], [84, 60, 6]], T.col || c.wool, { lw: 3.4, hl: 0.4 }); },
  tuft(ctx, c, T) {
    const { cl } = tailTube(ctx, T.line || 'tuft', T.col || c.fur, { light: c.furL }, T.marks ? (cl) => T.marks(ctx, c, cl) : null);
    const e = cl[cl.length - 1];
    shape(ctx, [[e[0] - 6, e[1] + 4], [e[0] - 9, e[1] - 6], [e[0] - 6, e[1] - 15], [e[0] - 1, e[1] - 11], [e[0] + 2, e[1] - 18], [e[0] + 6, e[1] - 9], [e[0] + 9, e[1] - 4], [e[0] + 5, e[1] + 4]], T.tuft, { lw: 3.4, hl: 0.35 });
  },
  hair(ctx, c, T) { // horse / unicorn: one flowing lock, optionally striped in several colours
    const cols = T.cols || [T.col];
    const cl = [[87, 72], [74, 66], [58, 66], [44, 74], [36, 88], [36, 100], [42, 106]];
    const pts = tube(cl, [6, 10, 13, 14, 13, 9, 3], 0.6);
    pts.splice(9, 0, [30, 104], [33, 96]); // a second wisp at the bottom
    shape(ctx, pts, cols[0], { lw: 3.8, hl: 0.35 }, () => {
      for (let i = 1; i < cols.length; i++) { ctx.save(); ctx.translate(-i * 6 + 4, i * 5 - 2); strokeCurve(ctx, cl.slice(1), cols[i], 7); ctx.restore(); }
      ctx.save(); ctx.translate(3, -3); strokeCurve(ctx, cl.slice(1, 5), rgba('#ffffff', 0.4), 2); ctx.restore();
      ctx.strokeStyle = rgba(outlineOf(cols[0]), 0.35); ctx.lineWidth = 1.5; ctx.save(); ctx.translate(-4, 4); openCurve(ctx, cl.slice(2)); ctx.stroke(); ctx.restore();
    });
  },
  paddle(ctx, c, T) {
    shape(ctx, tube([[86, 78], [76, 80], [68, 82]], [6, 6, 6], 0), c.fur, { lw: 3.6 });
    shape(ctx, () => ellipse(ctx, 46, 86, 27, 11, 0.12), T.col, { box: [19, 75, 54, 22], lw: 3.6, hl: 0.3 }, () => {
      ctx.strokeStyle = rgba(outlineOf(T.col), 0.45); ctx.lineWidth = 1.4;
      for (let i = -5; i <= 6; i++) { ctx.beginPath(); ctx.moveTo(26 + i * 8, 70); ctx.lineTo(42 + i * 8, 104); ctx.stroke(); ctx.beginPath(); ctx.moveTo(42 + i * 8, 70); ctx.lineTo(26 + i * 8, 104); ctx.stroke(); }
    });
  },
  squirrel(ctx, c, T) {
    tailTube(ctx, T.line || 'squirrel', T.col || c.fur, { light: c.furL, wk: T.wk }, (cl) => {
      if (T.stripe) { strokeCurve(ctx, cl.slice(1), T.stripe, T.stripeW || 12); }
      if (T.edge) { ctx.save(); ctx.translate(-6, 3); strokeCurve(ctx, cl.slice(2), rgba(T.edge, 0.6), 6); ctx.restore(); }
      ctx.strokeStyle = rgba('#ffffff', 0.28); ctx.lineWidth = 2;
      for (let i = 2; i < cl.length - 1; i++) { const p = cl[i]; ctx.beginPath(); ctx.arc(p[0] + 6, p[1] + 2, 9, 3.4, 4.3); ctx.stroke(); }
    });
  },
  reptile(ctx, c, T) {
    const key = T.line || 'reptile';
    const [cl, ws] = TAIL_LINES[key];
    if (T.spikes) {
      for (let i = 1; i < cl.length - 1; i++) {
        const a = cl[i - 1], b = cl[i + 1]; let dx = b[0] - a[0], dy = b[1] - a[1]; const d = Math.hypot(dx, dy); dx /= d; dy /= d;
        const nx = dy, ny = -dx, w = ws[i], x = cl[i][0] + nx * w * 0.8, y = cl[i][1] + ny * w * 0.8, h = 5 + w * 0.45;
        shape(ctx, [[x - dx * 6, y - dy * 6], [x + nx * h - dx * 2, y + ny * h - dy * 2], [x + dx * 6, y + dy * 6]], T.spikes, { lw: 3, hl: 0.4 });
      }
    }
    tailTube(ctx, key, T.col || c.fur, { light: c.furL }, (cl2) => {
      if (T.belly) { ctx.save(); ctx.translate(2, 5); strokeCurve(ctx, cl2, T.belly, 8); ctx.restore(); }
      if (T.stripes) { const L = curveLen(cl2); ctx.save(); ctx.translate(0, -6); bands(ctx, cl2, T.stripes, 4, L / 6 - 4, -8, 14); ctx.restore(); }
      if (T.marks) T.marks(ctx, c, cl2);
    });
    if (T.spade) { const e = cl[cl.length - 1]; shape(ctx, [[e[0] + 6, e[1] + 2], [e[0] - 4, e[1] - 10], [e[0] - 14, e[1] - 4], [e[0] - 10, e[1] + 6], [e[0] - 2, e[1] + 6]], T.spade, { lw: 3.4, hl: 0.4 }); }
  },
  spiral(ctx, c, T) { // chameleon
    const cl = [[86, 76], [72, 82], [56, 84], [42, 80], [32, 70], [30, 58], [37, 49], [47, 48], [52, 56], [47, 63], [41, 59]];
    const ws = [9, 9, 8.5, 8, 7.5, 7, 6.5, 6, 5, 4, 3];
    shape(ctx, tube(cl, ws, 0.8), T.col || c.fur, { lw: 3.6, light: c.furL }, () => {
      if (T.stripe) { const L = curveLen(cl); bands(ctx, cl, T.stripe, 5, L / 8 - 5, 0, 30); }
    });
  },
  feathers(ctx, c, T) {
    const cols = T.cols || [T.col || c.fur];
    const fs = T.fs || [[-2.55, 26], [-2.85, 30], [-3.15, 24]];
    fs.forEach(([a, len], i) => { const col = cols[i % cols.length]; shape(ctx, () => leafPath(ctx, T.x || 84, T.y || 74, len, T.w || 7, a), col, { box: [40, 40, 50, 40], lw: 3.2, hl: 0.4 }); });
  },
  fin(ctx, c, T) {
    const cl = [[86, 76], [70, 80], [52, 80], [34, 74], [20, 64], [10, 52]], ws = [9, 9.5, 9, 7.5, 5, 2];
    const fin = tube(cl.map(([x, y]) => [x, y]), ws.map(w => w + 7), 1.2);
    shape(ctx, fin, T.fin, { lw: 3, hl: 0.4, shadeAmt: 0.1 }, () => { ctx.strokeStyle = rgba(outlineOf(T.fin), 0.3); ctx.lineWidth = 1.4; for (let i = 0; i < 9; i++) { const p = cl[Math.min(cl.length - 1, Math.floor(i / 1.6))]; ctx.beginPath(); ctx.moveTo(p[0], p[1]); ctx.lineTo(p[0] - 6, p[1] - 18); ctx.stroke(); } });
    shape(ctx, tube(cl, ws, 0.9), T.col || c.fur, { lw: 3.6, light: c.furL }, () => { if (T.marks) T.marks(ctx, c, cl); });
  },
  corkscrew(ctx, c, T) {
    const col = T.col || c.fur, pts = [[84, 74], [76, 68], [70, 60], [74, 52], [82, 54], [80, 62], [72, 62], [66, 56], [66, 48]];
    bone(ctx, pts, col, 4.5, 3, outlineOf(col)); strokeCurve(ctx, pts, col, 4.5);
    ctx.save(); ctx.globalAlpha = 0.5; strokeCurve(ctx, pts.slice(1, 4), shade(col, 0.5), 1.5); ctx.restore();
  },
  flippers(ctx, c, T) { // seal rear flippers
    const col = T.col || c.fur;
    shape(ctx, tube([[88, 74], [76, 78], [64, 80]], [10, 9, 8], 0.4), col, { lw: 3.6, light: c.furL });
    for (const a of [0.45, -0.15]) { ctx.save(); ctx.translate(64, 80); ctx.rotate(a); shape(ctx, [[2, -5], [-12, -9], [-22, -14], [-24, -6], [-22, 2], [-12, 4], [2, 5]], T.flip || col, { lw: 3.2, hl: 0.3 }); ctx.restore(); }
  },
};
function anTail(sp) { const T = sp.tail || { type: 'none' }, c = sp.c; return anSprite(`an_${sp.id}_tail`, 'tail', (ctx) => TAILS[T.type || 'none'](ctx, c, T)); }

// =====================================================================================================
// SPECIES
// =====================================================================================================
const AN_SPECIES = [];
function animal(id, name, rarity, scarf, def) { def.c.furL = def.c.furL || shade(def.c.fur, 0.3); def.c.limb = def.c.limb || def.c.fur; def.c.inner = def.c.inner || def.c.cream; AN_SPECIES.push(Object.assign({ id, name, rarity, scarf }, def)); }

// ---- species-specific feature painters ----
function beak(ctx, col, o = {}) { // small pointed beak
  const s = o.s || 1; ctx.save(); ctx.translate(o.x ?? 58, o.y ?? 57); ctx.scale(s, s);
  shape(ctx, [[-8, -4], [4, -5.5], [17, 0], [5, 5], [-8, 4]], col, { lw: 3, hl: 0.55 });
  ctx.strokeStyle = rgba(outlineOf(col), 0.5); ctx.lineWidth = 1.4; ctx.beginPath(); ctx.moveTo(-6, 0.5); ctx.lineTo(14, 0.5); ctx.stroke();
  ctx.restore();
}
function bill(ctx, col) {
  shape(ctx, [[45, 59], [53, 53], [73, 51], [92, 53], [100, 60], [94, 68], [74, 71], [54, 70], [45, 65]], col, { lw: 3.4, hl: 0.55 });
  ctx.fillStyle = rgba(outlineOf(col), 0.55); ellipse(ctx, 76, 56, 2, 1.3); ctx.fill(); ellipse(ctx, 86, 56.5, 2, 1.3); ctx.fill();
}
function lionMane(ctx, col) {
  const cs = [[52, 48, 44]];
  for (let i = 0; i < 18; i++) {
    const a = -Math.PI / 2 + i / 18 * Math.PI * 2;
    const x = 52 + Math.cos(a) * 49, y = 47 + Math.sin(a) * 46;
    if (y > 72 && x > 22 && x < 82) continue;
    cs.push([x, y, 14]);
  }
  cloud(ctx, cs, col, { lw: 4, hl: 0.3 }, () => {
    ctx.strokeStyle = rgba(shade(col, -0.35), 0.5); ctx.lineWidth = 2;
    for (let i = 0; i < 18; i++) { const a = -Math.PI / 2 + (i + 0.5) / 18 * Math.PI * 2; ctx.beginPath(); ctx.moveTo(52 + Math.cos(a) * 40, 47 + Math.sin(a) * 38); ctx.lineTo(52 + Math.cos(a) * 54, 47 + Math.sin(a) * 51); ctx.stroke(); }
  });
}
function maneBack(ctx, cols, o = {}) {
  const strands = o.strands || [
    [[[40, 6], [26, 6], [12, 14], [2, 30], [-4, 50], [-4, 68]], [7, 9, 10, 10, 8, 4]],
    [[[30, 12], [16, 22], [6, 40], [4, 58], [8, 74], [14, 86]], [6, 8, 9, 9, 7, 3]],
    [[[46, 4], [32, 0], [16, 4], [2, 16], [-8, 34]], [6, 8, 8, 7, 3]],
  ];
  strands.forEach(([cl, ws], i) => {
    const col = cols[i % cols.length];
    shape(ctx, tube(cl, ws, 0.8), col, { lw: 3.6, hl: 0.35 }, () => { ctx.save(); ctx.translate(2, -1); strokeCurve(ctx, cl.slice(1, -1), rgba('#ffffff', 0.35), 1.6); ctx.restore(); });
  });
}
function forelock(ctx, cols) {
  const tufts = [[[38, 7], [48, 0], [58, 4], [60, 14], [55, 26], [50, 16], [44, 22], [40, 14]], [[50, 4], [62, 2], [70, 10], [68, 20], [62, 28], [58, 18]]];
  tufts.forEach((t, i) => shape(ctx, t, cols[(i + 1) % cols.length], { lw: 3.4, hl: 0.4 }));
}
function unicornHorn(ctx, col) {
  const cl = [[47, 18], [48, 2], [50, -14], [53, -32]];
  shape(ctx, tube(cl, [8, 6.2, 4, 1.3], 1), col, { lw: 3.4, hl: 0.6, gloss: true }, () => {
    ctx.strokeStyle = rgba(outlineOf(col), 0.5); ctx.lineWidth = 1.7;
    for (let i = 0; i < 5; i++) { const y = 14 - i * 10; ctx.beginPath(); ctx.moveTo(38, y + 3); ctx.quadraticCurveTo(48, y - 1, 58, y - 6); ctx.stroke(); }
  });
  sparkle(ctx, 66, -22, 7, '#FFFFFF', 0.95); sparkle(ctx, 34, -8, 4.5, '#FFFFFF', 0.85);
}
function snout(ctx, col, nos) {
  shape(ctx, () => ellipse(ctx, 60, 57, 11, 8), col, { box: [49, 49, 22, 16], lw: 3.2, hl: 0.45 });
  ctx.fillStyle = nos; ellipse(ctx, 56, 57.5, 2.1, 3.1, 0.2); ctx.fill(); ellipse(ctx, 64.5, 57, 2.1, 3.1, -0.2); ctx.fill();
}
function elephantEars(ctx, c) {
  shape(ctx, [[72, 13], [90, 4], [106, 8], [114, 22], [110, 38], [98, 40], [88, 28]], shade(c.fur, -0.08), { lw: 3.8 }, () => { flat(ctx, () => smoothPoly(ctx, [[84, 16], [96, 10], [106, 16], [108, 28], [100, 34]]), c.inner, null); });
  shape(ctx, [[30, 18], [14, 8], [-6, 8], [-22, 20], [-29, 42], [-25, 62], [-11, 76], [5, 80], [16, 70], [14, 50]], c.fur, { lw: 4 }, () => {
    flat(ctx, () => smoothPoly(ctx, [[16, 22], [2, 16], [-11, 21], [-20, 35], [-22, 52], [-16, 65], [-4, 72], [8, 64], [6, 44]]), c.inner, null);
  });
}
function trunk(ctx, c) {
  const cl = [[86, 52], [94, 62], [104, 66], [114, 62], [119, 52], [117, 44]];
  shape(ctx, tube(cl, [10, 8.5, 7.5, 6.8, 6.2, 6], 0.2), c.fur, { lw: 3.8, light: c.furL }, () => {
    ctx.strokeStyle = rgba(outlineOf(c.fur), 0.4); ctx.lineWidth = 1.6;
    for (const [x, y, a] of [[96, 62, 1.2], [104, 64, 1.5], [111, 60, 2.2]]) { ctx.save(); ctx.translate(x, y); ctx.rotate(a); ctx.beginPath(); ctx.moveTo(-5, 0); ctx.lineTo(5, 0); ctx.stroke(); ctx.restore(); }
  });
  flat(ctx, () => ellipse(ctx, 117, 44, 5, 2.5, -0.2), shade(c.fur, -0.35), null);
}
function dragonWings(ctx, c) {
  const far = [[36, 14], [42, -6], [52, -18], [58, -10], [62, 2], [54, 10]];
  shape(ctx, far, shade(c.wing, -0.2), { lw: 3.4, hl: 0.2 });
  const mem = [[28, 18], [12, 4], [-8, -8], [-28, -14], [-44, -8], [-38, 2], [-46, 10], [-36, 16], [-40, 26], [-24, 26], [-6, 30], [12, 32]];
  shape(ctx, mem, c.wing, { lw: 3.6, hl: 0.35 }, () => {
    ctx.strokeStyle = rgba(outlineOf(c.wing), 0.55); ctx.lineWidth = 2.4;
    for (const [x, y] of [[-44, -8], [-46, 10], [-40, 26]]) { ctx.beginPath(); ctx.moveTo(26, 18); ctx.quadraticCurveTo((26 + x) / 2, (18 + y) / 2 - 8, x, y); ctx.stroke(); }
  });
  bone(ctx, [[26, 18], [6, 2], [-16, -8], [-30, -12]], c.fur, 3.5, 2.6);
}

// ---------------------------------------------------------------- batch 1
animal('fox', 'Fox', 'common', '#2F9BD8', {
  c: { fur: '#EE7A30', furL: '#FFA864', cream: '#FFF5EA', limb: '#3A2622', nose: '#2A1814', dark: '#3A2622' },
  head: { shape: 'fluffy', muzzle: 'mask' },
  ear: { type: 'pointy', scale: 1.12, tip: '#3A2622', inner: '#FFF5EA', inner2: '#F7C9A0' },
  body: { belly: 'front' },
  tail: { type: 'plume', tip: '#FFF8F0' },
});
animal('cat', 'Tabby Cat', 'common', '#3D9BE0', {
  c: { fur: '#F5A443', furL: '#FFCB7E', cream: '#FFF6E8', dark: '#D9702A', nose: '#FF8E9E', inner: '#FFB7BE' },
  head: {
    shape: 'fluffy', muzzle: 'puffs', nose: 'small', whiskers: true,
    marks: (ctx, c) => blades(ctx, c.dark, [[46, 7, 16, 3.6, 1.62], [57, 4, 18, 4, 1.5], [68, 8, 15, 3.6, 1.42], [-3, 44, 17, 3.4, 0.08], [-3, 54, 15, 3.2, -0.05], [103, 42, 16, 3.4, 3.06], [103, 52, 14, 3.2, 3.2]]),
  },
  ear: { type: 'cat' },
  body: { belly: 'front', marks: (ctx, c) => blades(ctx, c.dark, [[4, 26, 18, 4.5, 0.15], [2, 36, 20, 4.5, 0], [4, 46, 17, 4, -0.15]]) },
  arm: { paw: '#FFF6E8', marks: (ctx, c) => blades(ctx, c.dark, [[2, 14, 13, 3, 0.1]]) },
  leg: { foot: '#FFF6E8', marks: (ctx, c) => blades(ctx, c.dark, [[4, 12, 13, 3, 0]]) },
  tail: { type: 'ringed', line: 'thin', ring: '#D9702A', on: 7, off: 9 },
});
animal('bear', 'Brown Bear', 'common', '#E2443F', {
  c: { fur: '#A86B3F', furL: '#CC9062', cream: '#EAC9A0', nose: '#2A1A14', inner: '#E2B184' },
  head: { shape: 'chubby', muzzle: 'patch', nose: 'button' },
  ear: { type: 'round' },
  body: { belly: 'front', bellyCol: '#D9A877' },
  arm: { paw: '#8C5530' }, leg: { foot: '#8C5530' },
  tail: { type: 'stub', r: 8 },
});
animal('panda', 'Panda', 'epic', '#5BD14A', {
  c: { fur: '#FAFAFA', furL: '#FFFFFF', cream: '#FFFFFF', dark: '#2B2A31', limb: '#2B2A31', nose: '#2B2A31', inner: '#55535E', out: '#5C6070' },
  head: { shape: 'chubby', nose: 'button', marks: (ctx, c) => dots(ctx, c.dark, [[40, 49, 11.5, 15, 0.6], [75, 48, 12, 15, -0.55]]) },
  ear: { type: 'round', col: '#2B2A31', inner: '#55535E' },
  body: { marks: (ctx, c) => { ctx.fillStyle = c.dark; ellipse(ctx, 31, 6, 36, 22); ctx.fill(); } },
  tail: { type: 'stub', col: '#FAFAFA', r: 7 },
});
animal('rabbit', 'Bunny', 'common', '#FF8A3A', {
  c: { fur: '#CDB29A', furL: '#EBD5C0', cream: '#FFFFFF', nose: '#F48EA2', inner: '#FFB6C4' },
  head: { shape: 'round', muzzle: 'puffs', nose: 'small', whiskers: true, top: (ctx) => teeth(ctx) },
  ear: { type: 'long' },
  body: { belly: 'front', bellyCol: '#FFF8F0' },
  arm: { paw: '#FFF8F0' }, leg: { type: 'big', foot: '#FFF8F0' },
  tail: { type: 'cotton' },
});
animal('lion', 'Lion', 'epic', '#3D7BE0', {
  c: { fur: '#F2B451', furL: '#FFD483', cream: '#FFF1D6', nose: '#8A4A34', inner: '#E8955A', mane: '#C9682C' },
  head: { shape: 'round', muzzle: 'puffs', nose: 'button', back: (ctx, c) => { lionMane(ctx, c.mane); roundEarsInHead(ctx, c.fur, c.inner, 12); } },
  body: { belly: 'front' },
  tail: { type: 'tuft', tuft: '#C9682C' },
});
animal('elephant', 'Elephant', 'epic', '#FFB42E', {
  c: { fur: '#A9B3C6', furL: '#CDD5E3', cream: '#DDE3EE', inner: '#F4B8C8', nose: '#6E7890' },
  head: { shape: 'round', nose: 'none', back: elephantEars, front: trunk },
  body: { belly: 'front', bellyCol: '#C3CBDA' },
  arm: { paw: '#C3CBDA' }, leg: { foot: '#C3CBDA' },
  tail: { type: 'tuft', tuft: '#6E7890' },
});
animal('penguin', 'Penguin', 'common', '#E2443F', {
  c: { fur: '#2E3548', furL: '#4A5470', cream: '#FFFFFF', beak: '#FF9F2E', foot: '#FF9F2E' },
  head: {
    shape: 'oval', nose: 'none',
    marks: (ctx) => { ctx.fillStyle = lin(ctx, 0, 20, 0, 86, [[0, '#FFFFFF'], [1, '#E8EEF6']]); smoothPoly(ctx, [[22, 32], [36, 24], [50, 30], [58, 26], [72, 21], [88, 28], [96, 46], [92, 66], [78, 80], [58, 86], [36, 84], [18, 74], [12, 56], [14, 40]]); ctx.fill(); },
    front: (ctx, c) => beak(ctx, c.beak),
  },
  body: { shape: 'plump', belly: 'full', bellyCol: '#FFFFFF' },
  arm: { type: 'flipper' },
  leg: { type: 'webbed' },
  tail: { type: 'feathers', fs: [[-2.7, 16], [-2.95, 18]] },
});
animal('duck', 'Duck', 'common', '#3DB6F0', {
  c: { fur: '#FBFAF4', furL: '#FFFFFF', cream: '#FFFFFF', bill: '#FFA53A', foot: '#FF9A2E', out: '#7E7A6E' },
  head: { shape: 'oval', nose: 'none', back: (ctx, c) => { shape(ctx, tube([[50, 12], [50, 2], [56, -6], [63, -6], [64, 0]], [5, 4.5, 3.5, 2.5, 1.5], 0.6), c.fur, { lw: 3.2, outline: c.out, hl: 0.4 }); shape(ctx, tube([[42, 12], [38, 2], [32, -2]], [4.5, 3.5, 1.5], 0.6), c.fur, { lw: 3.2, outline: c.out, hl: 0.4 }); }, front: (ctx, c) => bill(ctx, c.bill) },
  body: { shape: 'plump' },
  arm: { type: 'wing', col: '#F3F1E8' },
  leg: { type: 'webbed' },
  tail: { type: 'feathers', fs: [[-2.3, 18], [-2.6, 20], [-2.9, 16]], y: 70 },
});
animal('frog', 'Frog', 'common', '#FF5A6E', {
  c: { fur: '#6CC24A', furL: '#A2E670', cream: '#E4F7B4', dark: '#4A9A3A', nose: '#2E5A24' },
  head: { shape: 'frog', muzzle: 'lower', nose: 'dots', noseOff: [3, -3] },
  body: { shape: 'plump', belly: 'full', marks: (ctx, c) => dots(ctx, c.dark, [[10, 22, 5], [16, 36, 4], [24, 12, 3.5], [8, 46, 3.5]]) },
  arm: { paw: '#8ED86A' },
  leg: { type: 'webbed', col: '#5DB040', leg: '#6CC24A' },
});
const UNI_MANE = ['#FF8FC8', '#B48AFF', '#7CC8FF', '#7FE8B8'];
animal('unicorn', 'Unicorn', 'legendary', '#B48AFF', {
  c: { fur: '#FFFFFF', furL: '#FFFFFF', cream: '#FFF0F8', inner: '#FFC2DD', hoof: '#F6C94E', horn: '#FFD86E', muzzle: '#FFE6F2', nose: '#D88AB0', out: '#8F7BB8' },
  head: { blushOver: true, shape: 'long', nose: 'none', back: () => { }, front: (ctx, c) => bigMuzzle(ctx, c.muzzle, { nostrilCol: c.nose }), top: (ctx, c) => { forelock(ctx, UNI_MANE); unicornHorn(ctx, c.horn); } },
  ear: { type: 'horse' },
  body: {},
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'hair', cols: UNI_MANE },
});
AN_SPECIES[AN_SPECIES.length - 1].head.back = (ctx) => maneBack(ctx, UNI_MANE);
animal('dragon', 'Baby Dragon', 'legendary', '#FF5A6E', {
  c: { fur: '#8A5CE0', furL: '#B590FF', cream: '#FFD36E', belly: '#FFD36E', horn: '#FFF1D6', wing: '#C4A0FF', nose: '#4A2C8A', muzzle: '#A783F0' },
  head: {
    shape: 'round', muzzle: 'patch', nose: 'dots',
    back: (ctx, c) => { for (const [x, y, a] of [[8, 40, -2.6], [4, 54, -2.9], [8, 68, 2.9]]) shape(ctx, () => leafPath(ctx, x + 8, y, 22, 7, a), c.cream, { box: [x - 20, y - 12, 30, 24], lw: 3.4, hl: 0.4 }); },
  },
  ear: { type: 'dragonhorn' },
  body: { belly: 'front', back: dragonWings, marks: (ctx) => { ctx.strokeStyle = 'rgba(160,100,20,0.45)'; ctx.lineWidth = 1.6; for (const y of [30, 38, 46]) { ctx.beginPath(); ctx.moveTo(26, y); ctx.quadraticCurveTo(38, y + 3, 50, y - 1); ctx.stroke(); } } },
  arm: { claws: true }, leg: { type: 'dino' },
  tail: { type: 'reptile', spikes: '#FFD36E', spade: '#FFD36E', belly: '#FFD36E' },
});
animal('cow', 'Cow', 'common', '#3D7BE0', {
  c: { fur: '#FAFAF7', furL: '#FFFFFF', cream: '#FFFFFF', dark: '#2E2B30', muzzle: '#F7B8BE', nose: '#C4606E', horn: '#F3E7CC', hoof: '#4A3C38', inner: '#F7B8BE', out: '#5E5A60' },
  head: { blushOver: true,
    shape: 'long', nose: 'none',
    back: (ctx, c) => sideEars(ctx, c.fur, c.inner),
    marks: (ctx, c) => { ctx.fillStyle = c.dark; smoothPoly(ctx, [[0, 20], [22, 14], [34, 24], [30, 40], [16, 50], [0, 46]]); ctx.fill(); smoothPoly(ctx, [[70, 0], [96, 6], [100, 28], [86, 30], [76, 18]]); ctx.fill(); },
    front: (ctx, c) => bigMuzzle(ctx, c.muzzle, { nostrilCol: '#B45A68' }),
  },
  ear: { type: 'horn' },
  body: { marks: (ctx, c) => { ctx.fillStyle = c.dark; smoothPoly(ctx, [[4, 28], [18, 22], [24, 34], [16, 46], [4, 44]]); ctx.fill(); smoothPoly(ctx, [[40, 40], [52, 36], [58, 48], [46, 56]]); ctx.fill(); } },
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'tuft', tuft: '#2E2B30' },
});
animal('pig', 'Piglet', 'common', '#5BD14A', {
  c: { fur: '#FFB8C6', furL: '#FFD9E1', cream: '#FFD6DF', nose: '#E07A92', inner: '#FF94AA', hoof: '#D9708A' },
  head: { blushOver: true, shape: 'chubby', nose: 'none', front: (ctx) => snout(ctx, '#FF9DB2', '#C8506A') },
  ear: { type: 'pig', scale: 0.72 },
  body: { shape: 'plump', belly: 'front', bellyCol: '#FFD0DA' },
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'corkscrew' },
});
// ---------------------------------------------------------------- batch 2: dogs, cats, bears, small mammals
function spikyArc(ctx, cx, cy, r0, r1, a0, a1, n, close = [cx, cy]) {
  return () => {
    ctx.beginPath(); ctx.moveTo(close[0], close[1]);
    for (let i = 0; i <= n * 2; i++) { const a = a0 + (a1 - a0) * i / (n * 2), r = i % 2 ? r1 : r0; ctx.lineTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r); }
    ctx.closePath();
  };
}
const TIGER_HEAD = [[46, 6, 14, 3.4, 1.62], [57, 3, 17, 4, 1.52], [68, 7, 13, 3.4, 1.42], [-3, 32, 18, 4, 0.14], [-3, 42, 16, 3.6, 0.04], [-3, 52, 13, 3.2, -0.08], [103, 30, 17, 4, 3.0], [103, 40, 15, 3.6, 3.1], [103, 50, 12, 3.2, 3.22]];
const TIGER_BODY = [[0, 22, 20, 4.5, 0.25], [-2, 33, 22, 4.5, 0.05], [0, 44, 18, 4, -0.15], [56, 30, 12, 3.5, 3.0], [56, 42, 10, 3.2, 3.2]];
function catLike(id, name, rarity, scarf, c, o = {}) {
  animal(id, name, rarity, scarf, Object.assign({
    c,
    head: { shape: 'fluffy', muzzle: 'puffs', nose: 'small', whiskers: true },
    ear: { type: 'cat' },
    body: { belly: 'front' },
    tail: { type: 'plume', line: 'thin' },
  }, o));
}
animal('arctic_fox', 'Arctic Fox', 'epic', '#E84A6A', {
  c: { fur: '#EEF3FA', furL: '#FFFFFF', cream: '#FFFFFF', limb: '#E4EAF4', nose: '#2D3142', inner: '#C9D5E8', out: '#5F7194' },
  head: { shape: 'fluffy', muzzle: 'mask', marks: (ctx) => { ctx.fillStyle = lin(ctx, 0, 4, 0, 40, [[0, 'rgba(176,196,226,0.55)'], [1, 'rgba(176,196,226,0)']]); ctx.fillRect(-10, 0, 120, 40); } },
  ear: { type: 'pointy', scale: 0.86, inner: '#C9D5E8', inner2: '#F2C8D4' },
  body: { belly: 'front', bellyCol: '#FFFFFF' },
  tail: { type: 'plume', line: 'fluffy', tip: '#FFFFFF', col: '#E2EAF6' },
});
animal('wolf', 'Wolf', 'rare', '#E8A12F', {
  c: { fur: '#8E96A8', furL: '#BCC3D2', cream: '#F1F3F7', limb: '#7A8294', nose: '#22242C', dark: '#565D6E', inner: '#DADDE6' },
  head: { shape: 'fluffy', muzzle: 'mask', marks: (ctx, c) => { ctx.fillStyle = lin(ctx, 0, 0, 0, 36, [[0, rgba(c.dark, 0.9)], [1, rgba(c.dark, 0)]]); ctx.fillRect(-10, -4, 120, 42); blades(ctx, c.dark, [[57, 6, 30, 4.5, 1.57]]); } },
  ear: { type: 'pointy', scale: 1.08, tip: '#454B5A', inner: '#DADDE6' },
  body: { belly: 'front', marks: (ctx, c) => { ctx.fillStyle = rgba(c.dark, 0.8); ellipse(ctx, 6, 20, 16, 26); ctx.fill(); } },
  tail: { type: 'plume', line: 'fluffy', tip: '#3E4350' },
});
animal('husky', 'Husky', 'rare', '#E2443F', {
  c: { fur: '#56617A', furL: '#7E8AA4', cream: '#FFFFFF', limb: '#F2F4F8', nose: '#1E2028', inner: '#F2F4F8', belly: '#FFFFFF' },
  head: { shape: 'fluffy', marks: (ctx) => { ctx.fillStyle = '#FFFFFF'; smoothPoly(ctx, [[-6, 42], [10, 38], [26, 35], [40, 38], [51, 44], [57, 49], [64, 44], [74, 36], [88, 34], [104, 40], [106, 92], [-6, 92]]); ctx.fill(); dots(ctx, '#FFFFFF', [[37, 26, 6.5, 4.2, -0.2], [76, 24, 6.5, 4.2, 0.2]]); } },
  ear: { type: 'pointy', scale: 1.05, inner: '#F2F4F8', inner2: '#F4C6CC' },
  body: { belly: 'full' },
  arm: { col: '#F2F4F8' }, leg: { col: '#F2F4F8' },
  tail: { type: 'curl', under: '#FFFFFF' },
});
animal('corgi', 'Corgi', 'common', '#3D7BE0', {
  c: { fur: '#F39A3C', furL: '#FFC27A', cream: '#FFFFFF', nose: '#2A1A16', inner: '#FFE6D2' },
  head: { shape: 'round', muzzle: 'mask', marks: (ctx) => { ctx.fillStyle = '#FFFFFF'; smoothPoly(ctx, [[54, 8], [60, 8], [62, 30], [66, 52], [50, 52], [52, 30]]); ctx.fill(); } },
  ear: { type: 'pointy', scale: 1.42, inner: '#FFE6D2', inner2: '#FFCFB8' },
  body: { belly: 'full', bellyCol: '#FFFFFF' },
  arm: { paw: '#FFFFFF' }, leg: { foot: '#FFFFFF' },
  tail: { type: 'stub', r: 8 },
});
animal('shiba', 'Shiba Inu', 'rare', '#C8364A', {
  c: { fur: '#DE8238', furL: '#FBAE6C', cream: '#FFF1DE', nose: '#2A1A16' },
  head: { shape: 'chubby', muzzle: 'mask', marks: (ctx, c) => dots(ctx, c.cream, [[37, 25, 6, 4, -0.2], [76, 23, 6, 4, 0.2]]) },
  ear: { type: 'pointy', scale: 0.84, inner: '#FFF1DE' },
  body: { belly: 'front' },
  arm: { paw: '#FFF3E2' }, leg: { foot: '#FFF3E2' },
  tail: { type: 'curl', under: '#FFF3E2' },
});
animal('dalmatian', 'Dalmatian', 'rare', '#E2443F', {
  c: { fur: '#FAFAFA', furL: '#FFFFFF', cream: '#FFFFFF', nose: '#1E1C22', dark: '#25232B', out: '#5A5A66' },
  head: {
    shape: 'round', nose: 'button', back: (ctx, c) => floppyFar(ctx, c.dark),
    marks: (ctx, c) => dots(ctx, c.dark, [[52, 14, 4], [86, 26, 3.5], [93, 50, 3], [24, 72, 3], [88, 72, 3.5], [40, 22, 2.5], [70, 6, 3]]),
    front: (ctx, c) => floppyNear(ctx, c.dark),
  },
  body: { marks: (ctx, c) => dots(ctx, c.dark, [[12, 30, 4], [22, 44, 3.5], [46, 48, 3], [8, 46, 2.5], [40, 32, 2.5]]) },
  arm: { marks: (ctx) => dots(ctx, '#25232B', [[10, 20, 3]]) }, leg: { marks: (ctx) => dots(ctx, '#25232B', [[12, 14, 3]]) },
  tail: { type: 'plume', line: 'thin', marks: (ctx, c, cl) => dots(ctx, c.dark, [[cl[2][0], cl[2][1], 3.5], [cl[4][0] - 2, cl[4][1], 3], [cl[6][0], cl[6][1] + 2, 3]]) },
});
animal('beagle', 'Beagle', 'common', '#2E9E5B', {
  c: { fur: '#C98A4E', furL: '#E8AE72', cream: '#FFFFFF', body: '#FFFFFF', bodyL: '#FFFFFF', nose: '#2A1A16', dark: '#2E2A30', ear: '#8C5630', limb: '#FFFFFF' },
  head: {
    shape: 'round', muzzle: 'patch', nose: 'button', back: (ctx, c) => floppyFar(ctx, c.ear, 10, 3),
    marks: (ctx) => { ctx.fillStyle = '#FFFFFF'; smoothPoly(ctx, [[54, 10], [60, 10], [63, 34], [68, 56], [48, 56], [52, 34]]); ctx.fill(); },
    front: (ctx, c) => floppyNear(ctx, c.ear, 12, 3),
  },
  body: { marks: (ctx, c) => { ctx.fillStyle = '#C98A4E'; ellipse(ctx, 12, 22, 22, 24); ctx.fill(); ctx.fillStyle = c.dark; ellipse(ctx, 8, 20, 17, 20); ctx.fill(); } },
  tail: { type: 'plume', line: 'thin', col: '#C98A4E', tip: '#FFFFFF', tipR: 16 },
});
catLike('black_cat', 'Black Cat', 'common', '#FFB42E', { fur: '#3B3547', furL: '#5E5770', cream: '#9891AC', nose: '#F08BA6', inner: '#E68AA8' }, {
  head: { shape: 'fluffy', muzzle: 'puffs', nose: 'small', whiskers: 'rgba(255,255,255,0.75)' },
  body: {},
});
catLike('siamese', 'Siamese Cat', 'rare', '#3DB6F0', { fur: '#F3E6D3', furL: '#FFF8EE', cream: '#FFF3E6', muzzle: '#E9D2BC', dark: '#5E4436', nose: '#4A3028', inner: '#D9A090', limb: '#6A4E3E' }, {
  head: { shape: 'round', muzzle: 'puffs', nose: 'small', noseScale: 1.2, whiskers: true, marks: (ctx) => { soft(ctx, 58, 52, 30, '#6E5040', 0.85); } },
  ear: { type: 'cat', col: '#6A4E3E', inner: '#C9958A' },
  body: {},
  tail: { type: 'plume', line: 'thin', col: '#6A4E3E' },
});
animal('tiger', 'Tiger', 'epic', '#2EB5A5', {
  c: { fur: '#F58A2C', furL: '#FFB45E', cream: '#FFFFFF', dark: '#2A1E1E', nose: '#E9798C', inner: '#FFF0E0' },
  head: { shape: 'fluffy', muzzle: 'cheeks', nose: 'small', noseScale: 1.3, whiskers: true, marks: (ctx, c) => { blades(ctx, c.dark, TIGER_HEAD); dots(ctx, '#FFFFFF', [[37, 27, 6, 4, -0.2], [76, 25, 6, 4, 0.2]]); } },
  ear: { type: 'round', r: 12, rim: '#2A1E1E', inner: '#FFF0E0' },
  body: { belly: 'front', bellyCol: '#FFFFFF', marks: (ctx, c) => blades(ctx, c.dark, TIGER_BODY) },
  arm: { marks: (ctx, c) => blades(ctx, c.dark, [[0, 14, 14, 3.2, 0.1], [0, 22, 12, 3, 0]]) }, leg: { marks: (ctx, c) => blades(ctx, c.dark, [[2, 10, 14, 3.2, 0.05], [2, 18, 12, 3, -0.05]]) },
  tail: { type: 'ringed', line: 'long', ring: '#2A1E1E', on: 6, off: 10, tip: '#2A1E1E' },
});
animal('white_tiger', 'White Tiger', 'legendary', '#5B8CFF', {
  c: { fur: '#F4F3F1', furL: '#FFFFFF', cream: '#FFFFFF', dark: '#34313C', nose: '#F08BA0', inner: '#F7D9DE', out: '#6E7180' },
  head: { shape: 'fluffy', muzzle: 'cheeks', nose: 'small', noseScale: 1.3, whiskers: 'rgba(80,80,100,0.5)', marks: (ctx, c) => blades(ctx, c.dark, TIGER_HEAD) },
  ear: { type: 'round', r: 12, rim: '#34313C', inner: '#F7D9DE' },
  body: { belly: 'front', bellyCol: '#FFFFFF', marks: (ctx, c) => blades(ctx, c.dark, TIGER_BODY) },
  arm: { marks: (ctx, c) => blades(ctx, c.dark, [[0, 14, 14, 3.2, 0.1], [0, 22, 12, 3, 0]]) }, leg: { marks: (ctx, c) => blades(ctx, c.dark, [[2, 10, 14, 3.2, 0.05], [2, 18, 12, 3, -0.05]]) },
  tail: { type: 'ringed', line: 'long', ring: '#34313C', on: 6, off: 10, tip: '#34313C' },
});
animal('cheetah', 'Cheetah', 'rare', '#E2443F', {
  c: { fur: '#F3C46E', furL: '#FFE0A0', cream: '#FFF8EA', dark: '#2A2220', nose: '#2A2220', inner: '#FFF3DA' },
  head: {
    shape: 'round', muzzle: 'puffs', nose: 'tri',
    marks: (ctx, c) => { dots(ctx, c.dark, [[30, 18, 2.6], [44, 12, 2.4], [62, 9, 2.6], [80, 15, 2.4], [20, 30, 2.4], [90, 30, 2.4], [12, 44, 2.2], [96, 44, 2.2], [52, 21, 2], [70, 22, 2], [16, 62, 2], [98, 60, 2]]); strokeCurve(ctx, [[45, 55], [46, 63], [51, 71]], c.dark, 3.2); strokeCurve(ctx, [[81, 55], [83, 63], [80, 71]], c.dark, 3.2); },
  },
  ear: { type: 'round', r: 10, inner: '#FFF3DA', rim: '#2A2220' },
  body: { belly: 'front', marks: (ctx, c) => dots(ctx, c.dark, [[10, 24, 2.6], [18, 34, 2.6], [8, 40, 2.4], [24, 48, 2.4], [14, 52, 2.2], [48, 44, 2.2], [50, 30, 2]]) },
  arm: { marks: (ctx) => dots(ctx, '#2A2220', [[9, 16, 2], [15, 22, 2]]) }, leg: { marks: (ctx) => dots(ctx, '#2A2220', [[11, 12, 2], [16, 20, 2]]) },
  tail: { type: 'ringed', line: 'long', ring: '#2A2220', on: 5, off: 9, tip: '#FFFFFF', tipR: 7, marks: (ctx, c, cl) => dots(ctx, c.dark, [[cl[1][0], cl[1][1] - 3, 2.4], [cl[2][0] + 2, cl[2][1] + 2, 2.4]]) },
});
animal('leopard', 'Leopard', 'rare', '#7A5AE0', {
  c: { fur: '#EDB252', furL: '#FFD584', cream: '#FFF5E0', dark: '#3A2618', mid: '#C9822E', nose: '#E9798C', inner: '#FFF0D8' },
  head: { shape: 'fluffy', muzzle: 'puffs', nose: 'small', noseScale: 1.3, whiskers: true, marks: (ctx, c) => { rosettes(ctx, c.dark, c.mid, [[24, 24, 5], [86, 24, 5], [12, 44, 4.5], [98, 42, 4.5]]); dots(ctx, c.dark, [[46, 12, 2.4], [58, 8, 2.4], [70, 12, 2.4], [52, 20, 2], [64, 20, 2]]); } },
  ear: { type: 'round', r: 11, rim: '#3A2618', inner: '#FFF0D8' },
  body: { belly: 'front', marks: (ctx, c) => rosettes(ctx, c.dark, c.mid, [[12, 26, 5], [10, 44, 5], [26, 50, 4], [50, 36, 4]]) },
  arm: { marks: (ctx) => dots(ctx, '#3A2618', [[9, 16, 2.2], [15, 23, 2.2]]) }, leg: { marks: (ctx) => dots(ctx, '#3A2618', [[11, 12, 2.2], [16, 20, 2.2]]) },
  tail: { type: 'plume', line: 'long', tip: '#3A2618', tipR: 9, marks: (ctx, c, cl) => rosettes(ctx, c.dark, c.mid, [[cl[1][0], cl[1][1], 4.5], [cl[3][0], cl[3][1], 4.5], [cl[5][0], cl[5][1], 4]]) },
});
animal('snow_leopard', 'Snow Leopard', 'legendary', '#3DB6F0', {
  c: { fur: '#DFE3EA', furL: '#F8FAFC', cream: '#FFFFFF', dark: '#4E5562', mid: '#BCC3CF', nose: '#E89AAA', inner: '#F4F6FA', out: '#5A6274' },
  head: { shape: 'fluffy', muzzle: 'puffs', nose: 'small', noseScale: 1.3, whiskers: 'rgba(80,90,110,0.45)', marks: (ctx, c) => { rosettes(ctx, c.dark, c.mid, [[24, 24, 5], [86, 24, 5], [12, 44, 4.5], [98, 42, 4.5]]); dots(ctx, c.dark, [[46, 12, 2.4], [58, 8, 2.4], [70, 12, 2.4], [52, 20, 2], [64, 20, 2]]); } },
  ear: { type: 'round', r: 10, rim: '#4E5562', inner: '#F4F6FA' },
  body: { belly: 'front', bellyCol: '#FFFFFF', marks: (ctx, c) => rosettes(ctx, c.dark, c.mid, [[12, 26, 5], [10, 44, 5], [26, 50, 4], [50, 36, 4]]) },
  arm: { marks: (ctx) => dots(ctx, '#4E5562', [[9, 16, 2.2], [15, 23, 2.2]]) }, leg: { marks: (ctx) => dots(ctx, '#4E5562', [[11, 12, 2.2], [16, 20, 2.2]]) },
  tail: {
    type: 'plume', line: [[[86, 78], [70, 85], [50, 85], [32, 77], [21, 61], [20, 43], [28, 28], [41, 21]], [8, 11, 12.5, 13, 13, 12.5, 11.5, 9]],
    tip: '#4E5562', tipR: 11, marks: (ctx, c, cl) => rosettes(ctx, c.dark, c.mid, [[cl[2][0], cl[2][1], 5], [cl[4][0], cl[4][1], 5], [cl[5][0] + 2, cl[5][1] - 4, 4.5]]),
  },
});
animal('polar_bear', 'Polar Bear', 'rare', '#2F9BD8', {
  c: { fur: '#F4F7FB', furL: '#FFFFFF', cream: '#FFFFFF', nose: '#24262E', inner: '#D9E1EC', out: '#7183A0' },
  head: { shape: 'chubby', muzzle: 'patch', nose: 'button' },
  ear: { type: 'round', r: 10.5 },
  body: { belly: 'front', bellyCol: '#FFFFFF' },
  arm: { paw: '#E2E8F2' }, leg: { foot: '#E2E8F2' },
  tail: { type: 'stub', r: 7 },
});
animal('koala', 'Koala', 'epic', '#FF8A3A', {
  c: { fur: '#A3A8B4', furL: '#CDD1DA', cream: '#E9EBF0', nose: '#3A3440', inner: '#FFFFFF' },
  head: { shape: 'chubby', muzzle: 'patch', nose: 'koala', noseOff: [1, -2] },
  ear: { type: 'koala' },
  body: { belly: 'front', bellyCol: '#EEF0F4' },
  arm: { paw: '#878D9A' }, leg: { foot: '#878D9A' },
});
animal('raccoon', 'Raccoon', 'common', '#FFB42E', {
  c: { fur: '#8F8D9A', furL: '#B9B7C4', cream: '#F4F2F6', dark: '#2E2B33', nose: '#22202A', inner: '#F4F2F6', limb: '#3A3740' },
  head: {
    shape: 'fluffy', muzzle: 'patch',
    under: (ctx, c) => { ctx.fillStyle = c.dark; smoothPoly(ctx, [[-4, 46], [12, 38], [30, 35], [46, 39], [57, 45], [66, 39], [82, 34], [102, 39], [106, 51], [92, 60], [74, 62], [57, 58], [36, 62], [12, 60]]); ctx.fill(); },
    marks: (ctx, c) => { dots(ctx, c.cream, [[35, 27, 9, 4.6, -0.15], [77, 25, 9, 4.6, 0.15]]); blades(ctx, c.dark, [[57, 2, 26, 3.6, 1.57]]); },
  },
  ear: { type: 'pointy', scale: 0.92, col: '#6E6C78', inner: '#F4F2F6' },
  body: { belly: 'front', bellyCol: '#C9C7D2' },
  tail: { type: 'ringed', line: 'fluffy', ring: '#3A3740', tip: '#2E2B33', tipR: 12 },
});
animal('otter', 'Otter', 'common', '#2EB5A5', {
  c: { fur: '#76533F', furL: '#A07A62', cream: '#F2E4D0', nose: '#2A1A14', inner: '#5A3C2C' },
  head: { shape: 'round', muzzle: 'cheeks', nose: 'button', noseScale: 1.05, whiskers: 'rgba(255,255,255,0.8)' },
  ear: { type: 'round', r: 8, inner: '#6E4428' },
  body: { belly: 'front' },
  arm: { paw: '#5A3C2C' }, leg: { type: 'flipper', col: '#664632' },
  tail: { type: 'plume', line: 'otter' },
});
animal('beaver', 'Beaver', 'common', '#3D9BE0', {
  c: { fur: '#9C6238', furL: '#C2885A', cream: '#E7C9A4', nose: '#2A1A14', inner: '#7A4826' },
  head: { shape: 'chubby', muzzle: 'patch', nose: 'button', whiskers: true, top: (ctx) => teeth(ctx, 2, 64) },
  ear: { type: 'round', r: 8, inner: '#7A4826' },
  body: { belly: 'front', bellyCol: '#C99A6E' },
  arm: { paw: '#7A4826' }, leg: { type: 'webbed', col: '#5A4A50', leg: '#9C6238' },
  tail: { type: 'paddle', col: '#5A4A50' },
});
animal('squirrel', 'Squirrel', 'common', '#5BD14A', {
  c: { fur: '#D9763A', furL: '#F49C5E', cream: '#FFF1DE', nose: '#3A2418', inner: '#F7C7A0' },
  head: { shape: 'round', muzzle: 'mask', nose: 'small', noseScale: 1.3 },
  ear: { type: 'tuft', inner: '#F7C7A0' },
  body: { belly: 'front' },
  tail: { type: 'squirrel', edge: '#FFE0C0' },
});
animal('chipmunk', 'Chipmunk', 'common', '#E2443F', {
  c: { fur: '#C98C55', furL: '#E8AE78', cream: '#FFF1DC', dark: '#5A3A24', nose: '#3A2418', inner: '#F0C8A0' },
  head: { shape: 'chubby', muzzle: 'puffs', nose: 'small', noseScale: 1.2, whiskers: true, marks: (ctx, c) => { blades(ctx, c.cream, [[58, 33, 62, 5, Math.PI + 0.06]]); blades(ctx, c.dark, [[58, 44, 62, 5, Math.PI - 0.05], [57, -2, 28, 4, 1.57]]); } },
  ear: { type: 'round', r: 9 },
  body: { belly: 'front', marks: (ctx, c) => { blades(ctx, c.dark, [[16, 2, 50, 3.6, 1.62], [6, 6, 44, 3.2, 1.75]]); blades(ctx, c.cream, [[11, 4, 46, 2.6, 1.68]]); } },
  tail: { type: 'plume', col: '#9A6238', wk: 0.7, tip: '#5A3A24', tipR: 14 },
});
animal('hamster', 'Hamster', 'common', '#3DB6F0', {
  c: { fur: '#F2B866', furL: '#FFD594', cream: '#FFFFFF', nose: '#F28C9E', inner: '#FFB9C2', limb: '#FFF4EA' },
  head: { pts: [[47, 12], [72, 13], [88, 24], [96, 38], [103, 52], [102, 68], [90, 80], [66, 86], [40, 86], [14, 80], [0, 68], [-3, 52], [4, 36], [12, 24], [26, 14]], muzzle: 'cheeks', nose: 'small', noseScale: 1.2, whiskers: true },
  ear: { type: 'round', r: 8.5, inner: '#FFB9C2' },
  body: { shape: 'plump', belly: 'full', bellyCol: '#FFFFFF' },
  arm: { col: '#FFF4EA', paw: '#FFC6CE' }, leg: { col: '#FFF4EA', foot: '#FFC6CE' },
  tail: { type: 'stub', r: 5 },
});
animal('mouse', 'Mouse', 'common', '#FFC83A', {
  c: { fur: '#A9A7B8', furL: '#CDCBDA', cream: '#F2F1F6', nose: '#FF8EA4', inner: '#FFB5C4' },
  head: { shape: 'round', muzzle: 'puffs', nose: 'small', noseScale: 1.3, whiskers: true },
  ear: { type: 'mouse' },
  body: { belly: 'front' },
  arm: { paw: '#FFC2CF' }, leg: { foot: '#FFC2CF' },
  tail: { type: 'plume', line: 'thin', col: '#FFB3C4', wk: 0.75 },
});
animal('lop_bunny', 'Lop Bunny', 'rare', '#B48AFF', {
  c: { fur: '#FBF3E6', furL: '#FFFFFF', cream: '#FFFFFF', nose: '#F48EA2', inner: '#FFC9D2', patch: '#DDA46A', out: '#8A7460' },
  head: {
    shape: 'chubby', muzzle: 'puffs', nose: 'small', noseScale: 1.2, whiskers: 'rgba(138,116,96,0.5)',
    back: (ctx, c) => floppyFar(ctx, c.patch, 18, 4), marks: (ctx, c) => dots(ctx, c.patch, [[28, 30, 17, 14, 0.4]]), front: (ctx, c) => floppyNear(ctx, c.patch, 20, 5),
  },
  body: { belly: 'front', bellyCol: '#FFFFFF', marks: (ctx, c) => dots(ctx, c.patch, [[8, 28, 12, 14]]) },
  arm: { paw: '#FFFFFF' }, leg: { type: 'big' },
  tail: { type: 'cotton' },
});
animal('hedgehog', 'Hedgehog', 'common', '#E2443F', {
  c: { fur: '#F1D3A6', furL: '#FFEBCB', cream: '#FFF4E0', nose: '#2A1A16', inner: '#E6B88C', spine: '#7A5236' },
  head: {
    shape: 'round', nose: 'button', noseScale: 0.85,
    marks: (ctx, c) => {
      const z = [[86, -4], [80, 10], [72, 2], [66, 15], [58, 4], [52, 18], [44, 8], [40, 24], [32, 14], [28, 30], [20, 22], [18, 38], [10, 32], [10, 48], [2, 44], [2, 60], [-12, 62], [-12, -12], [90, -12]];
      ctx.beginPath(); z.forEach(([x, y], i) => i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)); ctx.closePath();
      ctx.fillStyle = lin(ctx, 0, -10, 0, 60, [[0, shade(c.spine, 0.15)], [1, shade(c.spine, -0.1)]]); ctx.fill();
      ctx.strokeStyle = outlineOf(c.spine); ctx.lineWidth = 2.6; ctx.lineJoin = 'round'; ctx.beginPath(); z.slice(0, 16).forEach(([x, y], i) => i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)); ctx.stroke();
      ctx.strokeStyle = rgba('#F7DDB8', 0.6); ctx.lineWidth = 1.8; for (let i = 1; i < 15; i += 2) { const [x, y] = z[i]; ctx.beginPath(); ctx.moveTo(x - 8, y - 12); ctx.lineTo(x - 2, y - 3); ctx.stroke(); }
    },
    back: (ctx, c) => { const p = spikyArc(ctx, 50, 50, 60, 42, Math.PI * 0.5, Math.PI * 1.98, 14); shape(ctx, p, c.spine, { box: [-10, -10, 110, 100], lw: 3.6, hl: 0.25 }, () => { ctx.strokeStyle = rgba('#F7DDB8', 0.55); ctx.lineWidth = 2; for (let i = 0; i < 14; i++) { const a = Math.PI * 0.5 + (i + 0.5) / 14 * Math.PI * 1.48; ctx.beginPath(); ctx.moveTo(50 + Math.cos(a) * 46, 50 + Math.sin(a) * 46); ctx.lineTo(50 + Math.cos(a) * 56, 50 + Math.sin(a) * 56); ctx.stroke(); } }); },
  },
  ear: { type: 'round', r: 7, inner: '#E6B88C' },
  body: { belly: 'front', back: (ctx, c) => { const p = spikyArc(ctx, 30, 32, 37, 24, Math.PI * 0.42, Math.PI * 1.62, 9); shape(ctx, p, c.spine, { box: [-10, -6, 50, 70], lw: 3.6, hl: 0.25 }); } },
  arm: { paw: '#E6C090' }, leg: { foot: '#E6C090' },
});
animal('skunk', 'Skunk', 'common', '#FF7AC0', {
  c: { fur: '#33303D', furL: '#55506A', cream: '#FFFFFF', muzzle: '#A9A4BA', nose: '#1E1C24', inner: '#F2A3B8' },
  head: { shape: 'round', muzzle: 'patch', nose: 'button', marks: (ctx) => { ctx.fillStyle = '#FFFFFF'; smoothPoly(ctx, [[50, 2], [64, 2], [62, 28], [59, 50], [55, 50], [52, 28]]); ctx.fill(); } },
  ear: { type: 'round', r: 8, inner: '#F2A3B8' },
  body: { marks: (ctx) => blades(ctx, '#FFFFFF', [[14, -2, 52, 6, 1.75]]) },
  tail: { type: 'squirrel', line: 'skunk', stripe: '#FFFFFF', stripeW: 13 },
});
animal('badger', 'Badger', 'common', '#E8A12F', {
  c: { fur: '#FFFFFF', furL: '#FFFFFF', body: '#8E8C98', bodyL: '#B2B0BC', cream: '#FFFFFF', dark: '#25232B', nose: '#1E1C24', limb: '#2E2C36', inner: '#FFFFFF', out: '#4A4856', belly: '#5E5C68' },
  head: { shape: 'round', nose: 'button', marks: (ctx, c) => blades(ctx, c.dark, [[53, 62, 66, 13, -2.06], [62, 62, 66, 13, -1.3]]) },
  ear: { type: 'round', r: 8, col: '#2E2C36', inner: '#FFFFFF' },
  body: { belly: 'under', marks: (ctx) => { ctx.strokeStyle = 'rgba(255,255,255,0.35)'; ctx.lineWidth = 1.4; for (let i = 0; i < 9; i++) { const x = 8 + i * 5; ctx.beginPath(); ctx.moveTo(x, 14 + (i % 3) * 4); ctx.lineTo(x - 3, 22 + (i % 3) * 4); ctx.stroke(); } } },
  tail: { type: 'stub', col: '#8E8C98', r: 7 },
});
// ---------------------------------------------------------------- batch 3: hoofed, primates, reptiles, birds, dinos
function patches(ctx, col, list, seed = 3) { ctx.fillStyle = col; list.forEach(([x, y, r, k], i) => { smoothPoly(ctx, blobPts(x, y, r, r * (k || 0.85), 6, 0.45, seed + i * 7)); ctx.fill(); }); }
function woolBody(ctx, col) {
  cloud(ctx, [[16, 20, 12], [30, 12, 12], [44, 16, 12], [53, 29, 11], [51, 43, 11], [39, 52, 11], [23, 52, 11], [10, 42, 11], [7, 28, 11], [30, 33, 19]], col, { lw: 4, hl: 0.35 }, () => {
    ctx.strokeStyle = rgba(outlineOf(col), 0.22); ctx.lineWidth = 1.6;
    for (const [x, y] of [[22, 30], [38, 26], [30, 42], [44, 40], [16, 40]]) { ctx.beginPath(); ctx.arc(x, y, 5, 3.6, 5.8); ctx.stroke(); }
  });
}
function pointyTail(ctx, col, len = 1) { shape(ctx, tube([[86, 74], [76, 78], [66, 80]].map(([x, y]) => [86 + (x - 86) * len, y]), [7, 5, 1.5], 1), col, { lw: 3.4 }); }
animal('deer', 'Deer', 'common', '#E2443F', {
  c: { fur: '#C98B52', furL: '#E8AE78', cream: '#FFF3E2', nose: '#2A1A16', inner: '#F7D6B8', antler: '#EAD4A6', hoof: '#4A3428' },
  head: { shape: 'round', muzzle: 'patch', nose: 'button', back: (ctx, c) => sideEars(ctx, c.fur, c.inner, { s: 1.05 }) },
  ear: { type: 'antler' },
  body: { belly: 'front', marks: (ctx) => dots(ctx, '#FFF6EA', [[10, 22, 3], [18, 31, 2.6], [8, 37, 2.6], [20, 43, 2.4], [12, 49, 2.2], [26, 22, 2.2]]) },
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'custom', draw: (ctx, c) => shape(ctx, [[88, 72], [80, 64], [76, 54], [82, 50], [90, 60]], c.fur, { lw: 3.4 }, () => { ctx.fillStyle = '#FFFFFF'; ellipse(ctx, 86, 64, 4, 9, -0.4); ctx.fill(); }) },
});
animal('moose', 'Moose', 'epic', '#3D9BE0', {
  c: { fur: '#7A5236', furL: '#9E7252', cream: '#C9A07A', muzzle: '#A57A56', nose: '#2A1A14', inner: '#C9A07A', antler: '#E8CD9A', hoof: '#2E2420' },
  head: { blushOver: true,
    shape: 'long', nose: 'none', back: (ctx, c) => sideEars(ctx, c.fur, c.inner, { rotL: 0.1, rotR: -0.1 }),
    front: (ctx, c) => { shape(ctx, [[38, 64], [50, 55], [72, 52], [94, 55], [107, 63], [109, 74], [100, 82], [78, 85], [56, 85], [42, 80]], c.muzzle, { lw: 3.6, hl: 0.4 }); nostrils(ctx, '#5A3A26', [[94, 64], [104, 67]]); },
  },
  ear: { type: 'moose' },
  body: { belly: 'front', bellyCol: '#A07454' },
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'stub', r: 6 },
});
animal('sheep', 'Sheep', 'common', '#FF7AC0', {
  c: { fur: '#F0D9C6', furL: '#FFF0E4', cream: '#FFF6EE', wool: '#FBF8F2', nose: '#8A5A5A', inner: '#F2B8B8', limb: '#6E5E68', hoof: '#3E343C' },
  head: {
    shape: 'oval', nose: 'small', noseScale: 1.3,
    back: (ctx, c) => { cloud(ctx, [[20, 18, 15], [38, 8, 15], [60, 6, 15], [80, 14, 14], [10, 36, 14], [6, 54, 12], [92, 30, 11]], c.wool, { lw: 4 }); sideEars(ctx, c.fur, c.inner, { lx: 8, ly: 44, rx: 96, ry: 42, rotL: 0.05, rotR: -0.05 }); },
    top: (ctx, c) => cloud(ctx, [[28, 16, 11], [42, 9, 12], [57, 8, 12], [71, 12, 11], [18, 26, 9], [82, 20, 8]], c.wool, { lw: 3.6 }),
  },
  body: { draw: (ctx, c) => woolBody(ctx, c.wool) },
  arm: { type: 'hoof', col: '#6E5E68' }, leg: { type: 'hoof', col: '#6E5E68' },
  tail: { type: 'wool' },
});
animal('goat', 'Goat', 'common', '#3DB6F0', {
  c: { fur: '#EFE8DC', furL: '#FFFFFF', cream: '#FFFFFF', muzzle: '#E8D8CC', horn: '#A8957A', hoof: '#5A4A40', inner: '#E8C2B8', nose: '#8A6A60', beard: '#D8CCB8', out: '#7A6E62' },
  head: { blushOver: true,
    shape: 'long', nose: 'none', back: (ctx, c) => sideEars(ctx, c.fur, c.inner, { rotL: -0.35, rotR: 0.35, len: 4, ly: 38, ry: 36 }),
    front: (ctx, c) => { shape(ctx, [[56, 76], [70, 76], [69, 88], [64, 97], [59, 88]], c.beard, { lw: 3.2 }); bigMuzzle(ctx, c.muzzle, { k: 0.9, nostrilCol: c.nose }); },
  },
  ear: { type: 'goathorn' },
  body: { marks: (ctx) => dots(ctx, '#D9C4A8', [[10, 26, 10, 12]]) },
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'custom', draw: (ctx, c) => shape(ctx, [[88, 72], [82, 62], [80, 52], [86, 54], [90, 64]], c.fur, { lw: 3.4 }) },
});
const PONY_MANE = ['#4E2E1E', '#6A4028', '#43281A'];
animal('pony', 'Pony', 'common', '#3D9BE0', {
  c: { fur: '#B8733F', furL: '#D9965E', cream: '#FFFFFF', muzzle: '#E8C09A', nose: '#7A4A30', inner: '#7A4A30', hoof: '#3A2A24' },
  head: { blushOver: true,
    shape: 'long', nose: 'none', back: (ctx) => maneBack(ctx, PONY_MANE),
    marks: (ctx) => { ctx.fillStyle = '#FFFFFF'; smoothPoly(ctx, [[55, 22], [60, 22], [62, 40], [64, 56], [54, 56], [55, 40]]); ctx.fill(); },
    front: (ctx, c) => bigMuzzle(ctx, c.muzzle, { nostrilCol: '#7A4A30' }),
  },
  ear: { type: 'horse', inner: '#8A5A38' },
  body: {},
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'hair', cols: ['#4E2E1E', '#6A4028'] },
});
AN_SPECIES[AN_SPECIES.length - 1].head.top = (ctx) => forelock(ctx, PONY_MANE);
const ZEBRA_HEAD = [[-3, 20, 30, 5, 0.25], [-3, 32, 34, 5, 0.1], [-3, 44, 30, 5, -0.05], [-3, 56, 22, 4.5, -0.2], [103, 22, 22, 5, 2.95], [103, 34, 20, 5, 3.1], [103, 46, 14, 4.5, 3.25], [50, -4, 24, 4.5, 1.75], [62, -4, 22, 4.5, 1.45]];
animal('zebra', 'Zebra', 'rare', '#E2443F', {
  c: { fur: '#FBFBFB', furL: '#FFFFFF', dark: '#25232A', cream: '#FFFFFF', muzzle: '#8A8494', nose: '#2A2830', inner: '#E4E4EA', hoof: '#2A2830', out: '#3A3844' },
  head: { blushOver: true,
    shape: 'long', nose: 'none',
    back: (ctx, c) => { const cl = [[52, 6], [36, 0], [20, 6], [7, 22], [0, 42], [0, 64]]; shape(ctx, tube(cl, [6, 9, 10, 10, 9, 6], 0.8), '#FFFFFF', { lw: 3.6, outline: c.out }, () => bands(ctx, cl, c.dark, 6, 6, 0, 40)); },
    marks: (ctx, c) => blades(ctx, c.dark, ZEBRA_HEAD),
    front: (ctx, c) => bigMuzzle(ctx, c.muzzle, { nostrilCol: '#2A2830' }),
  },
  ear: { type: 'horse', tip: '#25232A', inner: '#E4E4EA' },
  body: { marks: (ctx, c) => blades(ctx, c.dark, [[-2, 18, 30, 5, 0.3], [-2, 30, 34, 5.5, 0.1], [-2, 42, 30, 5, -0.1], [-2, 52, 22, 4.5, -0.3], [60, 30, 16, 4, 3.0], [60, 42, 14, 4, 3.2]]) },
  arm: { type: 'hoof', marks: (ctx) => blades(ctx, '#25232A', [[0, 12, 16, 3.4, 0.1], [0, 20, 14, 3.2, 0]]) }, leg: { type: 'hoof', marks: (ctx) => blades(ctx, '#25232A', [[2, 10, 16, 3.4, 0.05], [2, 18, 14, 3.2, -0.05]]) },
  tail: { type: 'tuft', tuft: '#25232A', marks: (ctx, c, cl) => bands(ctx, cl, c.dark, 4, 5) },
});
animal('giraffe', 'Giraffe', 'rare', '#2EB5A5', {
  c: { fur: '#F7C95A', furL: '#FFE08F', cream: '#FFF3D0', patch: '#C0702E', muzzle: '#FBE6B4', nose: '#8A5A30', inner: '#E9A850', dark: '#6E3E1E', hoof: '#5A3A24' },
  head: { blushOver: true,
    shape: 'long', nose: 'none', back: (ctx, c) => { sideEars(ctx, c.fur, c.inner, { s: 0.85, ly: 34, ry: 30 }); shape(ctx, tube([[30, 10], [16, 18], [6, 34], [2, 54], [4, 72]], [4, 5, 5, 5, 3], 0.6), '#B8682A', { lw: 3.2 }); },
    marks: (ctx, c) => patches(ctx, c.patch, [[20, 26, 7], [8, 46, 6], [88, 26, 6], [58, 8, 5], [32, 14, 4]]),
    front: (ctx, c) => bigMuzzle(ctx, c.muzzle, { nostrilCol: '#8A5A30' }),
  },
  ear: { type: 'ossicone' },
  body: { marks: (ctx, c) => patches(ctx, c.patch, [[12, 24, 7], [10, 42, 7], [26, 52, 6], [48, 40, 6], [28, 36, 4]]) },
  arm: { type: 'hoof', marks: (ctx, c) => patches(ctx, c.patch, [[12, 16, 4]]) }, leg: { type: 'hoof', marks: (ctx, c) => patches(ctx, c.patch, [[13, 12, 4]]) },
  tail: { type: 'tuft', tuft: '#6E3E1E' },
});
animal('hippo', 'Hippo', 'rare', '#5BD14A', {
  c: { fur: '#A595BE', furL: '#C7BADC', cream: '#E2C4DA', muzzle: '#C6B2DA', nose: '#6A5A84', inner: '#F2A6BE' },
  head: { blushOver: true,
    shape: 'chubby', nose: 'none',
    front: (ctx, c) => { shape(ctx, [[24, 66], [36, 54], [60, 50], [86, 50], [104, 57], [110, 69], [102, 80], [78, 85], [50, 85], [30, 80]], c.muzzle, { lw: 3.6, hl: 0.4 }); nostrils(ctx, '#6A5A84', [[92, 57], [103, 61]]); },
  },
  ear: { type: 'round', r: 7, inner: '#F2A6BE' },
  body: { shape: 'plump', belly: 'front', bellyCol: '#E2C4DA' },
  tail: { type: 'stub', r: 5 },
});
animal('rhino', 'Rhino', 'rare', '#FF8A3A', {
  c: { fur: '#9DA3AE', furL: '#C2C7D0', cream: '#C9CDD5', muzzle: '#B2B7C1', horn: '#EFE4CF', inner: '#D9C0C8', hoof: '#5A5E68' },
  head: { blushOver: true,
    shape: 'long', nose: 'none',
    front: (ctx, c) => {
      bigMuzzle(ctx, c.muzzle, { nostrilCol: '#5A5E68' });
      shape(ctx, tube([[80, 40], [83, 32], [83, 24]], [5, 3.5, 1.2], 1), c.horn, { lw: 3.2, hl: 0.5 });
      shape(ctx, tube([[90, 58], [94, 44], [95, 30], [92, 16]], [9, 7, 4.5, 1.2], 1), c.horn, { lw: 3.4, hl: 0.55 });
    },
  },
  ear: { type: 'horse', scale: 0.8, inner: '#D9C0C8' },
  body: { marks: (ctx, c) => { ctx.strokeStyle = rgba(outlineOf(c.fur), 0.4); ctx.lineWidth = 2; ctx.beginPath(); ctx.moveTo(4, 30); ctx.quadraticCurveTo(16, 34, 18, 46); ctx.moveTo(46, 22); ctx.quadraticCurveTo(52, 30, 50, 40); ctx.stroke(); } },
  arm: { type: 'hoof' }, leg: { type: 'hoof' },
  tail: { type: 'tuft', tuft: '#5A5E68' },
});
animal('monkey', 'Monkey', 'common', '#FFC83A', {
  c: { fur: '#8E5A38', furL: '#B47C54', cream: '#F4CBA2', face: '#F4CBA2', nose: '#6A3E28', inner: '#F4CBA2' },
  head: {
    shape: 'round', nose: 'dots', noseOff: [2, 0],
    back: (ctx, c) => { for (const [x, y, r] of [[2, 48, 13], [100, 44, 11]]) shape(ctx, () => circle(ctx, x, y, r), c.fur, { box: [x - r, y - r, r * 2, r * 2], lw: 3.6 }, () => { ctx.fillStyle = c.face; circle(ctx, x + (x < 50 ? -1 : 1), y + 1, r * 0.6); ctx.fill(); }); },
    marks: (ctx, c) => { ctx.fillStyle = lin(ctx, 0, 30, 0, 84, [[0, shade(c.face, 0.1)], [1, shade(c.face, -0.06)]]); ellipse(ctx, 43, 46, 15.5, 16); ctx.fill(); ellipse(ctx, 72, 45, 16, 16.5); ctx.fill(); ellipse(ctx, 60, 66, 24, 17); ctx.fill(); },
    top: (ctx, c) => shape(ctx, [[40, 14], [44, 2], [50, 10], [56, -2], [60, 10], [68, 4], [66, 16]], c.fur, { lw: 3.2 }),
  },
  body: { belly: 'front', bellyCol: '#E8B88E' },
  arm: { paw: '#F4CBA2' }, leg: { foot: '#F4CBA2' },
  tail: { type: 'plume', line: 'monkey' },
});
animal('gorilla', 'Gorilla', 'epic', '#FFB42E', {
  c: { fur: '#3F3B48', furL: '#5E5869', face: '#A39BAE', cream: '#A39BAE', nose: '#2E2A36', inner: '#8E8698', silver: '#B4B1C0' },
  head: { blushOver: true,
    pts: [[50, 1], [70, 5], [86, 19], [95, 40], [96, 60], [86, 75], [62, 83], [38, 83], [17, 76], [5, 62], [3, 42], [11, 21], [30, 7]], nose: 'none',
    back: (ctx, c) => { for (const [x, y, r] of [[4, 50, 9], [98, 46, 8]]) shape(ctx, () => circle(ctx, x, y, r), c.fur, { box: [x - r, y - r, r * 2, r * 2], lw: 3.6 }, () => { ctx.fillStyle = c.face; circle(ctx, x, y + 1, r * 0.55); ctx.fill(); }); },
    marks: (ctx, c) => { ctx.fillStyle = lin(ctx, 0, 28, 0, 86, [[0, shade(c.face, 0.08)], [1, shade(c.face, -0.1)]]); smoothPoly(ctx, [[24, 40], [34, 30], [50, 33], [57, 36], [64, 32], [82, 29], [94, 38], [96, 56], [88, 74], [64, 84], [40, 84], [22, 74], [18, 56]]); ctx.fill(); ctx.fillStyle = rgba(c.fur, 0.55); smoothPoly(ctx, [[22, 36], [34, 27], [50, 31], [57, 34], [64, 30], [84, 26], [96, 34], [86, 33], [64, 35], [57, 39], [50, 36], [34, 33]]); ctx.fill(); },
    front: (ctx, c) => { flat(ctx, () => ellipse(ctx, 59, 57, 9.5, 5.5), shade(c.face, -0.35), null); ctx.fillStyle = '#2A2632'; ellipse(ctx, 55, 58, 2.6, 2.2); ctx.fill(); ellipse(ctx, 63, 58, 2.6, 2.2); ctx.fill(); },
  },
  body: { marks: (ctx, c) => { ctx.fillStyle = lin(ctx, 0, 10, 0, 50, [[0, rgba(c.silver, 0.9)], [1, rgba(c.silver, 0)]]); ellipse(ctx, 12, 26, 18, 26); ctx.fill(); ctx.fillStyle = rgba(c.face, 0.6); ellipse(ctx, 40, 40, 12, 14); ctx.fill(); } },
  arm: { type: 'big', paw: '#6E6878' }, leg: { foot: '#6E6878' },
});
animal('sloth', 'Sloth', 'epic', '#5BD14A', {
  c: { fur: '#B09878', furL: '#D2BC9C', cream: '#F3E6CC', face: '#F3E6CC', dark: '#5A4434', nose: '#3A2A22' },
  head: {
    shape: 'round', nose: 'button', noseScale: 0.85,
    marks: (ctx, c) => { ctx.fillStyle = lin(ctx, 0, 22, 0, 84, [[0, shade(c.face, 0.1)], [1, shade(c.face, -0.05)]]); ellipse(ctx, 58, 55, 38, 29); ctx.fill(); blades(ctx, c.dark, [[45, 44, 28, 9, 2.75], [70, 44, 26, 9, 0.38]]); },
    top: (ctx, c) => shape(ctx, [[22, 18], [30, 6], [36, 14], [44, 2], [50, 12], [58, 0], [64, 12], [72, 4], [76, 16], [66, 22], [50, 24], [34, 24]], c.fur, { lw: 3.2, light: c.furL }),
  },
  body: { belly: 'front', bellyCol: '#C8B090' },
  arm: { type: 'claw' }, leg: { foot: '#8A7458' },
  tail: { type: 'stub', r: 6 },
});
animal('kangaroo', 'Kangaroo', 'rare', '#2EB5A5', {
  c: { fur: '#C98D5A', furL: '#E6AE7E', cream: '#F6E2C8', nose: '#3A2418', inner: '#F2C8A8' },
  head: { shape: 'round', muzzle: 'patch', nose: 'button', noseScale: 0.9 },
  ear: { type: 'horse', scale: 1.22, inner: '#F2C8A8' },
  body: { belly: 'front', marks: (ctx) => { ctx.strokeStyle = 'rgba(140,90,50,0.6)'; ctx.lineWidth = 2; ctx.beginPath(); ctx.moveTo(28, 40); ctx.quadraticCurveTo(39, 47, 51, 40); ctx.stroke(); } },
  arm: { paw: '#9A6438' }, leg: { type: 'big', foot: '#9A6438' },
  tail: { type: 'plume', line: 'kangaroo' },
});
animal('turtle', 'Turtle', 'common', '#FF8A3A', {
  c: { fur: '#8ACB62', furL: '#B5E68E', cream: '#F2E3A6', shell: '#4E9A44', rim: '#E6C77A', nose: '#3E6A2E', dark: '#6AAE4C' },
  head: { shape: 'round', nose: 'dots', noseOff: [2, -2], marks: (ctx, c) => dots(ctx, c.dark, [[30, 16, 4], [50, 10, 3.5], [70, 14, 3], [16, 34, 3]]) },
  body: {
    belly: 'front', bellyCol: '#F2E3A6',
    front: (ctx, c) => {
      const sh = [[32, 3], [14, 5], [0, 15], [-9, 32], [-7, 49], [5, 59], [22, 60], [30, 46], [33, 26]];
      shape(ctx, sh, c.rim, { lw: 4, hl: 0.4 });
      shape(ctx, [[28, 8], [14, 10], [3, 19], [-3, 33], [-1, 46], [8, 54], [20, 54], [26, 42], [29, 25]], c.shell, { lw: 2.6, hl: 0.4 }, () => {
        ctx.strokeStyle = rgba(c.rim, 0.85); ctx.lineWidth = 2;
        ctx.beginPath(); ctx.moveTo(14, 12); ctx.lineTo(12, 24); ctx.lineTo(2, 30); ctx.moveTo(12, 24); ctx.lineTo(22, 30); ctx.lineTo(22, 42); ctx.lineTo(10, 46); ctx.lineTo(2, 40); ctx.moveTo(22, 42); ctx.lineTo(18, 54); ctx.moveTo(22, 30); ctx.lineTo(28, 26); ctx.stroke();
      });
    },
  },
  tail: { type: 'custom', draw: (ctx, c) => pointyTail(ctx, c.fur) },
});
animal('crocodile', 'Crocodile', 'rare', '#FFB42E', {
  c: { fur: '#5DAA4A', furL: '#8ED06C', cream: '#E9F0A8', dark: '#3D7A32', nose: '#2E5A24' },
  head: {
    shape: 'croc', nose: 'none',
    back: (ctx, c) => { for (const [x, y] of [[40, 18], [70, 15]]) shape(ctx, () => ellipse(ctx, x, y, 12, 9), c.fur, { box: [x - 12, y - 9, 24, 18], lw: 3.6, light: c.furL }); },
    marks: (ctx, c) => { ctx.fillStyle = c.cream; smoothPoly(ctx, [[60, 68], [80, 64], [104, 62], [126, 59], [146, 54], [146, 90], [50, 90]]); ctx.fill(); dots(ctx, c.dark, [[24, 30, 3.5], [14, 46, 3], [90, 36, 2.5], [104, 40, 2.5], [118, 42, 2.2]]); },
    front: (ctx, c) => {
      for (const x of [86, 98, 110, 122]) flat(ctx, () => smoothPoly(ctx, [[x - 3.5, 62 - (x - 86) * 0.12], [x + 3.5, 62 - (x - 86) * 0.12], [x, 69 - (x - 86) * 0.12]]), '#FFFFFF', '#4A5A3A', 1.4);
      strokeCurve(ctx, [[75, 64], [100, 61.5], [124, 58.5], [138, 54]], outlineOf(c.fur), 2.6);
      ctx.fillStyle = outlineOf(c.fur); ellipse(ctx, 132, 42, 2.2, 1.6); ctx.fill(); ellipse(ctx, 139, 44, 2.2, 1.6); ctx.fill();
    },
  },
  body: { belly: 'front', back: (ctx, c) => { for (const [x, y] of [[12, 8], [4, 20], [0, 34], [2, 48]]) shape(ctx, () => ellipse(ctx, x, y, 7, 5, 0.5), c.dark, { box: [x - 7, y - 5, 14, 10], lw: 3 }); } },
  arm: { claws: true }, leg: { type: 'dino' },
  tail: { type: 'reptile', spikes: '#3D7A32', belly: '#E9F0A8' },
});
animal('chameleon', 'Chameleon', 'epic', '#FF5AA0', {
  c: { fur: '#6FD34E', furL: '#A5F07E', cream: '#E8FFB8', stripe: '#FFD23A', dark: '#3E9A34', nose: '#2E6A24' },
  head: {
    shape: 'round', nose: 'dots', noseOff: [4, -1],
    back: (ctx, c) => shape(ctx, [[34, 18], [22, 4], [22, -12], [34, -20], [48, -14], [56, 2], [58, 14]], c.fur, { lw: 3.8, light: c.furL }, () => { ctx.strokeStyle = rgba(c.dark, 0.6); ctx.lineWidth = 2; ctx.beginPath(); ctx.moveTo(26, -8); ctx.quadraticCurveTo(40, -10, 52, 4); ctx.stroke(); }),
    marks: (ctx, c) => { blades(ctx, c.stripe, [[0, 70, 70, 6, -0.12]]); dots(ctx, c.dark, [[20, 28, 3], [88, 26, 2.6], [16, 50, 2.6]]); },
    front: (ctx, c) => { for (const [x, y, r] of [[43, 46, 15], [72, 46, 16]]) shape(ctx, () => circle(ctx, x, y, r), c.dark, { box: [x - r, y - r, r * 2, r * 2], lw: 3, hl: 0.4 }, () => { ctx.strokeStyle = rgba(c.furL, 0.6); ctx.lineWidth = 1.6; ctx.beginPath(); ctx.arc(x, y, r - 3, 0, Math.PI * 2); ctx.stroke(); }); },
  },
  body: { belly: 'front', bellyCol: '#E8FFB8', marks: (ctx, c) => blades(ctx, c.stripe, [[-2, 44, 40, 5, -0.25]]) },
  arm: { type: 'mitten' }, leg: { foot: '#5ABB3E' },
  tail: { type: 'spiral', stripe: '#3E9A34' },
});
animal('axolotl', 'Axolotl', 'legendary', '#3DB6F0', {
  c: { fur: '#FFB5CB', furL: '#FFDCE7', cream: '#FFE6EE', gill: '#F7457F', dark: '#F08AAE', nose: '#E0708F' },
  head: {
    shape: 'wide', nose: 'none', blushCol: '#FF4F86', blushA: 0.5,
    back: (ctx, c) => {
      for (const [x, y, side] of [[10, 44, -1], [94, 40, 1]]) for (const [a, len] of [[-0.62, 25], [0, 30], [0.55, 24]]) {
        ctx.save(); ctx.translate(x, y); ctx.scale(side, 1); ctx.rotate(1.12 + a);
        const cl = [[0, 0], [0, -len * 0.4], [1, -len * 0.75], [0, -len]], fr = [];
        for (let i = 1; i <= 5; i++) { const yy = -len * (0.2 + i * 0.15); fr.push([-5, yy, 4], [5, yy + 2, 4]); }
        union(ctx, [poly(ctx, tube(cl, [3, 4.5, 4.5, 3.2], 0.8)), ...fr.map(([px, py, r]) => circ(ctx, px, py, r))], c.gill, { box: [-10, -len - 4, 20, len + 4], lw: 3, hl: 0.4 });
        ctx.restore();
      }
    },
    marks: (ctx, c) => dots(ctx, c.dark, [[30, 28, 2.5], [44, 24, 2], [76, 26, 2.2], [88, 34, 2], [18, 40, 2]]),
  },
  body: { shape: 'plump', belly: 'front', bellyCol: '#FFE6EE', marks: (ctx, c) => dots(ctx, c.dark, [[10, 24, 2.4], [16, 36, 2], [8, 44, 2]]) },
  arm: { paw: '#FFC7D7' },
  tail: { type: 'fin', fin: '#FFD9E4' },
});
animal('owl', 'Owl', 'rare', '#3D7BE0', {
  c: { fur: '#9C6E48', furL: '#C29268', disc: '#F3DFC4', beak: '#F2B33A', dark: '#5A3A24', cream: '#F1DCBE', foot: '#F2B33A' },
  head: {
    shape: 'oval', nose: 'none',
    marks: (ctx, c) => { ctx.fillStyle = c.disc; smoothPoly(ctx, [[24, 34], [34, 28], [50, 30], [57, 36], [64, 29], [80, 26], [94, 34], [96, 52], [88, 66], [70, 72], [57, 68], [44, 72], [26, 66], [20, 50]]); ctx.fill(); ctx.strokeStyle = rgba(c.dark, 0.7); ctx.lineWidth = 2.6; ctx.stroke(); },
    front: (ctx, c) => shape(ctx, [[52, 51], [63, 50], [62, 59], [58, 67], [54, 59]], c.beak, { lw: 2.8, hl: 0.5 }),
  },
  ear: { type: 'tufts' },
  body: { shape: 'plump', belly: 'full', bellyCol: '#F1DCBE', marks: (ctx, c) => { ctx.strokeStyle = rgba(c.dark, 0.55); ctx.lineWidth = 2; for (const [x, y] of [[34, 30], [46, 32], [40, 40], [52, 42], [34, 48], [46, 50]]) { ctx.beginPath(); ctx.moveTo(x - 3, y - 2); ctx.lineTo(x, y + 1); ctx.lineTo(x + 3, y - 2); ctx.stroke(); } } },
  arm: { type: 'wing', tip: '#6E4A30' },
  leg: { type: 'bird', thigh: '#F1DCBE' },
  tail: { type: 'feathers', fs: [[-2.6, 18], [-2.9, 20], [-3.2, 16]] },
});
animal('chick', 'Chick', 'common', '#5BD14A', {
  c: { fur: '#FFD84A', furL: '#FFEC8E', cream: '#FFF3B0', beak: '#FF9A2E', foot: '#FF9A2E', shell: '#FFFFFF' },
  head: {
    shape: 'oval', nose: 'none', back: (ctx, c) => { for (const [cl, ws] of [[[[52, 12], [52, 0], [56, -8]], [4.5, 3.5, 1.5]], [[[46, 12], [42, 2], [38, -4]], [4, 3, 1.2]], [[[58, 12], [62, 4], [68, 0]], [4, 3, 1.2]]]) shape(ctx, tube(cl, ws, 0.8), c.fur, { lw: 3.2, hl: 0.4 }); },
    front: (ctx, c) => beak(ctx, c.beak, { s: 0.85 }),
  },
  body: {
    shape: 'plump',
    front: (ctx, c) => {
      const z = [[0, 34], [6, 27], [12, 34], [19, 26], [26, 34], [33, 26], [40, 34], [47, 26], [54, 34], [61, 28], [62, 44], [53, 57], [31, 60], [9, 57], [0, 46]];
      const p = () => { ctx.beginPath(); z.forEach(([x, y], i) => i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)); ctx.closePath(); };
      shape(ctx, p, c.shell, { box: [0, 26, 62, 34], lw: 3.4, hl: 0.5, outline: '#8A8478' }, () => dots(ctx, '#E8E0CC', [[14, 44, 2.2], [40, 48, 2], [28, 40, 1.6]]));
    },
  },
  arm: { type: 'wing', col: '#FFCC30' }, leg: { type: 'bird' },
  tail: { type: 'feathers', fs: [[-2.6, 14], [-2.9, 16]] },
});
animal('parrot', 'Parrot', 'rare', '#5BD14A', {
  c: { fur: '#E8363E', furL: '#FF6A66', cream: '#FFFFFF', beak: '#F3E6CE', beakL: '#3A3540', wing: '#2E7BE0', foot: '#8A8A96' },
  head: {
    shape: 'oval', nose: 'none',
    back: (ctx, c) => { for (const [cl, ws] of [[[[48, 14], [46, 0], [52, -10]], [5, 4, 1.5]], [[[40, 14], [34, 4], [28, 0]], [4.5, 3.5, 1.2]]]) shape(ctx, tube(cl, ws, 0.8), c.fur, { lw: 3.2, hl: 0.4 }); },
    front: (ctx, c) => {
      shape(ctx, [[55, 63], [72, 63], [77, 70], [67, 77], [57, 72]], c.beakL, { lw: 2.8, hl: 0.3 });
      shape(ctx, [[47, 57], [57, 51], [72, 50], [85, 55], [93, 66], [92, 79], [86, 87], [81, 83], [81, 74], [74, 67], [58, 65], [48, 63]], c.beak, { lw: 3.2, hl: 0.55, outline: '#4A4036' });
    },
  },
  body: { shape: 'plump' },
  arm: { type: 'wing', col: '#2E7BE0', band: '#FFD23A' },
  leg: { type: 'bird', col: '#8A8A96' },
  tail: { type: 'feathers', cols: ['#E8363E', '#2E7BE0', '#E8363E'], fs: [[-2.15, 32], [-2.4, 38], [-2.65, 32]], w: 7.5 },
});
animal('toucan', 'Toucan', 'epic', '#5BD14A', {
  c: { fur: '#2A2733', furL: '#4A4556', cream: '#FFF3B0', ring: '#5FD0F5', foot: '#6E8AC8' },
  head: {
    shape: 'oval', nose: 'none',
    marks: (ctx, c) => { ctx.fillStyle = c.cream; ellipse(ctx, 62, 70, 36, 22); ctx.fill(); ctx.fillStyle = c.ring; circle(ctx, 43, 46, 14.5); ctx.fill(); circle(ctx, 72, 46, 15.5); ctx.fill(); },
    front: (ctx) => {
      const p = [[58, 52], [76, 44], [100, 43], [121, 47], [135, 55], [137, 63], [126, 66], [104, 68], [80, 72], [63, 70], [56, 62]];
      shape(ctx, p, '#FF9A2E', { lw: 3.4, hl: 0.55, light: '#FFD84A' }, () => { ctx.fillStyle = '#E8363E'; ellipse(ctx, 138, 58, 12, 16); ctx.fill(); ctx.fillStyle = 'rgba(255,230,90,0.8)'; ellipse(ctx, 88, 49, 18, 4, -0.05); ctx.fill(); });
      strokeCurve(ctx, [[60, 62], [90, 62], [118, 60], [136, 60]], '#5A2A10', 2);
    },
  },
  body: { shape: 'plump', belly: 'full', bellyCol: '#FFF3B0', marks: (ctx) => { ctx.fillStyle = '#E8363E'; ellipse(ctx, 40, 60, 16, 6); ctx.fill(); } },
  arm: { type: 'wing', col: '#2A2733' },
  leg: { type: 'bird', col: '#6E8AC8' },
  tail: { type: 'feathers', fs: [[-2.5, 22], [-2.8, 24]] },
});
animal('flamingo', 'Flamingo', 'epic', '#2EB5A5', {
  c: { fur: '#FF90B4', furL: '#FFC0D4', cream: '#FFD6E4', beak: '#FFF0F4', wing: '#FF7AA6', foot: '#FF7AA6' },
  head: {
    shape: 'oval', nose: 'none',
    back: (ctx, c) => shape(ctx, tube([[50, 12], [50, 2], [56, -6]], [4.5, 3.5, 1.5], 0.8), c.fur, { lw: 3.2, hl: 0.4 }),
    front: (ctx, c) => shape(ctx, [[48, 52], [62, 48], [78, 49], [90, 55], [97, 65], [97, 78], [92, 88], [86, 86], [85, 74], [79, 66], [64, 64], [50, 62]], c.beak, { lw: 3.2, hl: 0.5 }, () => { ctx.fillStyle = '#2E2A30'; ctx.beginPath(); ctx.moveTo(78, 74); ctx.lineTo(110, 62); ctx.lineTo(110, 100); ctx.lineTo(78, 100); ctx.closePath(); ctx.fill(); ctx.fillStyle = '#FF9AB8'; ctx.fillRect(40, 40, 18, 30); }),
  },
  body: { shape: 'plump' },
  arm: { type: 'wing', col: '#FF7AA6', tip: '#2E2A30' },
  leg: { type: 'bird', col: '#FF7AA6' },
  tail: { type: 'feathers', cols: ['#FF7AA6', '#FF90B4', '#FF7AA6'], fs: [[-2.4, 22], [-2.7, 25], [-3.0, 20]] },
});
animal('seal', 'Seal', 'common', '#E2443F', {
  c: { fur: '#9AAEC4', furL: '#C6D4E4', cream: '#E4ECF4', dark: '#6E829C', nose: '#2A2E3A' },
  head: { shape: 'round', muzzle: 'puffs', nose: 'button', noseScale: 0.9, whiskers: 'rgba(40,50,70,0.5)', marks: (ctx, c) => dots(ctx, c.dark, [[24, 24, 3], [40, 14, 2.5], [86, 22, 2.6], [12, 44, 2.4], [94, 42, 2.2]]) },
  body: { shape: 'plump', belly: 'front', bellyCol: '#DCE6F0', marks: (ctx, c) => dots(ctx, c.dark, [[10, 20, 3], [8, 36, 2.6], [18, 46, 2.4], [22, 28, 2]]) },
  arm: { type: 'flipper' }, leg: { type: 'flipper' },
  tail: { type: 'flippers' },
});
animal('trex', 'T-Rex', 'legendary', '#FFB42E', {
  c: { fur: '#62B556', furL: '#94D87E', cream: '#E6F2A6', dark: '#3E8A3A', nose: '#2E5A28' },
  head: {
    shape: 'dino', nose: 'none',
    marks: (ctx, c) => { ctx.fillStyle = c.cream; smoothPoly(ctx, [[50, 72], [74, 66], [100, 64], [124, 58], [134, 54], [134, 90], [40, 90]]); ctx.fill(); blades(ctx, c.dark, [[2, 26, 26, 5, 0.3], [0, 40, 24, 5, 0.1], [20, 6, 24, 5, 0.9]]); },
    front: (ctx, c) => {
      for (const x of [86, 97, 108, 118]) flat(ctx, () => smoothPoly(ctx, [[x - 3.5, 66.5 - (x - 86) * 0.22], [x + 3.5, 66.5 - (x - 86) * 0.22], [x, 72.5 - (x - 86) * 0.22]]), '#FFFFFF', '#4A5A3A', 1.4);
      strokeCurve(ctx, [[75, 65], [98, 63.5], [118, 59], [128, 53]], outlineOf(c.fur), 2.6);
      ctx.fillStyle = outlineOf(c.fur); ellipse(ctx, 118, 36, 2.4, 1.6, 0.3); ctx.fill();
    },
  },
  body: { belly: 'front', marks: (ctx, c) => blades(ctx, c.dark, [[-2, 22, 18, 4.5, 0.25], [-2, 34, 18, 4.5, 0.05], [-2, 46, 14, 4, -0.15]]) },
  arm: { type: 'tiny' },
  leg: { type: 'dino', marks: (ctx, c) => blades(ctx, c.dark, [[2, 8, 12, 3, 0.1]]) },
  tail: { type: 'reptile', line: 'big', belly: '#E6F2A6', stripes: '#3E8A3A' },
});
animal('triceratops', 'Triceratops', 'epic', '#2EB5A5', {
  c: { fur: '#F2A848', furL: '#FFC97A', frill: '#E46A4A', horn: '#FFF1D6', cream: '#FFE6B0', dark: '#C9782E', nose: '#8A4A1E' },
  head: {
    shape: 'round', nose: 'dots', noseOff: [6, -2],
    back: (ctx, c) => {
      const cs = [[40, 40, 44]];
      for (let i = 0; i < 11; i++) { const a = Math.PI * 0.62 + i / 10 * Math.PI * 1.22; cs.push([40 + Math.cos(a) * 50, 40 + Math.sin(a) * 50, 10]); }
      cloud(ctx, cs, c.frill, { lw: 4, hl: 0.3 }, () => { ctx.strokeStyle = rgba('#FFD0A0', 0.8); ctx.lineWidth = 4; ctx.beginPath(); ctx.arc(40, 40, 46, Math.PI * 0.62, Math.PI * 1.84); ctx.stroke(); dots(ctx, '#FFD36E', [[-2, 26, 4], [14, 2, 4], [40, -6, 4], [66, 0, 4], [-6, 52, 3.5]]); });
    },
    marks: (ctx, c) => dots(ctx, c.dark, [[24, 24, 3], [36, 14, 2.4], [16, 40, 2.4]]),
    front: (ctx, c) => { shape(ctx, [[66, 62], [84, 54], [100, 56], [104, 64], [92, 70], [72, 70]], c.cream, { lw: 3.2, hl: 0.4 }); shape(ctx, tube([[90, 54], [94, 44], [97, 34]], [5.5, 4, 1.2], 1), c.horn, { lw: 3.2, hl: 0.5 }); },
  },
  ear: { type: 'trihorn' },
  body: { belly: 'front', marks: (ctx, c) => dots(ctx, c.dark, [[10, 22, 3.5], [6, 36, 3], [16, 46, 2.6]]) },
  arm: { claws: true }, leg: { type: 'dino' },
  tail: { type: 'reptile', belly: '#FFE6B0', marks: (ctx, c, cl) => dots(ctx, c.dark, [[cl[1][0], cl[1][1] - 4, 3], [cl[2][0], cl[2][1] - 4, 2.6], [cl[3][0], cl[3][1] - 3, 2.2]]) },
});
animal('bat', 'Bat', 'rare', '#FFB42E', {
  c: { fur: '#6A5A86', furL: '#9886B0', cream: '#B8A8D0', inner: '#F2A6C0', wing: '#4A3E66', nose: '#E58AAA' },
  head: { shape: 'round', muzzle: 'puffs', nose: 'small', noseScale: 1.3, top: (ctx) => { for (const x of [61, 69]) flat(ctx, () => smoothPoly(ctx, [[x - 2.4, 63.5], [x + 2.4, 63.5], [x, 69]]), '#FFFFFF', '#4A3E66', 1.3); } },
  ear: { type: 'bat' },
  body: { belly: 'front', bellyCol: '#9A8AB8' },
  arm: { type: 'batwing' },
  leg: { col: '#4A3E66' },
});
animal('lemur', 'Lemur', 'rare', '#FF8A3A', {
  c: { fur: '#A3A2AD', furL: '#C8C7D0', cream: '#FAFAFA', face: '#FAFAFA', dark: '#2A2830', nose: '#2A2830', inner: '#FAFAFA' },
  head: {
    shape: 'fluffy', nose: 'tri',
    marks: (ctx, c) => { ctx.fillStyle = c.face; smoothPoly(ctx, [[14, 50], [24, 30], [40, 24], [57, 30], [74, 22], [92, 28], [100, 48], [96, 66], [80, 80], [58, 84], [36, 82], [18, 72]]); ctx.fill(); ctx.fillStyle = c.dark; smoothPoly(ctx, [[30, 40], [44, 32], [54, 44], [50, 58], [38, 60], [28, 52]]); ctx.fill(); smoothPoly(ctx, [[62, 42], [74, 31], [88, 38], [86, 54], [72, 60], [62, 54]]); ctx.fill(); soft(ctx, 57, 57, 10, c.dark, 0.9); },
  },
  ear: { type: 'pointy', scale: 0.82, col: '#E8E8EE', inner: '#FFFFFF' },
  body: { belly: 'front', bellyCol: '#F2F2F6' },
  arm: { paw: '#3A3840' }, leg: { foot: '#3A3840' },
  tail: { type: 'ringed', line: [[[86, 78], [72, 84], [56, 82], [44, 70], [40, 52], [44, 34], [54, 20], [58, 6], [52, -6]], [6, 7, 7.5, 7.5, 7.5, 7, 6.5, 6, 5]], col: '#F4F4F8', ring: '#2A2830', on: 7, off: 7, tip: '#2A2830', tipR: 7 },
});
// ---- END SPECIES ----

// =====================================================================================================
// EXPORTS
// =====================================================================================================
/** Catalogue for the game: id (Android resource safe), display name, rarity, default scarf colour. */
const AN_RARITY = ['common', 'rare', 'epic', 'legendary'];
const ANIMALS = AN_SPECIES.map((s, i) => ({ id: s.id, name: s.name, rarity: s.rarity, scarf: s.scarf, i }))
  .sort((a, b) => AN_RARITY.indexOf(a.rarity) - AN_RARITY.indexOf(b.rarity) || a.i - b.i)
  .map(({ id, name, rarity, scarf }) => ({ id, name, rarity, scarf }));
const _anCache = {};
/** The 6 rig sprites of one animal: an_<id>_head|ear|body|arm|leg|tail (same pivots as Rufi's parts). */
function animalParts(id) {
  if (_anCache[id]) return _anCache[id];
  const sp = AN_SPECIES.find(s => s.id === id);
  if (!sp) throw new Error('unknown animal ' + id);
  return (_anCache[id] = [anHead(sp), anEar(sp), anBody(sp), anArm(sp), anLeg(sp), anTail(sp)]);
}
function animalSprites() { const out = []; for (const sp of AN_SPECIES) out.push(...animalParts(sp.id)); return out; }
/** Draw an animal with the Rufi rig (feet at origin, y up). */
function drawAnimal(ctx, S, id, pose = {}, opts = {}) {
  const sp = AN_SPECIES.find(s => s.id === id);
  drawRufi(ctx, S, null, pose, Object.assign({ prefix: `an_${id}_`, hat: null, scarf: sp ? sp.scarf : undefined }, opts));
}
/** Store/menu preview: same framing as the skin_* previews (220x240, feet at (118,226), scale 1.25), scaled down only if a big animal would be clipped. */
function animalPortrait(S, id, name, W = 220, H = 240, fx = 118, fy = 226, scale = 1.25, pose) {
  const p = Object.assign({ eye: 'open', mouth: 'smile', armA: -0.3 }, pose || {});
  const m = document.createElement('canvas'); m.width = 900; m.height = 900; const mx = m.getContext('2d');
  mx.translate(450, 800); mx.scale(scale, scale); drawAnimal(mx, S, id, p);
  const d = mx.getImageData(0, 0, 900, 900).data; let x0 = 900, y0 = 900, x1 = 0;
  for (let y = 0; y < 900; y++) for (let x = 0; x < 900; x++) if (d[(y * 900 + x) * 4 + 3] > 8) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; }
  const L = x0 - 450, Rr = x1 - 450, T = 800 - y0; // extents at `scale`
  let k = 1, cx = fx;
  if (T > fy - 4) k = Math.min(k, (fy - 4) / T);
  if ((Rr - L) * k > W - 8) k = Math.min(k, (W - 8) / (Rr - L));
  if (cx + L * k < 4) cx = 4 - L * k;
  if (cx + Rr * k > W - 4) cx = W - 4 - Rr * k;
  return spriteSS(name, W, H, (ctx) => { ctx.translate(cx, fy); ctx.scale(scale * k, scale * k); drawAnimal(ctx, S, id, p); });
}
function animalPreviews() {
  const S = {}; heroShared().forEach(s => S[s.name] = s);
  return AN_SPECIES.map(sp => { animalParts(sp.id).forEach(s => S[s.name] = s); return animalPortrait(S, sp.id, 'animal_' + sp.id); });
}
