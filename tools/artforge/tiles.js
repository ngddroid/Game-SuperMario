// Realm tilesets: terrain (16 auto-tile masks), top lips, blocks, platforms, decor props, background features.
'use strict';

const REALMS = {
  meadow:    { lip: 'grass',    top: '#6CCB3C', topD: '#3E9A2A', body: '#B8763E', speck: ['#9C6232', '#CC8A4E', '#7A4A22', '#D9A066'], strata: null, stone: '#B9B4C6', brick: '#6FD6F2', accent: '#FFD23A', flowers: ['#FF6B8A', '#FFD23A', '#FFFFFF', '#B07AFF'], leaf: '#5BBF3A', leafD: '#2F8A2A', trunk: '#8A5A34', one: 'plank', rock: '#A9A6B8' },
  forest:    { lip: 'moss',     top: '#4FA83A', topD: '#2C7428', body: '#6E4A2E', speck: ['#5A3A22', '#82583A', '#4A2E1A'], strata: null, stone: '#9A7A52', brick: '#8CF0A8', accent: '#FFB84A', flowers: ['#FFE0F0', '#C8A0FF', '#FFD23A'], leaf: '#3E9A3A', leafD: '#1F5A2A', trunk: '#6B4426', one: 'log', rock: '#8C8A80' },
  caves:     { lip: 'crystal',  top: '#8C6AC8', topD: '#5A3E92', body: '#5E4C86', speck: ['#4C3C72', '#6E5C9A', '#3E2F60'], strata: '#4A3A70', stone: '#7E6AAE', brick: '#5AF2FF', accent: '#5AF2FF', flowers: ['#5AF2FF', '#FF8AE8', '#B8FF6A'], leaf: '#6AD8C8', leafD: '#2A8A8A', trunk: '#5A4A7A', one: 'crystal', rock: '#7A6A9A' },
  desert:    { lip: 'sand',     top: '#F7D58A', topD: '#E0AE5A', body: '#E0A85E', speck: ['#C88E48', '#F0C27A', '#B87A38'], strata: '#C98C46', stone: '#E8C07A', brick: '#FFB84A', accent: '#3DD6C8', flowers: ['#FF6B8A', '#FFD23A', '#FF8A3A'], leaf: '#6AB85A', leafD: '#3A7A3A', trunk: '#9A6A3A', one: 'scaffold', rock: '#C89A62' },
  frost:     { lip: 'snow',     top: '#F6FBFF', topD: '#BFDDF5', body: '#7FB2DE', speck: ['#6A9CCB', '#9CC8EE', '#5A88B8', '#C8E6FF'], strata: null, stone: '#A8CDEB', brick: '#BDEBFF', accent: '#FFFFFF', flowers: ['#FFFFFF', '#9CDCFF', '#E0C8FF'], leaf: '#3E8A7A', leafD: '#1E5A5A', trunk: '#6A5040', one: 'iceshelf', rock: '#8AA8C8' },
  lagoon:    { lip: 'beach',    top: '#F8E3B0', topD: '#E6C484', body: '#E89A80', speck: ['#D88068', '#F4B49A', '#FFFFFF', '#C86A58'], strata: '#D88A70', stone: '#F0A0A8', brick: '#6AF0E0', accent: '#2EC4D8', flowers: ['#FF6B8A', '#FFB84A', '#7AF0E0'], leaf: '#3EBF6A', leafD: '#1E7A4A', trunk: '#A8784A', one: 'driftwood', rock: '#C8A890' },
  candy:     { lip: 'frosting', top: '#F7B4D8', topD: '#E092BC', body: '#F7C98E', speck: ['#FF5A6E', '#5AC8FF', '#FFE45A', '#8AE85A', '#FFFFFF'], strata: '#FFF0E0', stone: '#8A5A3A', brick: '#E8A6D8', accent: '#FFFFFF', flowers: ['#F2789A', '#7ABCE8', '#F2D86A'], leaf: '#F2AAD0', leafD: '#C4689A', trunk: '#FFFFFF', one: 'wafer', rock: '#E8A8C8' },
  volcano:   { lip: 'ember',    top: '#4A3A44', topD: '#2A2028', body: '#3A2E36', speck: ['#2A2028', '#4E404A', '#1E161C'], strata: '#FF6A1E', stone: '#2E2630', brick: '#FF8A3A', accent: '#FF8A2E', flowers: ['#FF8A2E', '#FFD23A', '#FF4A2E'], leaf: '#5A4A50', leafD: '#2A2028', trunk: '#2A2028', one: 'grate', rock: '#4A3E48' },
  grove:     { lip: 'glowmoss', top: '#3FA89A', topD: '#1E6A68', body: '#33305A', speck: ['#262448', '#423E70', '#7CF5D8'], strata: null, stone: '#5A6A8A', brick: '#9A8AFF', accent: '#7CF5D8', flowers: ['#7CF5D8', '#C8A0FF', '#FFE8A0'], leaf: '#2E8A80', leafD: '#164A50', trunk: '#3A2E4A', one: 'mushroom', rock: '#4A4E6A' },
  clockwork: { lip: 'rail',     top: '#D9A441', topD: '#9A6A1E', body: '#7E8A98', speck: ['#6A7684', '#94A0AE'], strata: null, stone: '#9AA6B4', brick: '#FFD23A', accent: '#FFB42E', flowers: ['#FFB42E', '#5AC8FF', '#FF5A6E'], leaf: '#6A8A6A', leafD: '#3A5A3A', trunk: '#5A6470', one: 'girder', rock: '#6E7A88' },
};
const REALM_ORDER = ['meadow', 'forest', 'caves', 'desert', 'frost', 'lagoon', 'candy', 'volcano', 'grove', 'clockwork'];

// ---------------- terrain body ----------------
function bodyTexture(ctx, rs, seed) {
  ctx.fillStyle = rs.body; ctx.fillRect(-20, -20, 168, 168);
  if (rs.lip === 'rail') {
    // steel plates
    ctx.strokeStyle = shade(rs.body, -0.35); ctx.lineWidth = 3;
    for (const v of [0, 64, 128]) { ctx.beginPath(); ctx.moveTo(v, -20); ctx.lineTo(v, 148); ctx.stroke(); ctx.beginPath(); ctx.moveTo(-20, v); ctx.lineTo(148, v); ctx.stroke(); }
    ctx.strokeStyle = rgba('#ffffff', 0.25); ctx.lineWidth = 2;
    for (const v of [2, 66]) { ctx.beginPath(); ctx.moveTo(v, -20); ctx.lineTo(v, 148); ctx.stroke(); ctx.beginPath(); ctx.moveTo(-20, v); ctx.lineTo(148, v); ctx.stroke(); }
    for (const x of [10, 54, 74, 118]) for (const y of [10, 54, 74, 118]) { flat(ctx, () => circle(ctx, x, y, 3.5), shade(rs.body, 0.25), shade(rs.body, -0.4), 1.5); }
    return;
  }
  if (rs.strata) {
    for (let k = 0; k < 3; k++) {
      ctx.strokeStyle = rgba(rs.strata, rs.lip === 'ember' ? 0.75 : 0.45); ctx.lineWidth = rs.lip === 'ember' ? 3 : 6;
      ctx.beginPath();
      for (let x = -4; x <= 132; x += 4) { const y = 26 + k * 40 + Math.sin(x / 128 * Math.PI * 2 * (k + 1) + k) * 5; x === -4 ? ctx.moveTo(x, y) : ctx.lineTo(x, y); }
      ctx.stroke();
    }
    if (rs.lip === 'ember') { ctx.save(); ctx.globalCompositeOperation = 'lighter'; ctx.strokeStyle = 'rgba(255,190,80,0.5)'; ctx.lineWidth = 1.5; for (let k = 0; k < 3; k++) { ctx.beginPath(); for (let x = -4; x <= 132; x += 4) { const y = 26 + k * 40 + Math.sin(x / 128 * Math.PI * 2 * (k + 1) + k) * 5; x === -4 ? ctx.moveTo(x, y) : ctx.lineTo(x, y); } ctx.stroke(); } ctx.restore(); }
  }
  speckleWrap(ctx, 128, 128, rs.lip === 'frosting' ? 26 : 22, rs.speck, 2.5, rs.lip === 'frosting' ? 3.5 : 7, seed, 0.9);
  if (rs.lip === 'frosting') { // sprinkles are little rods
    const r = R(seed + 1); for (let i = 0; i < 18; i++) { const c = r.pick(rs.speck); const x = r.f() * 128, y = r.f() * 128, a = r.f() * 3; for (const ox of [-128, 0, 128]) for (const oy of [-128, 0, 128]) { ctx.save(); ctx.translate(x + ox, y + oy); ctx.rotate(a); ctx.fillStyle = c; rrect(ctx, -6, -2, 12, 4, 2); ctx.fill(); ctx.restore(); } }
  }
  if (rs.lip === 'grass' || rs.lip === 'moss') { // little roots
    const r = R(seed + 7); ctx.strokeStyle = rgba(shade(rs.body, -0.35), 0.5); ctx.lineWidth = 2; ctx.lineCap = 'round';
    for (let i = 0; i < 4; i++) { const x = r.f() * 128, y = r.f() * 128; ctx.beginPath(); ctx.moveTo(x, y); ctx.quadraticCurveTo(x + 8, y + 6, x + 4, y + 14); ctx.stroke(); }
  }
  if (rs.lip === 'glowmoss') { const r = R(seed + 3); ctx.save(); ctx.globalCompositeOperation = 'lighter'; for (let i = 0; i < 6; i++) glow(ctx, r.f() * 128, r.f() * 128, 8, '#7CF5D8', 0.5); ctx.restore(); }
  if (rs.lip === 'snow') { ctx.fillStyle = 'rgba(255,255,255,0.25)'; for (let k = 0; k < 2; k++) { ctx.beginPath(); ctx.moveTo(-10, 40 + k * 60); ctx.lineTo(60, 20 + k * 60); ctx.lineTo(140, 50 + k * 60); ctx.lineTo(140, 56 + k * 60); ctx.lineTo(60, 28 + k * 60); ctx.lineTo(-10, 48 + k * 60); ctx.fill(); } }
}

function terrainBody(rs, key, mask) {
  const T = mask & 1, Rr = mask & 2, B = mask & 4, L = mask & 8;
  const s = sprite(`${key}_t${mask}`, 128, 128, (ctx) => {
    const x0 = L ? 3 : -12, x1 = Rr ? 125 : 140, y0 = T ? 3 : -12, y1 = B ? 125 : 140;
    const rr = 30;
    const radii = [T && L ? rr : 0, T && Rr ? rr : 0, B && Rr ? rr : 0, B && L ? rr : 0];
    const path = () => rrect(ctx, x0, y0, x1 - x0, y1 - y0, radii);
    ctx.save(); path(); ctx.clip();
    bodyTexture(ctx, rs, 1234 + REALM_ORDER.indexOf(key));
    // edge shading toward open sides (bottom darker, sides darker, top slightly lit)
    const dk = rgba(outlineOf(rs.body), 0.5);
    if (B) { ctx.fillStyle = lin(ctx, 0, 84, 0, 128, [[0, 'rgba(0,0,0,0)'], [1, dk]]); ctx.fillRect(-10, 70, 150, 70); }
    if (L) { ctx.fillStyle = lin(ctx, 0, 0, 30, 0, [[0, rgba(outlineOf(rs.body), 0.38)], [1, 'rgba(0,0,0,0)']]); ctx.fillRect(-10, -10, 44, 150); }
    if (Rr) { ctx.fillStyle = lin(ctx, 98, 0, 128, 0, [[0, 'rgba(0,0,0,0)'], [1, rgba(outlineOf(rs.body), 0.45)]]); ctx.fillRect(94, -10, 44, 150); }
    if (T) { ctx.fillStyle = lin(ctx, 0, 0, 0, 40, [[0, rgba(outlineOf(rs.body), 0.35)], [1, 'rgba(0,0,0,0)']]); ctx.fillRect(-10, -10, 150, 52); }
    ctx.restore();
    path(); ctx.lineWidth = 6; ctx.lineJoin = 'round'; ctx.strokeStyle = outlineOf(rs.body); ctx.stroke();
  });
  s.extrude = true;
  return s;
}

// ---------------- top lips (grass/snow/frosting...) ----------------
// sprite 144x64; tile top line sits at y=22, tile spans x 8..136
function lipSprite(rs, key, variant) {
  const left = variant === 'left' || variant === 'single', right = variant === 'right' || variant === 'single';
  return spriteSS(`${key}_lip_${variant}`, 144, 64, (ctx) => {
    const X0 = left ? 6 : -8, X1 = right ? 138 : 152, TOP = 22;
    const r = R(77 + variant.length);
    const style = rs.lip;
    const thick = { grass: 22, moss: 24, crystal: 18, sand: 20, snow: 28, beach: 18, frosting: 22, ember: 16, glowmoss: 22, rail: 14 }[style];
    // underside edge (wavy / drips)
    const bottom = (x) => {
      if (style === 'frosting') return TOP + thick + Math.max(0, Math.sin(x / 144 * Math.PI * 6 + 1) * 12);
      if (style === 'snow') return TOP + thick - 4 + Math.sin(x / 144 * Math.PI * 4) * 5;
      if (style === 'rail') return TOP + thick;
      return TOP + thick + Math.sin(x / 144 * Math.PI * 8 + 0.7) * 4;
    };
    const topEdge = (x) => {
      if (style === 'snow') return TOP - 8 + Math.sin(x / 144 * Math.PI * 3 + 0.5) * 3;
      if (style === 'sand' || style === 'beach') return TOP - 3 + Math.sin(x / 144 * Math.PI * 2) * 2;
      if (style === 'rail') return TOP - 4;
      return TOP - 4 + Math.sin(x / 144 * Math.PI * 10) * 2;
    };
    const path = () => {
      ctx.beginPath();
      const rr = left ? 14 : 0, rr2 = right ? 14 : 0;
      ctx.moveTo(X0, topEdge(X0) + rr);
      ctx.quadraticCurveTo(X0, topEdge(X0), X0 + rr, topEdge(X0));
      for (let x = X0 + rr; x <= X1 - rr2; x += 4) ctx.lineTo(x, topEdge(x));
      ctx.quadraticCurveTo(X1, topEdge(X1), X1, topEdge(X1) + rr2);
      for (let x = X1; x >= X0; x -= 3) ctx.lineTo(x, bottom(x) - (right && x > X1 - 10 ? (x - (X1 - 10)) * 1.2 : 0) - (left && x < X0 + 10 ? ((X0 + 10) - x) * 1.2 : 0));
      ctx.closePath();
    };
    const top = rs.top, topD = rs.topD;
    path(); ctx.fillStyle = lin(ctx, 0, TOP - 8, 0, TOP + thick + 10, [[0, shade(top, 0.25)], [0.45, top], [1, topD]]); ctx.fill();
    ctx.save(); path(); ctx.clip();
    if (style === 'grass' || style === 'moss' || style === 'glowmoss') {
      ctx.fillStyle = rgba('#ffffff', 0.25); for (let x = X0; x < X1; x += 9) { ellipse(ctx, x + 4, TOP + 2, 5, 2.5); ctx.fill(); }
      ctx.fillStyle = rgba(outlineOf(top), 0.25); for (let x = X0 + 4; x < X1; x += 13) { ellipse(ctx, x, TOP + thick - 4, 6, 3); ctx.fill(); }
    }
    if (style === 'crystal') { ctx.fillStyle = rgba('#ffffff', 0.2); for (let x = X0; x < X1; x += 20) { ctx.beginPath(); ctx.moveTo(x, TOP); ctx.lineTo(x + 10, TOP + 14); ctx.lineTo(x + 20, TOP); ctx.fill(); } }
    if (style === 'sand' || style === 'beach') { ctx.strokeStyle = rgba(topD, 0.6); ctx.lineWidth = 2; for (let k = 0; k < 2; k++) { ctx.beginPath(); for (let x = X0; x < X1; x += 4) { const y = TOP + 6 + k * 7 + Math.sin(x / 18 + k) * 1.6; x === X0 ? ctx.moveTo(x, y) : ctx.lineTo(x, y); } ctx.stroke(); } }
    if (style === 'snow') { ctx.fillStyle = rgba('#ffffff', 0.7); for (let x = X0; x < X1; x += 16) { ellipse(ctx, x + 8, TOP - 4, 8, 3); ctx.fill(); } speckle(ctx, X0, TOP, X1 - X0, thick, 10, ['#ffffff'], 1, 2, 9, 0.9); }
    if (style === 'frosting') { ctx.fillStyle = rgba('#ffffff', 0.45); for (let x = X0; x < X1; x += 18) { ellipse(ctx, x + 6, TOP + 2, 7, 3); ctx.fill(); } const rr3 = R(5); for (let i = 0; i < 14; i++) { ctx.save(); ctx.translate(X0 + rr3.f() * (X1 - X0), TOP + 4 + rr3.f() * 12); ctx.rotate(rr3.f() * 3); ctx.fillStyle = rr3.pick(['#5AC8FF', '#FFE45A', '#8AE85A', '#FFFFFF', '#B07AFF']); rrect(ctx, -4, -1.5, 8, 3, 1.5); ctx.fill(); ctx.restore(); } }
    if (style === 'ember') { ctx.save(); ctx.globalCompositeOperation = 'lighter'; ctx.strokeStyle = 'rgba(255,120,30,0.9)'; ctx.lineWidth = 2.5; for (let x = X0 + 6; x < X1; x += 22) { ctx.beginPath(); ctx.moveTo(x, TOP + 2); ctx.lineTo(x + 6, TOP + 8); ctx.lineTo(x + 2, TOP + 14); ctx.stroke(); } ctx.restore(); }
    if (style === 'glowmoss') { ctx.save(); ctx.globalCompositeOperation = 'lighter'; for (let x = X0 + 8; x < X1; x += 17) glow(ctx, x, TOP + 6 + (x % 3) * 3, 6, '#9CFFE8', 0.8); ctx.restore(); }
    if (style === 'rail') { ctx.fillStyle = rgba('#000000', 0.25); ctx.fillRect(X0, TOP + 6, X1 - X0, 3); for (let x = X0 + 10; x < X1; x += 24) flat(ctx, () => circle(ctx, x, TOP + 3, 3), '#FFE8A0', '#6A4808', 1.5); for (let x = X0; x < X1; x += 24) { ctx.fillStyle = 'rgba(30,30,40,0.35)'; ctx.beginPath(); ctx.moveTo(x, TOP + thick); ctx.lineTo(x + 10, TOP + 10); ctx.lineTo(x + 18, TOP + 10); ctx.lineTo(x + 8, TOP + thick); ctx.fill(); } }
    ctx.restore();
    path(); ctx.lineWidth = 5; ctx.lineJoin = 'round'; ctx.strokeStyle = outlineOf(topD); ctx.stroke();
    // decorations above the line
    if (style === 'grass' || style === 'moss') {
      ctx.lineCap = 'round';
      for (let x = X0 + 4; x < X1 - 2; x += 7) {
        const h = r.range(6, style === 'grass' ? 14 : 10), lean = r.range(-4, 4);
        ctx.strokeStyle = outlineOf(top); ctx.lineWidth = 5; ctx.beginPath(); ctx.moveTo(x, topEdge(x) + 2); ctx.quadraticCurveTo(x + lean * 0.3, topEdge(x) - h * 0.6, x + lean, topEdge(x) - h); ctx.stroke();
        ctx.strokeStyle = shade(top, 0.15); ctx.lineWidth = 2.6; ctx.beginPath(); ctx.moveTo(x, topEdge(x) + 2); ctx.quadraticCurveTo(x + lean * 0.3, topEdge(x) - h * 0.6, x + lean, topEdge(x) - h); ctx.stroke();
      }
      if (style === 'grass') for (let i = 0; i < 2; i++) { const fx = r.range(X0 + 16, X1 - 16), c = r.pick(rs.flowers); for (let k = 0; k < 5; k++) { const a = k / 5 * Math.PI * 2; flat(ctx, () => circle(ctx, fx + Math.cos(a) * 3.5, TOP - 10 + Math.sin(a) * 3.5, 2.8), c, null); } flat(ctx, () => circle(ctx, fx, TOP - 10, 2), '#FFE45A', null); }
      if (style === 'moss') for (let i = 0; i < 2; i++) { const fx = r.range(X0 + 16, X1 - 16); for (const a of [0, 2.1, 4.2]) flat(ctx, () => circle(ctx, fx + Math.cos(a) * 3, TOP - 6 + Math.sin(a) * 3, 3.2), shade(top, 0.25), outlineOf(top), 1.5); }
    }
    if (style === 'crystal') for (let i = 0; i < 3; i++) { const fx = r.range(X0 + 12, X1 - 12), h = r.range(10, 20), c = r.pick(rs.flowers); glow(ctx, fx, TOP - h * 0.5, 12, c, 0.5); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(fx - 5, TOP); ctx.lineTo(fx - 2, TOP - h); ctx.lineTo(fx + 2, TOP - h - 3); ctx.lineTo(fx + 5, TOP); ctx.closePath(); }, c, outlineOf(c), 2); }
    if (style === 'beach') for (let i = 0; i < 2; i++) { const fx = r.range(X0 + 14, X1 - 14); ctx.strokeStyle = '#2E8A4A'; ctx.lineWidth = 3; ctx.lineCap = 'round'; for (const a of [-0.5, 0, 0.5]) { ctx.beginPath(); ctx.moveTo(fx, TOP); ctx.quadraticCurveTo(fx + a * 10, TOP - 8, fx + a * 14, TOP - 14); ctx.stroke(); } }
    if (style === 'glowmoss') for (let x = X0 + 6; x < X1; x += 11) { ctx.strokeStyle = outlineOf(top); ctx.lineWidth = 4; ctx.beginPath(); ctx.moveTo(x, topEdge(x) + 2); ctx.lineTo(x + 1, topEdge(x) - 6); ctx.stroke(); }
    if (style === 'snow' && (left || right)) { // icicles at the ends
      for (const ex of [left ? X0 + 10 : null, right ? X1 - 10 : null]) if (ex !== null) flat(ctx, () => { ctx.beginPath(); ctx.moveTo(ex - 5, bottom(ex) - 2); ctx.lineTo(ex, bottom(ex) + 14); ctx.lineTo(ex + 5, bottom(ex) - 2); ctx.closePath(); }, '#DDF3FF', '#6A9CCB', 2);
    }
  }, [8, 22]);
}

// ---------------- blocks & platforms ----------------
function blockSprites(rs, key) {
  const out = [];
  out.push(spriteSS(`${key}_stone`, 128, 128, (ctx) => {
    const m = rs.stone;
    paint(ctx, () => rrect(ctx, 4, 4, 120, 120, 16), { base: m, box: [4, 4, 120, 120], lw: 5, hl: 0.45, shadeAmt: 0.4 });
    ctx.save(); rrect(ctx, 4, 4, 120, 120, 16); ctx.clip();
    if (key === 'forest' || key === 'lagoon') { ctx.strokeStyle = rgba(outlineOf(m), 0.35); ctx.lineWidth = 2.5; for (let y = 24; y < 124; y += 24) { ctx.beginPath(); ctx.moveTo(4, y); ctx.bezierCurveTo(40, y + 4, 80, y - 4, 124, y + 2); ctx.stroke(); } }
    else if (key === 'clockwork') { for (const [x, y] of [[18, 18], [110, 18], [18, 110], [110, 110]]) flat(ctx, () => circle(ctx, x, y, 6), shade(m, 0.3), outlineOf(m), 2); ctx.strokeStyle = rgba(outlineOf(m), 0.5); ctx.lineWidth = 6; ctx.beginPath(); ctx.moveTo(24, 24); ctx.lineTo(104, 104); ctx.moveTo(104, 24); ctx.lineTo(24, 104); ctx.stroke(); }
    else if (key === 'candy') { ctx.strokeStyle = rgba(outlineOf(m), 0.5); ctx.lineWidth = 4; for (const v of [44, 84]) { ctx.beginPath(); ctx.moveTo(v, 4); ctx.lineTo(v, 124); ctx.stroke(); ctx.beginPath(); ctx.moveTo(4, v); ctx.lineTo(124, v); ctx.stroke(); } ctx.fillStyle = 'rgba(255,255,255,0.15)'; for (const x of [10, 50, 90]) for (const y of [10, 50, 90]) { rrect(ctx, x, y, 28, 10, 5); ctx.fill(); } }
    else { speckle(ctx, 8, 8, 112, 112, 14, [shade(m, -0.15), shade(m, 0.2)], 3, 8, 31 + key.length, 0.8); ctx.strokeStyle = rgba(outlineOf(m), 0.3); ctx.lineWidth = 2.5; ctx.beginPath(); ctx.moveTo(30, 34); ctx.lineTo(46, 46); ctx.lineTo(40, 62); ctx.stroke(); }
    ctx.restore();
    paint(ctx, () => rrect(ctx, 14, 12, 100, 18, 9), { base: shade(m, 0.25), box: [14, 12, 100, 18], noOutline: true, hl: 0.4, shadeAmt: 0 });
  }));
  out.push(spriteSS(`${key}_brick`, 128, 128, (ctx) => {
    const c = rs.brick;
    glow(ctx, 64, 64, 64, c, 0.35);
    const p = () => rrect(ctx, 6, 6, 116, 116, 14);
    ctx.fillStyle = lin(ctx, 6, 6, 122, 122, [[0, shade(c, 0.55)], [0.5, c], [1, shade(c, -0.35)]]); p(); ctx.fill();
    ctx.save(); p(); ctx.clip();
    ctx.fillStyle = 'rgba(255,255,255,0.35)'; ctx.beginPath(); ctx.moveTo(6, 6); ctx.lineTo(64, 6); ctx.lineTo(30, 60); ctx.lineTo(6, 50); ctx.fill();
    ctx.fillStyle = 'rgba(255,255,255,0.18)'; ctx.beginPath(); ctx.moveTo(64, 64); ctx.lineTo(122, 30); ctx.lineTo(122, 90); ctx.fill();
    ctx.fillStyle = rgba(outlineOf(c), 0.18); ctx.beginPath(); ctx.moveTo(6, 122); ctx.lineTo(64, 64); ctx.lineTo(122, 122); ctx.fill();
    ctx.strokeStyle = 'rgba(255,255,255,0.7)'; ctx.lineWidth = 2; ctx.beginPath(); ctx.moveTo(84, 20); ctx.lineTo(74, 40); ctx.lineTo(90, 52); ctx.stroke();
    ctx.restore();
    p(); ctx.lineWidth = 5; ctx.strokeStyle = outlineOf(c); ctx.stroke();
    sparkle(ctx, 30, 28, 9);
  }));
  out.push(spriteSS(`${key}_crumble`, 128, 128, (ctx) => {
    const m = mix(rs.stone, '#C8A878', 0.5);
    const pieces = [[4, 4, 58, 56], [66, 4, 58, 40], [66, 48, 58, 76], [4, 64, 58, 60]];
    for (const [x, y, w, h] of pieces) paint(ctx, () => rrect(ctx, x, y, w, h, 10), { base: m, box: [x, y, w, h], lw: 4, hl: 0.35 });
    ctx.strokeStyle = rgba(outlineOf(m), 0.6); ctx.lineWidth = 2.5; ctx.beginPath(); ctx.moveTo(20, 20); ctx.lineTo(32, 34); ctx.lineTo(26, 48); ctx.moveTo(90, 70); ctx.lineTo(100, 90); ctx.stroke();
  }));
  // one-way platform pieces: left / mid / right, 128x56 (top at y=6)
  for (const part of ['l', 'm', 'r']) out.push(spriteSS(`${key}_one_${part}`, 128, 56, (ctx) => {
    const st = rs.one, L = part === 'l', Rt = part === 'r';
    const x0 = L ? 6 : -8, x1 = Rt ? 122 : 136;
    const col = { plank: '#C88A4A', log: '#8A5A34', crystal: rs.brick, scaffold: '#B8864A', iceshelf: '#BDEBFF', driftwood: '#B89A7A', wafer: '#F2C27A', grate: '#5A5460', mushroom: '#8C6AE0', girder: '#C8503A' }[st];
    const h = st === 'log' ? 34 : st === 'wafer' ? 30 : 26;
    const path = () => rrect(ctx, x0, 6, x1 - x0, h, [L ? 12 : 0, Rt ? 12 : 0, Rt ? 12 : 0, L ? 12 : 0]);
    paint(ctx, path, { base: col, box: [x0, 6, x1 - x0, h], lw: 4.5, hl: 0.45, shadeAmt: 0.3 });
    ctx.save(); path(); ctx.clip();
    if (st === 'plank' || st === 'scaffold' || st === 'driftwood') { ctx.strokeStyle = rgba(outlineOf(col), 0.4); ctx.lineWidth = 2; ctx.beginPath(); ctx.moveTo(-10, 18); ctx.lineTo(140, 18); ctx.stroke(); for (const nx of [20, 108]) flat(ctx, () => circle(ctx, nx, 12, 3), '#E8D8B0', outlineOf(col), 1.5); }
    if (st === 'log') { ctx.strokeStyle = rgba(outlineOf(col), 0.4); ctx.lineWidth = 2; for (let y = 14; y < 38; y += 8) { ctx.beginPath(); ctx.moveTo(-10, y); ctx.bezierCurveTo(40, y + 3, 90, y - 3, 140, y); ctx.stroke(); } ctx.fillStyle = '#5BBF3A'; for (let x = 10; x < 128; x += 34) { ellipse(ctx, x, 8, 9, 4); ctx.fill(); } }
    if (st === 'grate') { ctx.fillStyle = 'rgba(0,0,0,0.45)'; for (let x = -6; x < 136; x += 14) { rrect(ctx, x, 12, 7, 14, 2); ctx.fill(); } ctx.save(); ctx.globalCompositeOperation = 'lighter'; ctx.fillStyle = 'rgba(255,120,30,0.35)'; ctx.fillRect(-10, 22, 150, 10); ctx.restore(); }
    if (st === 'girder') { ctx.strokeStyle = rgba(outlineOf(col), 0.6); ctx.lineWidth = 3; ctx.beginPath(); for (let x = -16; x < 140; x += 24) { ctx.moveTo(x, 30); ctx.lineTo(x + 12, 10); ctx.lineTo(x + 24, 30); } ctx.stroke(); }
    if (st === 'wafer') { ctx.strokeStyle = rgba(outlineOf(col), 0.4); ctx.lineWidth = 2; for (let x = -4; x < 140; x += 12) { ctx.beginPath(); ctx.moveTo(x, 6); ctx.lineTo(x, 40); ctx.stroke(); } ctx.fillStyle = '#FF9AD0'; ctx.fillRect(-10, 6, 150, 8); }
    if (st === 'mushroom') { ctx.fillStyle = 'rgba(255,255,255,0.55)'; for (let x = 12; x < 128; x += 30) { circle(ctx, x, 16, 5); ctx.fill(); } }
    if (st === 'crystal' || st === 'iceshelf') { ctx.fillStyle = 'rgba(255,255,255,0.35)'; ctx.fillRect(-10, 8, 150, 5); }
    ctx.restore();
    if (st === 'iceshelf') for (let x = (L ? 18 : 6); x < (Rt ? 110 : 128); x += 22) flat(ctx, () => { ctx.beginPath(); ctx.moveTo(x - 4, 30); ctx.lineTo(x, 46); ctx.lineTo(x + 4, 30); ctx.closePath(); }, '#DDF3FF', '#6A9CCB', 2);
    if (st === 'mushroom' && part === 'm') { ctx.fillStyle = '#E8E0FF'; rrect(ctx, 56, 32, 16, 22, 4); ctx.fill(); }
  }, [0, 6]));
  return out;
}

function sharedTiles() {
  return [
    (() => { const s = sprite('tile_ice', 128, 128, (ctx) => {
      ctx.fillStyle = lin(ctx, 0, 0, 128, 128, [[0, '#E6F8FF'], [0.5, '#A8DCF8'], [1, '#78B8E8']]); ctx.fillRect(0, 0, 128, 128);
      ctx.fillStyle = 'rgba(255,255,255,0.45)'; ctx.beginPath(); ctx.moveTo(0, 30); ctx.lineTo(70, 0); ctx.lineTo(100, 0); ctx.lineTo(0, 60); ctx.fill();
      ctx.strokeStyle = 'rgba(60,110,170,0.6)'; ctx.lineWidth = 4; ctx.strokeRect(2, 2, 124, 124);
      sparkle(ctx, 96, 30, 10);
    }); s.extrude = true; return s; })(),
    spriteSS('tile_bounce', 128, 128, (ctx) => {
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(6, 124); ctx.lineTo(6, 40); ctx.bezierCurveTo(6, 0, 122, 0, 122, 40); ctx.lineTo(122, 124); ctx.closePath(); }, { base: '#FF6AB8', box: [6, 10, 116, 114], lw: 5, hl: 0.65, gloss: true });
      ctx.fillStyle = 'rgba(255,255,255,0.6)'; circle(ctx, 40, 56, 8); ctx.fill(); circle(ctx, 84, 70, 6); ctx.fill();
    }),
    spriteSS('spike_up', 128, 128, (ctx) => {
      for (let i = 0; i < 3; i++) { const x = 6 + i * 40; paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x, 124); ctx.lineTo(x + 18, 30); ctx.lineTo(x + 36, 124); ctx.closePath(); }, { base: '#C8D2DE', box: [x, 30, 36, 94], lw: 4, hl: 0.65 }); }
      paint(ctx, () => rrect(ctx, 2, 108, 124, 18, 6), { base: '#5A6474', box: [2, 108, 124, 18], lw: 4, hl: 0.3 });
    }),
    spriteSS('spike_down', 128, 128, (ctx) => {
      for (let i = 0; i < 3; i++) { const x = 6 + i * 40; paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x, 4); ctx.lineTo(x + 18, 98); ctx.lineTo(x + 36, 4); ctx.closePath(); }, { base: '#C8D2DE', box: [x, 4, 36, 94], lw: 4, hl: 0.4 }); }
      paint(ctx, () => rrect(ctx, 2, 2, 124, 18, 6), { base: '#5A6474', box: [2, 2, 124, 18], lw: 4, hl: 0.3 });
    }),
    ...[0, 1, 2, 3].map(f => { const s = sprite('conveyor_' + f, 128, 128, (ctx) => {
      ctx.fillStyle = '#4A5260'; ctx.fillRect(0, 0, 128, 128);
      ctx.fillStyle = '#2A303A'; ctx.fillRect(0, 0, 128, 30);
      ctx.fillStyle = '#FFC23A'; for (let x = -32 + f * 8; x < 140; x += 32) { ctx.beginPath(); ctx.moveTo(x, 4); ctx.lineTo(x + 14, 4); ctx.lineTo(x + 24, 15); ctx.lineTo(x + 14, 26); ctx.lineTo(x, 26); ctx.lineTo(x + 10, 15); ctx.closePath(); ctx.fill(); }
      ctx.strokeStyle = '#1A1E26'; ctx.lineWidth = 4; ctx.beginPath(); ctx.moveTo(0, 30); ctx.lineTo(128, 30); ctx.stroke();
      for (const x of [20, 64, 108]) flat(ctx, () => circle(ctx, x, 70, 14), '#8A94A4', '#1A1E26', 3);
    }); s.extrude = true; return s; }),
    sprite('water_top', 128, 32, (ctx) => { ctx.fillStyle = 'rgba(255,255,255,0.9)'; ctx.beginPath(); ctx.moveTo(0, 32); for (let x = 0; x <= 128; x += 4) ctx.lineTo(x, 12 + Math.sin(x / 128 * Math.PI * 4) * 4); ctx.lineTo(128, 32); ctx.closePath(); ctx.fill(); ctx.fillStyle = 'rgba(255,255,255,1)'; ctx.beginPath(); for (let x = 0; x <= 128; x += 4) ctx.lineTo(x, 12 + Math.sin(x / 128 * Math.PI * 4) * 4); for (let x = 128; x >= 0; x -= 4) ctx.lineTo(x, 18 + Math.sin(x / 128 * Math.PI * 4) * 4); ctx.fill(); }),
  ];
}

// ---------------- props ----------------
function canopy(ctx, cx, cy, rx, ry, c, cd, seed) {
  const pts = blobPts(cx, cy, rx, ry, 11, 0.28, seed);
  paint(ctx, () => smoothPoly(ctx, pts), { base: c, dark: cd, box: [cx - rx, cy - ry, rx * 2, ry * 2], lw: 4.5, hl: 0.4, shadeAmt: 0.35 });
  const r = R(seed); ctx.save(); smoothPoly(ctx, pts); ctx.clip();
  for (let i = 0; i < 7; i++) { ctx.fillStyle = rgba(shade(c, 0.22), 0.7); ellipse(ctx, cx + r.range(-rx, rx) * 0.7, cy + r.range(-ry, ry * 0.3) * 0.7, rx * 0.22, ry * 0.15); ctx.fill(); }
  ctx.restore();
}
function propSprites(rs, key) {
  const out = []; const k = key;
  // trees
  for (let v = 0; v < 2; v++) out.push(spriteSS(`${k}_tree${v}`, 256, 320, (ctx) => {
    const r = R(v * 31 + k.length);
    if (k === 'caves') { for (let i = 0; i < 4; i++) { const x = 70 + i * 36 + r.range(-10, 10), h = r.range(120, 260), w = r.range(26, 40), c = r.pick(rs.flowers); glow(ctx, x, 320 - h * 0.6, 60, c, 0.35); paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x - w / 2, 318); ctx.lineTo(x - w / 2 + 4, 320 - h + 30); ctx.lineTo(x, 320 - h); ctx.lineTo(x + w / 2 - 4, 320 - h + 30); ctx.lineTo(x + w / 2, 318); ctx.closePath(); }, { base: c, box: [x - w / 2, 320 - h, w, h], lw: 4, hl: 0.6 }); } return; }
    if (k === 'desert') { // cactus
      const g = '#4CAA5A'; const x = 128;
      paint(ctx, () => rrect(ctx, x - 22, 90, 44, 230, 22), { base: g, box: [x - 22, 90, 44, 230], lw: 4.5, hl: 0.45 });
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x - 20, 210); ctx.lineTo(x - 60, 210); ctx.quadraticCurveTo(x - 76, 210, x - 76, 194); ctx.lineTo(x - 76, 140); ctx.quadraticCurveTo(x - 76, 124, x - 62, 124); ctx.quadraticCurveTo(x - 50, 124, x - 50, 140); ctx.lineTo(x - 50, 186); ctx.lineTo(x - 20, 186); ctx.closePath(); }, { base: g, box: [x - 76, 124, 56, 86], lw: 4.5, hl: 0.4 });
      if (v) paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x + 20, 170); ctx.lineTo(x + 56, 170); ctx.quadraticCurveTo(x + 70, 170, x + 70, 154); ctx.lineTo(x + 70, 116); ctx.quadraticCurveTo(x + 70, 102, x + 58, 102); ctx.quadraticCurveTo(x + 46, 102, x + 46, 116); ctx.lineTo(x + 46, 148); ctx.lineTo(x + 20, 148); ctx.closePath(); }, { base: g, box: [x + 20, 102, 50, 68], lw: 4.5, hl: 0.4 });
      ctx.strokeStyle = rgba('#1E5A2A', 0.5); ctx.lineWidth = 2.5; for (const dx of [-8, 8]) { ctx.beginPath(); ctx.moveTo(x + dx, 100); ctx.lineTo(x + dx, 316); ctx.stroke(); }
      flat(ctx, () => circle(ctx, x, 92, 10), '#FF6B8A', '#8A1A3A', 3); return;
    }
    const trunkC = rs.trunk;
    const tx = 128 + (v ? 6 : -4);
    if (k === 'lagoon') { // palm
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(tx - 12, 320); ctx.quadraticCurveTo(tx - 20, 200, tx + 20, 110); ctx.lineTo(tx + 34, 116); ctx.quadraticCurveTo(tx + 4, 200, tx + 12, 320); ctx.closePath(); }, { base: trunkC, box: [tx - 20, 110, 54, 210], lw: 4.5, hl: 0.35 });
      ctx.strokeStyle = rgba(outlineOf(trunkC), 0.5); ctx.lineWidth = 2.5; for (let y = 140; y < 320; y += 18) { ctx.beginPath(); ctx.moveTo(tx - 14 + (320 - y) * 0.1, y); ctx.lineTo(tx + 10 + (320 - y) * 0.1, y - 4); ctx.stroke(); }
      for (const a of [-2.8, -2.2, -1.5, -0.9, -0.3, 0.25]) paint(ctx, () => leafPath(ctx, tx + 26, 112, 110, 22, a), { base: rs.leaf, dark: rs.leafD, box: [tx - 90, 10, 230, 200], lw: 4, hl: 0.35 });
      for (const [x, y] of [[tx + 18, 124], [tx + 34, 128]]) paint(ctx, () => circle(ctx, x, y, 10), { base: '#7A5A3A', box: [x - 10, y - 10, 20, 20], lw: 3, hl: 0.5 });
      return;
    }
    if (k === 'candy') { // lollipop tree
      paint(ctx, () => rrect(ctx, tx - 9, 150, 18, 170, 9), { base: '#FFFFFF', box: [tx - 9, 150, 18, 170], lw: 4, hl: 0.4 });
      ctx.save(); rrect(ctx, tx - 9, 150, 18, 170, 9); ctx.clip(); ctx.strokeStyle = '#FF5A8A'; ctx.lineWidth = 7; for (let y = 140; y < 330; y += 22) { ctx.beginPath(); ctx.moveTo(tx - 12, y); ctx.lineTo(tx + 12, y - 14); ctx.stroke(); } ctx.restore();
      const c = v ? '#5AC8FF' : '#FF7AC0';
      paint(ctx, () => circle(ctx, tx, 100, 78), { base: c, box: [tx - 78, 22, 156, 156], lw: 5, hl: 0.55, gloss: true });
      ctx.strokeStyle = 'rgba(255,255,255,0.75)'; ctx.lineWidth = 9; ctx.beginPath(); for (let a = 0; a < Math.PI * 5; a += 0.12) { const rr = 6 + a * 4.6; const x = tx + Math.cos(a) * rr, y = 100 + Math.sin(a) * rr; a ? ctx.lineTo(x, y) : ctx.moveTo(x, y); } ctx.stroke();
      return;
    }
    if (k === 'clockwork') { // lamp tower with gear
      paint(ctx, () => rrect(ctx, tx - 10, 110, 20, 210, 6), { base: '#5A6470', box: [tx - 10, 110, 20, 210], lw: 4, hl: 0.35 });
      const gear = (cx, cy, rr, c) => { ctx.beginPath(); for (let i = 0; i < 24; i++) { const a = i / 24 * Math.PI * 2, q = (i % 2) ? rr : rr * 0.8; i ? ctx.lineTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q) : ctx.moveTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q); } ctx.closePath(); };
      paint(ctx, () => gear(tx, 80, 64, '#D9A441'), { base: '#D9A441', box: [tx - 64, 16, 128, 128], lw: 4.5, hl: 0.5 });
      flat(ctx, () => circle(ctx, tx, 80, 22), '#7E8A98', '#2A3240', 4);
      if (v) { glow(ctx, tx, 80, 40, '#FFE8A0', 0.8); }
      return;
    }
    // generic leafy/pine/dead/mushroom trees
    if (k === 'frost' || (k === 'forest' && v === 1)) {
      paint(ctx, () => rrect(ctx, tx - 12, 230, 24, 90, 8), { base: trunkC, box: [tx - 12, 230, 24, 90], lw: 4, hl: 0.3 });
      for (let i = 0; i < 4; i++) { const y = 60 + i * 48, w = 50 + i * 26; paint(ctx, () => { ctx.beginPath(); ctx.moveTo(tx, y - 40); ctx.quadraticCurveTo(tx + w * 0.4, y + 10, tx + w, y + 50); ctx.quadraticCurveTo(tx, y + 62, tx - w, y + 50); ctx.quadraticCurveTo(tx - w * 0.4, y + 10, tx, y - 40); ctx.closePath(); }, { base: rs.leaf, dark: rs.leafD, box: [tx - w, y - 40, w * 2, 100], lw: 4.5, hl: 0.3 });
        if (k === 'frost') { ctx.fillStyle = '#F6FBFF'; ctx.beginPath(); ctx.moveTo(tx, y - 38); ctx.quadraticCurveTo(tx + w * 0.3, y, tx + w * 0.6, y + 22); ctx.quadraticCurveTo(tx, y + 10, tx - w * 0.6, y + 22); ctx.quadraticCurveTo(tx - w * 0.3, y, tx, y - 38); ctx.fill(); } }
      return;
    }
    if (k === 'volcano') {
      ctx.strokeStyle = outlineOf(trunkC); ctx.lineWidth = 22; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(tx, 320); ctx.lineTo(tx, 160); ctx.lineTo(tx - 50, 90); ctx.moveTo(tx, 200); ctx.lineTo(tx + 60, 120); ctx.lineTo(tx + 70, 80); ctx.stroke();
      ctx.strokeStyle = '#3A2E36'; ctx.lineWidth = 14; ctx.stroke();
      ctx.save(); ctx.globalCompositeOperation = 'lighter'; ctx.strokeStyle = 'rgba(255,120,30,0.7)'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(tx - 2, 310); ctx.lineTo(tx + 3, 250); ctx.lineTo(tx - 2, 190); ctx.stroke(); ctx.restore();
      for (let i = 0; i < 5; i++) glow(ctx, tx + r.range(-60, 60), r.range(60, 200), 8, '#FF8A2E', 0.8);
      return;
    }
    if (k === 'grove') { // glowing mushroom tree
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(tx - 16, 320); ctx.quadraticCurveTo(tx - 8, 200, tx - 12, 130); ctx.lineTo(tx + 12, 130); ctx.quadraticCurveTo(tx + 8, 200, tx + 16, 320); ctx.closePath(); }, { base: '#D8D0F0', box: [tx - 16, 130, 32, 190], lw: 4, hl: 0.4 });
      const cap = v ? '#5AC8C0' : '#9A6AFF';
      glow(ctx, tx, 110, 110, cap, 0.45);
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(tx - 110, 140); ctx.bezierCurveTo(tx - 100, 30, tx + 100, 30, tx + 110, 140); ctx.quadraticCurveTo(tx, 120, tx - 110, 140); ctx.closePath(); }, { base: cap, box: [tx - 110, 40, 220, 100], lw: 5, hl: 0.5 });
      ctx.fillStyle = 'rgba(255,255,255,0.55)'; for (const [x, y, rr] of [[tx - 50, 90, 10], [tx + 20, 70, 8], [tx + 60, 105, 7], [tx - 10, 110, 6]]) { circle(ctx, x, y, rr); ctx.fill(); }
      return;
    }
    // meadow / forest oak
    paint(ctx, () => { ctx.beginPath(); ctx.moveTo(tx - 18, 320); ctx.quadraticCurveTo(tx - 10, 230, tx - 12, 160); ctx.lineTo(tx + 12, 160); ctx.quadraticCurveTo(tx + 10, 230, tx + 18, 320); ctx.closePath(); }, { base: trunkC, box: [tx - 18, 160, 36, 160], lw: 4.5, hl: 0.3 });
    ctx.strokeStyle = outlineOf(trunkC); ctx.lineWidth = 10; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(tx, 200); ctx.lineTo(tx + 40, 160); ctx.stroke(); ctx.strokeStyle = trunkC; ctx.lineWidth = 5; ctx.stroke();
    canopy(ctx, tx - 50, 140, 62, 52, rs.leaf, rs.leafD, 3 + v);
    canopy(ctx, tx + 50, 130, 64, 54, rs.leaf, rs.leafD, 5 + v);
    canopy(ctx, tx, 84, 82, 66, shade(rs.leaf, 0.05), rs.leafD, 9 + v);
    if (k === 'meadow') for (let i = 0; i < 5; i++) flat(ctx, () => circle(ctx, tx + r.range(-80, 80), r.range(60, 160), 6), v ? '#FF6B8A' : '#FFB84A', '#6A2A1A', 2);
  }, [128, 318]));
  // bushes
  for (let v = 0; v < 2; v++) out.push(spriteSS(`${k}_bush${v}`, 180, 110, (ctx) => {
    const c = k === 'volcano' ? '#4A3E48' : k === 'caves' ? '#5A4A8A' : rs.leaf;
    canopy(ctx, 60, 70, 48, 36, shade(c, -0.05), rs.leafD, 11 + v); canopy(ctx, 120, 66, 52, 40, c, rs.leafD, 13 + v); canopy(ctx, 90, 50, 46, 38, shade(c, 0.08), rs.leafD, 17 + v);
    const r = R(v + 40); if (k !== 'volcano') for (let i = 0; i < 4; i++) flat(ctx, () => circle(ctx, r.range(40, 140), r.range(36, 84), 5), r.pick(rs.flowers), outlineOf(r.pick(rs.flowers)), 1.8);
    if (k === 'volcano') for (let i = 0; i < 3; i++) glow(ctx, r.range(50, 130), r.range(40, 80), 10, '#FF6A1E', 0.7);
  }, [90, 106]));
  // small flowers / plants
  for (let v = 0; v < 3; v++) out.push(spriteSS(`${k}_flower${v}`, 64, 72, (ctx) => {
    const c = rs.flowers[v % rs.flowers.length];
    if (k === 'caves' || k === 'clockwork' && v === 2) { glow(ctx, 32, 44, 26, c, 0.5); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(22, 70); ctx.lineTo(28, 30); ctx.lineTo(34, 24); ctx.lineTo(40, 70); ctx.closePath(); }, c, outlineOf(c), 3); return; }
    if (k === 'lagoon' && v === 0) { flat(ctx, () => starPath(ctx, 32, 54, 5, 7, 15, -Math.PI / 2, 1), '#FF8A5A', '#8A2A1A', 3); return; }
    if (k === 'candy') { ctx.lineWidth = 6; ctx.strokeStyle = '#ffffff'; ctx.beginPath(); ctx.moveTo(32, 70); ctx.lineTo(32, 30); ctx.arc(24, 30, 8, 0, Math.PI, true); ctx.stroke(); ctx.strokeStyle = c; ctx.lineWidth = 3; ctx.setLineDash([5, 5]); ctx.stroke(); return; }
    if (k === 'clockwork') { flat(ctx, () => { ctx.beginPath(); for (let i = 0; i < 16; i++) { const a = i / 16 * Math.PI * 2, q = i % 2 ? 16 : 12; i ? ctx.lineTo(32 + Math.cos(a) * q, 52 + Math.sin(a) * q) : ctx.moveTo(32 + Math.cos(a) * q, 52 + Math.sin(a) * q); } ctx.closePath(); }, c, outlineOf(c), 3); flat(ctx, () => circle(ctx, 32, 52, 5), '#2A3240', null); return; }
    ctx.strokeStyle = k === 'volcano' ? '#2A2028' : '#3E8A2E'; ctx.lineWidth = 4; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(32, 72); ctx.quadraticCurveTo(28, 52, 32, 30); ctx.stroke();
    paint(ctx, () => leafPath(ctx, 31, 56, 16, 6, -2.6), { base: rs.leaf, box: [14, 46, 18, 16], lw: 2.5, hl: 0.3 });
    if (k === 'frost') { flat(ctx, () => starPath(ctx, 32, 26, 6, 6, 14, 0, 1), c, '#6A9CCB', 2.5); return; }
    if (k === 'volcano' || k === 'grove') glow(ctx, 32, 26, 22, c, 0.7);
    for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2; flat(ctx, () => ellipse(ctx, 32 + Math.cos(a) * 9, 26 + Math.sin(a) * 9, 7, 5, a), c, outlineOf(c), 2); }
    flat(ctx, () => circle(ctx, 32, 26, 6), '#FFE45A', '#8A5A06', 2);
  }, [32, 70]));
  // rocks
  for (let v = 0; v < 2; v++) out.push(spriteSS(`${k}_rock${v}`, 110, 72, (ctx) => {
    const pts = blobPts(55, 46, 46 - v * 10, 26 - v * 4, 9, 0.25, 21 + v); for (const p of pts) p[1] = Math.min(p[1], 70);
    paint(ctx, () => smoothPoly(ctx, pts), { base: rs.rock, box: [9, 20, 92, 52], lw: 4.5, hl: 0.45 });
    if (k === 'frost') { ctx.fillStyle = '#F6FBFF'; ellipse(ctx, 50, 28, 30 - v * 8, 8); ctx.fill(); }
    if (k === 'meadow' || k === 'forest') { ctx.fillStyle = rgba(rs.top, 0.9); ellipse(ctx, 44, 26, 18, 6); ctx.fill(); }
  }, [55, 70]));
  // grass tufts
  for (let v = 0; v < 3; v++) out.push(spriteSS(`${k}_grass${v}`, 72, 52, (ctx) => {
    const c = k === 'caves' ? rs.flowers[0] : k === 'volcano' ? '#5A4A50' : k === 'candy' ? '#8AE85A' : k === 'clockwork' ? '#6A8A6A' : rs.top === '#F6FBFF' ? '#8ACBA8' : (rs.lip === 'sand' || rs.lip === 'beach') ? '#7AB85A' : rs.top;
    const r = R(v * 5 + 3); ctx.lineCap = 'round';
    for (let i = 0; i < 7; i++) { const x = 12 + i * 8 + r.range(-3, 3), h = r.range(16, 40), lean = r.range(-10, 10);
      ctx.strokeStyle = outlineOf(c); ctx.lineWidth = 7; ctx.beginPath(); ctx.moveTo(x, 52); ctx.quadraticCurveTo(x, 52 - h * 0.6, x + lean, 52 - h); ctx.stroke();
      ctx.strokeStyle = shade(c, 0.1); ctx.lineWidth = 3.5; ctx.beginPath(); ctx.moveTo(x, 52); ctx.quadraticCurveTo(x, 52 - h * 0.6, x + lean, 52 - h); ctx.stroke(); }
  }, [36, 50]));
  // specials
  for (let v = 0; v < 2; v++) out.push(spriteSS(`${k}_special${v}`, 140, 150, (ctx) => {
    if (k === 'meadow' && v === 0) { for (const x of [20, 70, 120]) paint(ctx, () => rrect(ctx, x - 8, 60, 16, 88, 6), { base: '#C88A4A', box: [x - 8, 60, 16, 88], lw: 3.5, hl: 0.35 }); for (const y of [80, 115]) paint(ctx, () => rrect(ctx, 4, y, 132, 14, 6), { base: '#D49A5A', box: [4, y, 132, 14], lw: 3.5, hl: 0.35 }); return; }
    if (k === 'frost' && v === 0) { for (const [y, rr] of [[118, 30], [74, 22], [40, 16]]) paint(ctx, () => circle(ctx, 70, y, rr), { base: '#F6FBFF', box: [70 - rr, y - rr, rr * 2, rr * 2], lw: 4, hl: 0.4 }); ctx.fillStyle = '#1a1020'; circle(ctx, 64, 36, 2.6); ctx.fill(); circle(ctx, 76, 36, 2.6); ctx.fill(); flat(ctx, () => smoothPoly(ctx, [[70, 40], [86, 44], [70, 46]]), '#FF8A3A', '#8A3A06', 2); flat(ctx, () => rrect(ctx, 52, 52, 36, 8, 4), '#E23A4A', '#6A1014', 2); return; }
    if (k === 'lagoon' && v === 0) { paint(ctx, () => rrect(ctx, 20, 70, 100, 70, 12), { base: '#A8693A', box: [20, 70, 100, 70], lw: 4, hl: 0.35 }); paint(ctx, () => { ctx.beginPath(); ctx.moveTo(20, 84); ctx.bezierCurveTo(20, 40, 120, 40, 120, 84); ctx.closePath(); }, { base: '#B8793A', box: [20, 48, 100, 36], lw: 4, hl: 0.4 }); ctx.fillStyle = '#E8C15A'; rrect(ctx, 62, 78, 16, 18, 3); ctx.fill(); glow(ctx, 70, 66, 30, '#FFE45A', 0.5); return; }
    if (k === 'desert' && v === 0) { paint(ctx, () => rrect(ctx, 40, 20, 60, 128, 8), { base: '#E8C07A', box: [40, 20, 60, 128], lw: 4, hl: 0.4 }); paint(ctx, () => rrect(ctx, 30, 10, 80, 18, 6), { base: '#F0D090', box: [30, 10, 80, 18], lw: 4, hl: 0.4 }); ctx.strokeStyle = 'rgba(120,80,30,0.45)'; ctx.lineWidth = 3; for (const x of [55, 70, 85]) { ctx.beginPath(); ctx.moveTo(x, 34); ctx.lineTo(x, 144); ctx.stroke(); } return; }
    if (k === 'candy') { for (const [x, c] of [[40, '#FF5A8A'], [80, '#5AC8FF'], [110, '#8AE85A']]) paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x - 22, 148); ctx.bezierCurveTo(x - 22, 100 - v * 10, x + 22, 100 - v * 10, x + 22, 148); ctx.closePath(); }, { base: c, box: [x - 22, 100, 44, 48], lw: 4, hl: 0.6, gloss: true }); return; }
    if (k === 'grove' || k === 'caves') { // stone lantern
      paint(ctx, () => rrect(ctx, 56, 90, 28, 58, 6), { base: '#8A8AA8', box: [56, 90, 28, 58], lw: 4, hl: 0.35 });
      paint(ctx, () => rrect(ctx, 40, 50, 60, 42, 10), { base: '#9A9AB8', box: [40, 50, 60, 42], lw: 4, hl: 0.35 });
      glow(ctx, 70, 70, 34, v ? '#7CF5D8' : '#FFE8A0', 0.9); ctx.fillStyle = v ? '#CFFFF2' : '#FFF4C8'; rrect(ctx, 56, 60, 28, 22, 6); ctx.fill();
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(28, 52); ctx.lineTo(70, 24); ctx.lineTo(112, 52); ctx.closePath(); }, { base: '#7A7A98', box: [28, 24, 84, 28], lw: 4, hl: 0.35 }); return;
    }
    if (k === 'clockwork') { const gear = (cx, cy, rr) => { ctx.beginPath(); for (let i = 0; i < 20; i++) { const a = i / 20 * Math.PI * 2, q = (i % 2) ? rr : rr * 0.78; i ? ctx.lineTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q) : ctx.moveTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q); } ctx.closePath(); }; paint(ctx, () => gear(70, 92, 54), { base: v ? '#B8C2CE' : '#D9A441', box: [16, 38, 108, 108], lw: 4.5, hl: 0.5 }); flat(ctx, () => circle(ctx, 70, 92, 16), '#2A3240', null); return; }
    if (k === 'volcano') { paint(ctx, () => smoothPoly(ctx, [[20, 148], [30, 90], [60, 60], [96, 70], [120, 148]]), { base: '#3A2E36', box: [20, 60, 100, 88], lw: 4.5, hl: 0.25 }); ctx.save(); ctx.globalCompositeOperation = 'lighter'; ctx.strokeStyle = 'rgba(255,120,30,0.85)'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(50, 80); ctx.lineTo(62, 110); ctx.lineTo(54, 140); ctx.moveTo(84, 84); ctx.lineTo(90, 120); ctx.stroke(); ctx.restore(); glow(ctx, 70, 110, 50, '#FF6A1E', 0.4); return; }
    // forest mushrooms (brown/purple — not red with white spots)
    const caps = v ? ['#9A6AE0', '#B48AF0'] : ['#C8864A', '#E0A060'];
    for (const [x, h, w] of [[50, 90, 34], [96, 60, 26]]) { paint(ctx, () => rrect(ctx, x - 9, 150 - h, 18, h, 7), { base: '#F2E6D0', box: [x - 9, 150 - h, 18, h], lw: 3.5, hl: 0.35 }); paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x - w, 150 - h + 8); ctx.bezierCurveTo(x - w, 150 - h - w, x + w, 150 - h - w, x + w, 150 - h + 8); ctx.closePath(); }, { base: caps[0], light: caps[1], box: [x - w, 150 - h - w, w * 2, w + 8], lw: 4, hl: 0.5 }); }
  }, [70, 148]));
  // foreground foliage clumps (drawn in front of the player, darker)
  for (let v = 0; v < 2; v++) out.push(spriteSS(`${k}_fg${v}`, 260, 170, (ctx) => {
    const c = shade(k === 'volcano' ? '#3A2E36' : k === 'clockwork' ? '#4A5460' : rs.leafD, -0.25);
    if (k === 'clockwork') { ctx.fillStyle = c; rrect(ctx, 20, 60, 220, 110, 12); ctx.fill(); ctx.fillStyle = shade(c, 0.15); for (let x = 30; x < 240; x += 40) { circle(ctx, x, 70, 6); ctx.fill(); } return; }
    for (let i = 0; i < 9; i++) { const r = R(i + v * 20); const a = -Math.PI / 2 + r.range(-1.2, 1.2); flat(ctx, () => leafPath(ctx, 130 + r.range(-40, 40), 170, r.range(90, 150), r.range(18, 28), a), i % 2 ? c : shade(c, 0.12), null); }
  }, [130, 168]));
  // background features (big, drawn far away and tinted by the renderer)
  for (let v = 0; v < 2; v++) out.push(spriteSS(`${k}_bgf${v}`, 384, 384, (ctx) => {
    const c = '#ffffff';
    ctx.fillStyle = c;
    if (k === 'meadow') { if (v) { ctx.fillRect(176, 140, 32, 240); ctx.beginPath(); ctx.moveTo(150, 150); ctx.lineTo(192, 90); ctx.lineTo(234, 150); ctx.fill(); for (let i = 0; i < 4; i++) { ctx.save(); ctx.translate(192, 120); ctx.rotate(i * Math.PI / 2 + 0.3); ctx.fillRect(-8, 0, 16, 110); ctx.restore(); } } else { for (const [x, y, r] of [[120, 260, 90], [220, 230, 110], [300, 280, 70]]) { circle(ctx, x, y, r); ctx.fill(); } ctx.fillRect(0, 280, 384, 104); } return; }
    if (k === 'forest') { for (const [x, w, h] of [[90, 60, 380], [230, 80, 384], [330, 40, 300]]) { ctx.fillRect(x - w / 2, 384 - h, w, h); circle(ctx, x, 384 - h, w * 1.8); ctx.fill(); } return; }
    if (k === 'caves') { for (const [x, w, h] of [[80, 70, 300], [190, 110, 384], [310, 60, 240]]) { ctx.beginPath(); ctx.moveTo(x - w / 2, 384); ctx.lineTo(x - w / 4, 384 - h + 40); ctx.lineTo(x, 384 - h); ctx.lineTo(x + w / 4, 384 - h + 40); ctx.lineTo(x + w / 2, 384); ctx.fill(); } return; }
    if (k === 'desert') { if (v) { ctx.beginPath(); ctx.moveTo(20, 384); ctx.lineTo(192, 120); ctx.lineTo(364, 384); ctx.fill(); } else { for (const x of [60, 150, 240, 330]) ctx.fillRect(x - 18, 140 + (x % 3) * 30, 36, 260); ctx.fillRect(30, 130, 330, 30); } return; }
    if (k === 'frost') { for (const [x, h] of [[100, 340], [260, 384], [190, 260]]) { ctx.beginPath(); ctx.moveTo(x - h * 0.45, 384); ctx.lineTo(x, 384 - h); ctx.lineTo(x + h * 0.45, 384); ctx.fill(); } return; }
    if (k === 'lagoon') { ctx.beginPath(); ctx.ellipse(192, 384, 190, 120, 0, Math.PI, 0); ctx.fill(); ctx.fillRect(170, 150, 14, 150); for (const a of [-2.6, -1.9, -1.2, -0.5]) { leafPath(ctx, 177, 150, 110, 18, a); ctx.fill(); } return; }
    if (k === 'candy') { for (const [x, y, r] of [[110, 230, 80], [200, 190, 100], [290, 240, 75]]) { circle(ctx, x, y, r); ctx.fill(); } ctx.fillRect(0, 260, 384, 124); return; }
    if (k === 'volcano') { ctx.beginPath(); ctx.moveTo(0, 384); ctx.lineTo(150, 110); ctx.lineTo(234, 110); ctx.lineTo(384, 384); ctx.fill(); for (const [x, y, r] of [[180, 70, 40], [220, 40, 50], [170, 10, 34]]) { circle(ctx, x, y, r); ctx.fill(); } return; }
    if (k === 'grove') { circle(ctx, 192, 150, 120); ctx.fill(); ctx.fillRect(180, 200, 24, 184); return; }
    if (k === 'clockwork') { const gear = (cx, cy, rr) => { ctx.beginPath(); for (let i = 0; i < 28; i++) { const a = i / 28 * Math.PI * 2, q = (i % 2) ? rr : rr * 0.84; i ? ctx.lineTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q) : ctx.moveTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q); } ctx.closePath(); ctx.fill(); }; gear(150, 200, 120); gear(290, 110, 70); ctx.fillRect(250, 180, 40, 204); return; }
  }, [192, 384]));
  // clouds
  for (let v = 0; v < 3; v++) out.push(spriteSS(`${k}_cloud${v}`, 300, 140, (ctx) => {
    const pts = []; const r = R(v * 13 + 1); const n = 5 + v;
    ctx.fillStyle = '#ffffff';
    for (let i = 0; i < n; i++) { const x = 40 + i * (220 / (n - 1)), y = 80 - Math.sin(i / (n - 1) * Math.PI) * r.range(25, 45), rr = r.range(28, 48); circle(ctx, x, y, rr); ctx.fill(); }
    rrect(ctx, 20, 80, 260, 44, 22); ctx.fill();
    ctx.globalCompositeOperation = 'source-atop'; ctx.fillStyle = lin(ctx, 0, 30, 0, 130, [[0, 'rgba(255,255,255,0)'], [1, 'rgba(160,190,230,0.45)']]); ctx.fillRect(0, 0, 300, 140);
  }, [150, 124]));
  return out;
}

function realmSprites(key) {
  const rs = REALMS[key];
  const out = [];
  for (let m = 0; m < 16; m++) out.push(terrainBody(rs, key, m));
  for (const v of ['mid', 'left', 'right', 'single']) out.push(lipSprite(rs, key, v));
  out.push(...blockSprites(rs, key));
  out.push(...propSprites(rs, key));
  if (typeof bossSprites === 'function') out.push(...bossSprites(key));
  return out;
}
