// Collectibles, power-ups, level objects, pets, effects and in-game control buttons.
'use strict';

function coinFace(ctx, cx, cy, r) {
  ctx.fillStyle = rad(ctx, cx - r * 0.3, cy - r * 0.3, 1, cx, cy, r, [[0, '#FFF6C0'], [0.5, '#FFCF3A'], [1, '#E08A10']]);
  circle(ctx, cx, cy, r); ctx.fill(); ctx.lineWidth = r * 0.13; ctx.strokeStyle = '#8A4A06'; ctx.stroke();
  ctx.strokeStyle = 'rgba(255,240,180,0.9)'; ctx.lineWidth = r * 0.07; circle(ctx, cx, cy, r * 0.78); ctx.stroke();
  // lantern emblem
  ctx.fillStyle = '#C46A0A';
  rrect(ctx, cx - r * 0.24, cy - r * 0.32, r * 0.48, r * 0.6, r * 0.14); ctx.fill();
  rrect(ctx, cx - r * 0.14, cy - r * 0.48, r * 0.28, r * 0.14, r * 0.05); ctx.fill();
  ctx.fillStyle = '#FFF0A0'; rrect(ctx, cx - r * 0.13, cy - r * 0.2, r * 0.26, r * 0.36, r * 0.08); ctx.fill();
  ctx.fillStyle = 'rgba(255,255,255,0.75)'; ellipse(ctx, cx - r * 0.38, cy - r * 0.42, r * 0.22, r * 0.1, -0.7); ctx.fill();
}

function collectibles() {
  return [
    spriteSS('coin', 60, 60, (ctx) => coinFace(ctx, 30, 30, 26)),
    spriteSS('coin_edge', 16, 60, (ctx) => { ctx.fillStyle = lin(ctx, 0, 0, 16, 0, [[0, '#B86A08'], [0.5, '#FFD54A'], [1, '#B86A08']]); rrect(ctx, 3, 4, 10, 52, 5); ctx.fill(); ctx.strokeStyle = '#8A4A06'; ctx.lineWidth = 2.5; ctx.stroke(); }),
    spriteSS('gem', 84, 84, (ctx) => {
      glow(ctx, 42, 42, 40, '#7CF5FF', 0.55);
      const p = () => starPath(ctx, 42, 44, 5, 15, 34, -Math.PI / 2, 1);
      ctx.fillStyle = lin(ctx, 20, 10, 64, 78, [[0, '#E6FDFF'], [0.4, '#56E0F5'], [0.75, '#7A6BFF'], [1, '#C45AF0']]); p(); ctx.fill();
      ctx.save(); p(); ctx.clip();
      ctx.fillStyle = 'rgba(255,255,255,0.35)'; ctx.beginPath(); ctx.moveTo(42, 44); for (let i = 0; i < 5; i++) { const a = -Math.PI / 2 + i * Math.PI * 2 / 5; if (i % 2 === 0) { ctx.lineTo(42 + Math.cos(a) * 40, 44 + Math.sin(a) * 40); ctx.lineTo(42 + Math.cos(a + 0.63) * 40, 44 + Math.sin(a + 0.63) * 40); ctx.lineTo(42, 44); } } ctx.fill();
      ctx.restore();
      p(); ctx.lineWidth = 3.5; ctx.strokeStyle = '#2A2A7A'; ctx.stroke();
      sparkle(ctx, 30, 26, 8, '#ffffff');
    }),
    spriteSS('gem_slot', 84, 84, (ctx) => { const p = () => starPath(ctx, 42, 44, 5, 15, 34, -Math.PI / 2, 1); ctx.fillStyle = 'rgba(20,20,60,0.35)'; p(); ctx.fill(); ctx.setLineDash([6, 5]); ctx.lineWidth = 3.5; ctx.strokeStyle = 'rgba(255,255,255,0.8)'; p(); ctx.stroke(); }),
    spriteSS('heart', 64, 60, (ctx) => {
      const p = () => { ctx.beginPath(); ctx.moveTo(32, 54); ctx.bezierCurveTo(4, 36, 2, 10, 18, 7); ctx.bezierCurveTo(26, 5, 31, 11, 32, 17); ctx.bezierCurveTo(33, 11, 38, 5, 46, 7); ctx.bezierCurveTo(62, 10, 60, 36, 32, 54); ctx.closePath(); };
      paint(ctx, p, { base: '#F2384E', box: [3, 5, 58, 50], lw: 3.8, hl: 0.55, gloss: true });
    }),
    spriteSS('heart_empty', 64, 60, (ctx) => {
      const p = () => { ctx.beginPath(); ctx.moveTo(32, 54); ctx.bezierCurveTo(4, 36, 2, 10, 18, 7); ctx.bezierCurveTo(26, 5, 31, 11, 32, 17); ctx.bezierCurveTo(33, 11, 38, 5, 46, 7); ctx.bezierCurveTo(62, 10, 60, 36, 32, 54); ctx.closePath(); };
      ctx.fillStyle = 'rgba(30,20,50,0.45)'; p(); ctx.fill(); ctx.lineWidth = 3.5; ctx.strokeStyle = 'rgba(255,255,255,0.85)'; p(); ctx.stroke();
    }),
  ];
}

function powerups() {
  return [
    spriteSS('pw_sprout', 76, 80, (ctx) => {
      glow(ctx, 38, 46, 36, '#9CFF6A', 0.45);
      paint(ctx, () => ellipse(ctx, 38, 54, 20, 22), { base: '#B8743A', box: [18, 32, 40, 44], lw: 3.8, hl: 0.55, gloss: true });
      ctx.strokeStyle = '#7A4A1E'; ctx.lineWidth = 2; ctx.beginPath(); ctx.moveTo(30, 40); ctx.quadraticCurveTo(38, 56, 34, 72); ctx.stroke();
      ctx.strokeStyle = '#2E7D32'; ctx.lineWidth = 4; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(38, 34); ctx.quadraticCurveTo(38, 22, 40, 16); ctx.stroke();
      paint(ctx, () => leafPath(ctx, 40, 18, 24, 9, -2.5), { base: '#6ED04A', box: [14, 2, 26, 22], lw: 3, hl: 0.5 });
      paint(ctx, () => leafPath(ctx, 40, 18, 22, 8, -0.55), { base: '#7FE05A', box: [38, 2, 26, 22], lw: 3, hl: 0.5 });
      eye(ctx, 32, 52, 4.5, 5.5, [0.2, 0], '#2a1a12'); eye(ctx, 45, 52, 4.5, 5.5, [0.2, 0], '#2a1a12');
    }),
    spriteSS('pw_spark', 76, 80, (ctx) => {
      glow(ctx, 38, 44, 38, '#FFD23A', 0.6);
      paint(ctx, () => ellipse(ctx, 38, 52, 20, 22), { base: '#E8A23A', box: [18, 30, 40, 44], lw: 3.8, hl: 0.6, gloss: true });
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(12, 36); ctx.quadraticCurveTo(38, 8, 64, 36); ctx.quadraticCurveTo(38, 44, 12, 36); ctx.closePath(); }, { base: '#7A4A1E', box: [12, 14, 52, 26], lw: 3.5, hl: 0.3 });
      ctx.strokeStyle = '#4A2A10'; ctx.lineWidth = 4; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(38, 20); ctx.lineTo(42, 8); ctx.stroke();
      flat(ctx, () => { ctx.beginPath(); ctx.moveTo(42, 40); ctx.lineTo(30, 56); ctx.lineTo(38, 56); ctx.lineTo(33, 70); ctx.lineTo(48, 50); ctx.lineTo(40, 50); ctx.closePath(); }, '#FFF6B0', '#B86A08', 2);
    }),
    spriteSS('pw_leaf', 84, 80, (ctx) => {
      glow(ctx, 42, 42, 38, '#8CFFD0', 0.45);
      paint(ctx, () => leafPath(ctx, 10, 62, 72, 22, -0.6), { base: '#43C98A', box: [10, 10, 64, 56], lw: 3.8, hl: 0.55 });
      ctx.strokeStyle = '#1F7A50'; ctx.lineWidth = 2.5; ctx.beginPath(); ctx.moveTo(12, 61); ctx.lineTo(66, 22); ctx.stroke();
      ctx.strokeStyle = 'rgba(255,255,255,0.8)'; ctx.lineWidth = 3; ctx.lineCap = 'round'; ctx.beginPath(); ctx.arc(54, 58, 10, -0.5, 2.6); ctx.stroke(); ctx.beginPath(); ctx.arc(64, 66, 6, -0.5, 2.6); ctx.stroke();
    }),
    spriteSS('pw_comet', 84, 84, (ctx) => {
      // Comet Charm: a rainbow orb amulet trailing a comet tail
      const cols = ['#FF5A6E', '#FFB42E', '#FFE45A', '#5BD14A', '#3DB6F0', '#9A6AFF'];
      cols.forEach((c, i) => { ctx.strokeStyle = rgba(c, 0.8); ctx.lineWidth = 4.5; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(46, 40 + i * 2.2); ctx.quadraticCurveTo(22, 56 + i * 2, 4, 76 + i * 1.2); ctx.stroke(); });
      glow(ctx, 52, 34, 30, '#E8F0FF', 0.85);
      const orb = () => circle(ctx, 52, 34, 20);
      const g = ctx.createConicGradient ? ctx.createConicGradient(0, 52, 34) : null;
      if (g) { cols.concat([cols[0]]).forEach((c, i) => g.addColorStop(i / 6, c)); ctx.fillStyle = g; } else ctx.fillStyle = '#9A6AFF';
      orb(); ctx.fill();
      ctx.fillStyle = rad(ctx, 46, 26, 1, 52, 34, 22, [[0, 'rgba(255,255,255,0.95)'], [0.45, 'rgba(255,255,255,0.25)'], [1, 'rgba(255,255,255,0)']]); orb(); ctx.fill();
      ctx.lineWidth = 3.5; ctx.strokeStyle = '#3A2A6A'; orb(); ctx.stroke();
      flat(ctx, () => rrect(ctx, 46, 8, 12, 8, 3), '#E8C15A', '#6A4808', 2.5);
      sparkle(ctx, 68, 16, 7);
    }),
    spriteSS('proj_acorn', 44, 44, (ctx) => {
      glow(ctx, 22, 22, 22, '#FFD23A', 0.9);
      paint(ctx, () => ellipse(ctx, 22, 25, 10, 11), { base: '#E8A23A', box: [12, 14, 20, 22], lw: 3, hl: 0.6 });
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(9, 19); ctx.quadraticCurveTo(22, 6, 35, 19); ctx.quadraticCurveTo(22, 23, 9, 19); ctx.closePath(); }, { base: '#7A4A1E', box: [9, 8, 26, 14], lw: 2.5, hl: 0.3 });
    }),
  ];
}

function levelObjects() {
  const out = [];
  const crate = (ctx, used) => {
    const wood = used ? '#8A7A6A' : '#C88A4A';
    paint(ctx, () => rrect(ctx, 4, 4, 120, 120, 14), { base: wood, box: [4, 4, 120, 120], lw: 5, hl: 0.4, shadeAmt: 0.4 });
    ctx.save(); rrect(ctx, 4, 4, 120, 120, 14); ctx.clip();
    ctx.strokeStyle = rgba(outlineOf(wood), 0.35); ctx.lineWidth = 2; for (let y = 22; y < 124; y += 26) { ctx.beginPath(); ctx.moveTo(4, y); ctx.lineTo(124, y + 2); ctx.stroke(); }
    ctx.restore();
    paint(ctx, () => rrect(ctx, 16, 16, 96, 96, 10), { base: shade(wood, 0.08), box: [16, 16, 96, 96], lw: 3.5, hl: 0.2, shadeAmt: 0.25 });
    for (const [x, y] of [[13, 13], [115, 13], [13, 115], [115, 115]]) flat(ctx, () => circle(ctx, x, y, 5), used ? '#9A9AA8' : '#E8C15A', '#4A3010', 2);
    if (!used) {
      glow(ctx, 64, 64, 50, '#5AF2FF', 0.65);
      ctx.strokeStyle = '#E6FDFF'; ctx.lineWidth = 6; ctx.lineCap = 'round'; ctx.lineJoin = 'round';
      ctx.shadowColor = '#3AD8F5'; ctx.shadowBlur = 12;
      circle(ctx, 64, 64, 30); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(64, 40); ctx.lineTo(64, 50); ctx.moveTo(54, 52); ctx.lineTo(74, 52); ctx.lineTo(74, 76); ctx.lineTo(54, 76); ctx.closePath(); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(64, 58); ctx.lineTo(64, 70); ctx.stroke();
      ctx.shadowBlur = 0;
    } else {
      ctx.strokeStyle = 'rgba(60,50,40,0.5)'; ctx.lineWidth = 6; circle(ctx, 64, 64, 30); ctx.stroke();
    }
  };
  out.push(spriteSS('crate', 128, 128, (ctx) => crate(ctx, false)));
  out.push(spriteSS('crate_used', 128, 128, (ctx) => crate(ctx, true)));
  const lantern = (ctx, cx, cy, s, lit) => {
    ctx.save(); ctx.translate(cx, cy); ctx.scale(s, s);
    if (lit) glow(ctx, 0, 6, 60, '#FFC85A', 0.9);
    paint(ctx, () => rrect(ctx, -14, -46, 28, 10, 4), { base: '#5A4A6A', box: [-14, -46, 28, 10], lw: 3, hl: 0.3 });
    ctx.strokeStyle = '#3A2A4A'; ctx.lineWidth = 3; ctx.beginPath(); ctx.arc(0, -50, 8, Math.PI, 0); ctx.stroke();
    const body = () => smoothPoly(ctx, [[-24, -34], [24, -34], [30, 0], [24, 34], [-24, 34], [-30, 0]]);
    ctx.fillStyle = lit ? rad(ctx, 0, 0, 2, 0, 0, 34, [[0, '#FFFDE0'], [0.5, '#FFD86A'], [1, '#FF9A2E']]) : lin(ctx, 0, -34, 0, 34, [[0, '#8E8AA6'], [1, '#5E5A76']]);
    body(); ctx.fill(); ctx.lineWidth = 3.5; ctx.strokeStyle = '#3A2A4A'; ctx.stroke();
    ctx.strokeStyle = rgba('#3A2A4A', 0.6); ctx.lineWidth = 2.5; ctx.beginPath(); ctx.moveTo(-10, -34); ctx.quadraticCurveTo(-16, 0, -10, 34); ctx.moveTo(10, -34); ctx.quadraticCurveTo(16, 0, 10, 34); ctx.stroke();
    paint(ctx, () => rrect(ctx, -18, 34, 36, 10, 4), { base: '#5A4A6A', box: [-18, 34, 36, 10], lw: 3, hl: 0.3 });
    if (lit) { ctx.fillStyle = 'rgba(255,255,255,0.8)'; ellipse(ctx, -10, -14, 5, 9, 0.2); ctx.fill(); }
    ctx.restore();
  };
  for (const lit of [false, true]) out.push(spriteSS(lit ? 'checkpoint_on' : 'checkpoint_off', 96, 190, (ctx) => {
    paint(ctx, () => rrect(ctx, 42, 40, 12, 146, 5), { base: '#7A5A3A', box: [42, 40, 12, 146], lw: 3, hl: 0.3 });
    paint(ctx, () => rrect(ctx, 24, 176, 48, 12, 5), { base: '#6A6A7A', box: [24, 176, 48, 12], lw: 3, hl: 0.3 });
    ctx.strokeStyle = '#7A5A3A'; ctx.lineWidth = 7; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(48, 44); ctx.lineTo(74, 44); ctx.stroke();
    lantern(ctx, 74, 92, 0.72, lit);
    if (lit) { ctx.fillStyle = '#5BD14A'; ctx.beginPath(); ctx.moveTo(54, 60); ctx.lineTo(54, 30); ctx.lineTo(30, 38); ctx.closePath(); ctx.fill(); }
  }, [48, 188]));
  out.push(spriteSS('shrine', 240, 150, (ctx) => {
    paint(ctx, () => smoothPoly(ctx, [[20, 146], [30, 110], [60, 92], [180, 92], [210, 110], [220, 146]]), { base: '#B8B4CC', box: [20, 92, 200, 54], lw: 5, hl: 0.4 });
    paint(ctx, () => rrect(ctx, 70, 52, 100, 46, 12), { base: '#CFCBE0', box: [70, 52, 100, 46], lw: 4.5, hl: 0.5 });
    ctx.strokeStyle = '#6A6488'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(90, 75); ctx.lineTo(150, 75); ctx.stroke();
    for (const x of [48, 192]) { paint(ctx, () => rrect(ctx, x - 9, 30, 18, 72, 6), { base: '#CFCBE0', box: [x - 9, 30, 18, 72], lw: 3.5, hl: 0.4 }); glow(ctx, x, 26, 20, '#FFC85A', 0.8); flat(ctx, () => circle(ctx, x, 26, 8), '#FFE8A0', '#8A5A10', 2.5); }
    ctx.fillStyle = '#5BD14A'; for (let i = 0; i < 8; i++) { leafPath(ctx, 30 + i * 26, 144, 16, 5, -1.2 - (i % 3) * 0.4); ctx.fill(); }
  }, [120, 146]));
  out.push(spriteSS('lantern_big', 130, 150, (ctx) => lantern(ctx, 65, 80, 1.35, true)));
  out.push(spriteSS('lantern_dim', 130, 150, (ctx) => lantern(ctx, 65, 80, 1.35, false)));
  out.push(spriteSS('portal_ring', 160, 160, (ctx) => {
    glow(ctx, 80, 80, 80, '#B46AFF', 0.6);
    ctx.lineWidth = 12; ctx.strokeStyle = lin(ctx, 0, 0, 160, 160, [[0, '#FF8AE8'], [0.5, '#9A6AFF'], [1, '#4AD8FF']]); circle(ctx, 80, 80, 58); ctx.stroke();
    ctx.lineWidth = 3; ctx.strokeStyle = '#2A1650'; circle(ctx, 80, 80, 65); ctx.stroke(); circle(ctx, 80, 80, 51); ctx.stroke();
    for (let i = 0; i < 8; i++) { const a = i / 8 * Math.PI * 2; sparkle(ctx, 80 + Math.cos(a) * 58, 80 + Math.sin(a) * 58, 6, '#ffffff', 0.9); }
  }));
  out.push(spriteSS('portal_swirl', 120, 120, (ctx) => {
    for (let k = 0; k < 3; k++) { ctx.strokeStyle = rgba(['#E8D0FF', '#B48AFF', '#6AE0FF'][k], 0.8); ctx.lineWidth = 6 - k; ctx.beginPath(); for (let a = 0; a < Math.PI * 5; a += 0.1) { const r = 4 + a * 3.2; const x = 60 + Math.cos(a + k * 2.1) * r, y = 60 + Math.sin(a + k * 2.1) * r; a ? ctx.lineTo(x, y) : ctx.moveTo(x, y); } ctx.stroke(); }
  }));
  out.push(spriteSS('sign', 112, 120, (ctx) => {
    paint(ctx, () => rrect(ctx, 48, 60, 16, 58, 5), { base: '#8A5A34', box: [48, 60, 16, 58], lw: 3.5, hl: 0.3 });
    paint(ctx, () => rrect(ctx, 6, 6, 100, 70, 14), { base: '#D49A5A', box: [6, 6, 100, 70], lw: 4.5, hl: 0.45 });
    paint(ctx, () => rrect(ctx, 14, 14, 84, 54, 9), { base: '#F2DDB4', box: [14, 14, 84, 54], lw: 2.5, hl: 0.3, shadeAmt: 0.15 });
  }, [56, 118]));
  return out;
}

/** Hint icons drawn on signs (and reused in the UI). */
function hintIcons() {
  const col = '#5A3A1E';
  const arrow = (ctx, x, y, dir) => { ctx.save(); ctx.translate(x, y); ctx.scale(dir, 1); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(-14, -8); ctx.lineTo(2, -8); ctx.lineTo(2, -16); ctx.lineTo(16, 0); ctx.lineTo(2, 16); ctx.lineTo(2, 8); ctx.lineTo(-14, 8); ctx.closePath(); }, '#FF8A3A', col, 2.5); ctx.restore(); };
  const upArrow = (ctx, x, y, s = 1) => { ctx.save(); ctx.translate(x, y); ctx.scale(s, s); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(-8, 14); ctx.lineTo(-8, -2); ctx.lineTo(-16, -2); ctx.lineTo(0, -18); ctx.lineTo(16, -2); ctx.lineTo(8, -2); ctx.lineTo(8, 14); ctx.closePath(); }, '#3DB6F0', '#1A4A6A', 2.5); ctx.restore(); };
  const mk = (name, fn) => spriteSS('hint_' + name, 64, 64, fn);
  return [
    mk('move', (ctx) => { arrow(ctx, 18, 32, -1); arrow(ctx, 46, 32, 1); }),
    mk('jump', (ctx) => { upArrow(ctx, 32, 34, 1.2); }),
    mk('crate', (ctx) => { ctx.save(); ctx.translate(32, 22); ctx.scale(0.32, 0.32); ctx.translate(-64, -64); flat(ctx, () => rrect(ctx, 4, 4, 120, 120, 14), '#C88A4A', '#4A2A10', 8); ctx.restore(); upArrow(ctx, 32, 50, 0.7); }),
    mk('stomp', (ctx) => { ctx.save(); ctx.translate(32, 48); ctx.scale(0.34, 0.34); ctx.translate(-50, -60); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(14, 58); ctx.bezierCurveTo(14, 14, 88, 12, 90, 58); ctx.closePath(); }, '#5B4BD6', '#231a3a', 8); ctx.restore(); ctx.save(); ctx.translate(32, 14); ctx.rotate(Math.PI); upArrow(ctx, 0, 0, 0.6); ctx.restore(); }),
    mk('twirl', (ctx) => { ctx.strokeStyle = '#FF8A3A'; ctx.lineWidth = 5; ctx.lineCap = 'round'; ctx.beginPath(); ctx.arc(32, 32, 16, 0.3, Math.PI * 1.8); ctx.stroke(); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(44, 12); ctx.lineTo(52, 24); ctx.lineTo(38, 24); ctx.closePath(); }, '#FF8A3A', col, 2); sparkle(ctx, 32, 32, 7, '#FFD23A'); }),
    mk('gems', (ctx) => { ctx.save(); ctx.translate(32, 32); ctx.scale(0.62, 0.62); ctx.translate(-42, -44); flat(ctx, () => starPath(ctx, 42, 44, 5, 15, 34, -Math.PI / 2, 1), '#56E0F5', '#2A2A7A', 5); ctx.restore(); }),
    mk('checkpoint', (ctx) => { flat(ctx, () => rrect(ctx, 26, 8, 6, 50, 3), '#7A5A3A', col, 2); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(32, 10); ctx.lineTo(54, 18); ctx.lineTo(32, 26); ctx.closePath(); }, '#5BD14A', '#1F5A1A', 2.5); }),
    mk('lantern', (ctx) => { glow(ctx, 32, 34, 28, '#FFC85A', 0.9); flat(ctx, () => rrect(ctx, 20, 18, 24, 32, 8), '#FFD86A', '#8A5A10', 3); }),
    mk('walljump', (ctx) => { flat(ctx, () => rrect(ctx, 6, 4, 10, 56, 3), '#8C8A9E', '#3A384A', 2.5); flat(ctx, () => rrect(ctx, 48, 4, 10, 56, 3), '#8C8A9E', '#3A384A', 2.5); ctx.strokeStyle = '#FF8A3A'; ctx.lineWidth = 4; ctx.setLineDash([5, 4]); ctx.beginPath(); ctx.moveTo(18, 54); ctx.lineTo(44, 38); ctx.lineTo(20, 22); ctx.lineTo(44, 8); ctx.stroke(); }),
    mk('spring', (ctx) => { ctx.strokeStyle = '#6E7A8A'; ctx.lineWidth = 4; ctx.beginPath(); for (let i = 0; i < 4; i++) { ctx.moveTo(18, 50 - i * 6); ctx.lineTo(46, 48 - i * 6); } ctx.stroke(); flat(ctx, () => rrect(ctx, 12, 20, 40, 8, 4), '#FF5A6E', '#6A1020', 2.5); upArrow(ctx, 32, 10, 0.45); }),
    mk('oneway', (ctx) => { flat(ctx, () => rrect(ctx, 8, 34, 48, 10, 5), '#F4F4FF', '#6A6A8A', 2.5); upArrow(ctx, 32, 30, 0.7); }),
    mk('spark', (ctx) => { glow(ctx, 32, 32, 26, '#FFD23A', 0.8); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(38, 6); ctx.lineTo(18, 36); ctx.lineTo(30, 36); ctx.lineTo(24, 58); ctx.lineTo(46, 26); ctx.lineTo(34, 26); ctx.closePath(); }, '#FFE45A', '#8A5A10', 2.5); }),
    mk('leaf', (ctx) => { flat(ctx, () => leafPath(ctx, 6, 46, 52, 16, -0.5), '#43C98A', '#1F5A3A', 2.5); }),
    mk('pound', (ctx) => { ctx.save(); ctx.translate(32, 30); ctx.rotate(Math.PI); upArrow(ctx, 0, 0, 1.1); ctx.restore(); ctx.strokeStyle = '#FF8A3A'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(10, 58); ctx.lineTo(18, 50); ctx.moveTo(54, 58); ctx.lineTo(46, 50); ctx.stroke(); }),
    mk('spikes', (ctx) => { for (let i = 0; i < 3; i++) flat(ctx, () => { ctx.beginPath(); ctx.moveTo(8 + i * 16, 52); ctx.lineTo(16 + i * 16, 22); ctx.lineTo(24 + i * 16, 52); ctx.closePath(); }, '#D7DEE8', '#3A4250', 2.5); ctx.strokeStyle = '#E23A4A'; ctx.lineWidth = 5; ctx.beginPath(); ctx.moveTo(10, 10); ctx.lineTo(54, 58); ctx.stroke(); }),
    mk('movers', (ctx) => { flat(ctx, () => rrect(ctx, 14, 34, 36, 10, 4), '#C88A4A', '#4A2A10', 2.5); arrow(ctx, 10, 20, -0.6); arrow(ctx, 54, 20, 0.6); }),
    mk('crumble', (ctx) => { flat(ctx, () => rrect(ctx, 8, 18, 22, 18, 3), '#B89A6A', '#4A3A20', 2.5); flat(ctx, () => rrect(ctx, 34, 26, 22, 18, 3), '#B89A6A', '#4A3A20', 2.5); flat(ctx, () => rrect(ctx, 20, 44, 14, 10, 3), '#B89A6A', '#4A3A20', 2.5); }),
    mk('conveyor', (ctx) => { flat(ctx, () => rrect(ctx, 6, 30, 52, 16, 8), '#6E7A8A', '#2A3240', 2.5); arrow(ctx, 32, 16, 0.8); }),
    mk('saws', (ctx) => { ctx.beginPath(); for (let i = 0; i < 20; i++) { const a = i / 20 * Math.PI * 2, r = i % 2 ? 18 : 24; i ? ctx.lineTo(32 + Math.cos(a) * r, 32 + Math.sin(a) * r) : ctx.moveTo(32 + Math.cos(a) * r, 32 + Math.sin(a) * r); } ctx.closePath(); ctx.fillStyle = '#C8D2DE'; ctx.fill(); ctx.strokeStyle = '#3A4250'; ctx.lineWidth = 2.5; ctx.stroke(); }),
    mk('ice', (ctx) => { flat(ctx, () => rrect(ctx, 8, 30, 48, 16, 5), '#BDEBFF', '#3A7AA8', 2.5); sparkle(ctx, 44, 18, 9, '#ffffff'); }),
    mk('water', (ctx) => { flat(ctx, () => { ctx.beginPath(); ctx.moveTo(32, 6); ctx.bezierCurveTo(50, 30, 52, 56, 32, 58); ctx.bezierCurveTo(12, 56, 14, 30, 32, 6); ctx.closePath(); }, '#3DB6F0', '#1A4A6A', 2.5); }),
    mk('bounce', (ctx) => { flat(ctx, () => ellipse(ctx, 32, 44, 22, 10), '#FF8FC8', '#8A2A5A', 2.5); upArrow(ctx, 32, 20, 0.7); }),
    mk('lava', (ctx) => { glow(ctx, 32, 44, 26, '#FF6A1E', 0.8); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(4, 56); ctx.quadraticCurveTo(16, 40, 28, 50); ctx.quadraticCurveTo(40, 38, 60, 52); ctx.lineTo(60, 60); ctx.lineTo(4, 60); ctx.closePath(); }, '#FF8A2E', '#8A2A06', 2.5); }),
    mk('dark', (ctx) => { flat(ctx, () => { ctx.beginPath(); ctx.arc(32, 32, 20, 0.6, Math.PI * 2 - 0.6); ctx.arc(40, 32, 14, Math.PI * 2 - 0.9, 0.9, true); ctx.closePath(); }, '#E8E0FF', '#4A3A8A', 2.5); }),
    mk('geyser', (ctx) => { flat(ctx, () => ellipse(ctx, 32, 54, 20, 6), '#B8865A', '#4A2E1A', 2.5); upArrow(ctx, 32, 28, 0.9); }),
    mk('rocks', (ctx) => { flat(ctx, () => smoothPoly(ctx, [[14, 6], [50, 6], [36, 50], [28, 50]]), '#8C7A9E', '#3A2A4A', 2.5); ctx.save(); ctx.translate(32, 56); ctx.rotate(Math.PI); upArrow(ctx, 0, 0, 0.4); ctx.restore(); }),
  ];
}

function pets() {
  const out = [];
  for (const f of [0, 1]) {
    out.push(spriteSS('pet_firefly_' + f, 64, 64, (ctx) => {
      glow(ctx, 30, 40, 30, '#D8FF6A', 0.9);
      ctx.fillStyle = 'rgba(220,240,255,0.7)'; ellipse(ctx, 22, 22 + f * 4, 10, 6, -0.6 + f * 0.3); ctx.fill(); ellipse(ctx, 38, 22 + f * 4, 10, 6, 0.6 - f * 0.3); ctx.fill();
      paint(ctx, () => ellipse(ctx, 30, 30, 11, 10), { base: '#3A3A5A', box: [19, 20, 22, 20], lw: 3, hl: 0.4 });
      paint(ctx, () => ellipse(ctx, 30, 42, 10, 9), { base: '#E8FF6A', box: [20, 33, 20, 18], lw: 3, hl: 0.6 });
      ctx.fillStyle = '#fff'; circle(ctx, 34, 28, 3); ctx.fill(); ctx.fillStyle = '#111'; circle(ctx, 35, 28, 1.6); ctx.fill();
    }));
    out.push(spriteSS('pet_bot_' + f, 72, 72, (ctx) => {
      ctx.strokeStyle = '#6E7A8A'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(36, 16); ctx.lineTo(36, 6); ctx.stroke();
      ctx.fillStyle = 'rgba(200,230,255,0.6)'; ellipse(ctx, 36, 6, 18 - f * 6, 3); ctx.fill();
      paint(ctx, () => rrect(ctx, 12, 16, 48, 38, 14), { base: '#E8EEF6', box: [12, 16, 48, 38], lw: 3.5, hl: 0.5, gloss: true });
      ctx.fillStyle = '#1E2A3A'; rrect(ctx, 20, 24, 32, 18, 8); ctx.fill();
      ctx.fillStyle = '#5AF2FF'; circle(ctx, 30, 33, 4); ctx.fill(); circle(ctx, 42, 33, 4); ctx.fill();
      glow(ctx, 36, 62, 12, '#5AF2FF', 0.7 - f * 0.3);
    }));
    out.push(spriteSS('pet_owl_' + f, 72, 76, (ctx) => {
      const b = '#A87A52';
      if (f) { paint(ctx, () => ellipse(ctx, 14, 40, 12, 18, 0.5), { base: shade(b, -0.1), box: [2, 22, 24, 36], lw: 3, hl: 0.2 }); paint(ctx, () => ellipse(ctx, 58, 40, 12, 18, -0.5), { base: shade(b, -0.1), box: [46, 22, 24, 36], lw: 3, hl: 0.2 }); }
      paint(ctx, () => smoothPoly(ctx, [[36, 8], [54, 14], [60, 40], [54, 64], [36, 70], [18, 64], [12, 40], [18, 14]]), { base: b, box: [12, 8, 48, 62], lw: 3.5, hl: 0.4 });
      flat(ctx, () => ellipse(ctx, 36, 50, 14, 16), '#F2DDB4', null);
      eye(ctx, 27, 30, 8, 8, [0.3, 0], '#4A2A10'); eye(ctx, 45, 30, 8, 8, [0.3, 0], '#4A2A10');
      flat(ctx, () => smoothPoly(ctx, [[33, 38], [39, 38], [36, 45]]), '#FFB42E', '#6A3A06', 2);
    }));
    out.push(spriteSS('pet_dragon_' + f, 80, 76, (ctx) => {
      const g = '#5BD14A';
      paint(ctx, () => smoothPoly(ctx, [[40, 22], [26, 6 + f * 6], [16, 26]]), { base: '#8C6AE0', box: [16, 6, 24, 20], lw: 3, hl: 0.3 });
      paint(ctx, () => smoothPoly(ctx, [[56, 66], [70, 70], [76, 58]]), { base: g, box: [56, 58, 20, 12], lw: 3, hl: 0.3 });
      paint(ctx, () => ellipse(ctx, 42, 50, 22, 18), { base: g, box: [20, 32, 44, 36], lw: 3.5, hl: 0.4 });
      flat(ctx, () => ellipse(ctx, 42, 56, 14, 10), '#F6E27A', null);
      paint(ctx, () => circle(ctx, 50, 28, 17), { base: g, box: [33, 11, 34, 34], lw: 3.5, hl: 0.5 });
      eye(ctx, 56, 26, 6, 7, [0.5, 0], '#1a1020');
      ctx.fillStyle = '#FFF6B0'; for (const [x, y] of [[40, 12], [48, 10]]) { ctx.beginPath(); ctx.moveTo(x, y + 6); ctx.lineTo(x + 3, y - 4); ctx.lineTo(x + 6, y + 6); ctx.fill(); }
      ctx.fillStyle = '#FF8FA8'; ellipse(ctx, 62, 36, 4, 2.5); ctx.fill();
    }));
  }
  return out;
}

function effects() {
  return [
    sprite('fx_white', 8, 8, (ctx) => { ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, 8, 8); }),
    sprite('fx_glow', 128, 128, (ctx) => { ctx.fillStyle = rad(ctx, 64, 64, 0, 64, 64, 64, [[0, 'rgba(255,255,255,1)'], [0.25, 'rgba(255,255,255,0.55)'], [0.6, 'rgba(255,255,255,0.15)'], [1, 'rgba(255,255,255,0)']]); ctx.fillRect(0, 0, 128, 128); }),
    sprite('fx_circle', 64, 64, (ctx) => { ctx.fillStyle = '#fff'; circle(ctx, 32, 32, 30); ctx.fill(); }),
    sprite('fx_ring', 128, 128, (ctx) => { ctx.strokeStyle = '#fff'; ctx.lineWidth = 8; ctx.shadowColor = '#fff'; ctx.shadowBlur = 10; circle(ctx, 64, 64, 50); ctx.stroke(); }),
    sprite('fx_sparkle', 64, 64, (ctx) => { glow(ctx, 32, 32, 22, '#ffffff', 0.6); sparkle(ctx, 32, 32, 28, '#ffffff'); }),
    spriteSS('fx_dust', 64, 64, (ctx) => { for (const [x, y, r] of [[32, 36, 20], [20, 30, 13], [44, 28, 14], [30, 22, 12]]) { ctx.fillStyle = rad(ctx, x - r * 0.3, y - r * 0.3, 1, x, y, r, [[0, 'rgba(255,255,255,1)'], [1, 'rgba(225,225,235,0.9)']]); circle(ctx, x, y, r); ctx.fill(); } }),
    spriteSS('fx_smoke', 64, 64, (ctx) => { ctx.fillStyle = rad(ctx, 32, 32, 4, 32, 32, 30, [[0, 'rgba(255,255,255,0.9)'], [0.7, 'rgba(255,255,255,0.5)'], [1, 'rgba(255,255,255,0)']]); for (const [x, y, r] of [[32, 34, 22], [22, 26, 14], [42, 24, 15]]) { circle(ctx, x, y, r); ctx.fill(); } }),
    sprite('fx_confetti', 16, 24, (ctx) => { ctx.fillStyle = '#fff'; rrect(ctx, 1, 1, 14, 22, 3); ctx.fill(); }),
    spriteSS('fx_leaf', 40, 28, (ctx) => { flat(ctx, () => leafPath(ctx, 4, 14, 32, 10, 0), '#ffffff', null); ctx.strokeStyle = 'rgba(0,0,0,0.25)'; ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(6, 14); ctx.lineTo(34, 14); ctx.stroke(); }),
    spriteSS('fx_snow', 32, 32, (ctx) => { ctx.fillStyle = rad(ctx, 16, 16, 0, 16, 16, 14, [[0, 'rgba(255,255,255,1)'], [0.6, 'rgba(255,255,255,0.9)'], [1, 'rgba(255,255,255,0)']]); circle(ctx, 16, 16, 14); ctx.fill(); }),
    sprite('fx_rain', 8, 48, (ctx) => { ctx.fillStyle = lin(ctx, 0, 0, 0, 48, [[0, 'rgba(255,255,255,0)'], [1, 'rgba(255,255,255,0.9)']]); rrect(ctx, 2, 0, 4, 48, 2); ctx.fill(); }),
    spriteSS('fx_bubble', 40, 40, (ctx) => { ctx.strokeStyle = 'rgba(255,255,255,0.9)'; ctx.lineWidth = 3; circle(ctx, 20, 20, 15); ctx.stroke(); ctx.fillStyle = 'rgba(255,255,255,0.18)'; ctx.fill(); ctx.fillStyle = '#fff'; ellipse(ctx, 14, 13, 4, 3, -0.6); ctx.fill(); }),
    sprite('fx_ray', 64, 256, (ctx) => { ctx.fillStyle = lin(ctx, 0, 0, 64, 0, [[0, 'rgba(255,255,255,0)'], [0.5, 'rgba(255,255,255,1)'], [1, 'rgba(255,255,255,0)']]); ctx.fillRect(0, 0, 64, 256); ctx.globalCompositeOperation = 'destination-in'; ctx.fillStyle = lin(ctx, 0, 0, 0, 256, [[0, 'rgba(0,0,0,1)'], [1, 'rgba(0,0,0,0)']]); ctx.fillRect(0, 0, 64, 256); }),
    sprite('fx_vignette', 256, 256, (ctx) => { ctx.fillStyle = rad(ctx, 128, 128, 70, 128, 128, 182, [[0, 'rgba(0,0,0,0)'], [1, 'rgba(0,0,0,1)']]); ctx.fillRect(0, 0, 256, 256); }),
    (() => { const h = sprite('fx_hole', 256, 256, (ctx) => { ctx.fillStyle = rad(ctx, 128, 128, 26, 128, 128, 106, [[0, 'rgba(0,0,0,0)'], [0.5, 'rgba(0,0,0,0.3)'], [0.85, 'rgba(0,0,0,0.85)'], [1, 'rgba(0,0,0,1)']]); ctx.fillRect(0, 0, 256, 256); }); h.extrude = true; return h; })(),
    sprite('fx_star', 48, 48, (ctx) => { flat(ctx, () => starPath(ctx, 24, 25, 5, 9, 21, -Math.PI / 2, 1), '#ffffff', null); }),
    sprite('fx_streak', 128, 16, (ctx) => { ctx.fillStyle = lin(ctx, 0, 0, 128, 0, [[0, 'rgba(255,255,255,0)'], [1, 'rgba(255,255,255,1)']]); rrect(ctx, 0, 4, 128, 8, 4); ctx.fill(); }),
    sprite('fx_shadow', 128, 32, (ctx) => { ctx.fillStyle = rad(ctx, 64, 16, 0, 64, 16, 64, [[0, 'rgba(0,0,0,0.55)'], [1, 'rgba(0,0,0,0)']]); ctx.save(); ctx.scale(1, 0.25); ctx.fillStyle = rad(ctx, 64, 64, 0, 64, 64, 64, [[0, 'rgba(0,0,0,0.6)'], [1, 'rgba(0,0,0,0)']]); ctx.fillRect(0, 0, 128, 128); ctx.restore(); }),
    sprite('fx_ember', 24, 24, (ctx) => { glow(ctx, 12, 12, 12, '#ffffff', 1); }),
  ];
}

/** On-screen control buttons (drawn in GL for zero latency). */
function controls() {
  const btn = (name, icon) => spriteSS(name, 168, 168, (ctx) => {
    ctx.fillStyle = 'rgba(10,20,40,0.35)'; circle(ctx, 84, 90, 74); ctx.fill();
    ctx.fillStyle = rad(ctx, 70, 60, 6, 84, 84, 76, [[0, 'rgba(255,255,255,0.55)'], [0.7, 'rgba(255,255,255,0.22)'], [1, 'rgba(255,255,255,0.32)']]); circle(ctx, 84, 84, 74); ctx.fill();
    ctx.lineWidth = 5; ctx.strokeStyle = 'rgba(255,255,255,0.85)'; circle(ctx, 84, 84, 72); ctx.stroke();
    ctx.save(); ctx.translate(84, 84); icon(ctx); ctx.restore();
  });
  const ico = (ctx, path) => { path(); ctx.fillStyle = '#ffffff'; ctx.fill(); ctx.lineWidth = 5; ctx.strokeStyle = 'rgba(20,30,60,0.55)'; ctx.lineJoin = 'round'; ctx.stroke(); };
  return [
    btn('btn_left', (ctx) => ico(ctx, () => { ctx.beginPath(); ctx.moveTo(-28, 0); ctx.lineTo(12, -32); ctx.lineTo(12, 32); ctx.closePath(); })),
    btn('btn_right', (ctx) => ico(ctx, () => { ctx.beginPath(); ctx.moveTo(28, 0); ctx.lineTo(-12, -32); ctx.lineTo(-12, 32); ctx.closePath(); })),
    btn('btn_jump', (ctx) => ico(ctx, () => { ctx.beginPath(); ctx.moveTo(0, -34); ctx.lineTo(30, 4); ctx.lineTo(12, 4); ctx.lineTo(12, 30); ctx.lineTo(-12, 30); ctx.lineTo(-12, 4); ctx.lineTo(-30, 4); ctx.closePath(); })),
    btn('btn_action', (ctx) => { ico(ctx, () => starPath(ctx, 0, 2, 5, 14, 32, -Math.PI / 2, 1)); }),
    btn('btn_pound', (ctx) => ico(ctx, () => { ctx.beginPath(); ctx.moveTo(0, 34); ctx.lineTo(30, -4); ctx.lineTo(12, -4); ctx.lineTo(12, -30); ctx.lineTo(-12, -30); ctx.lineTo(-12, -4); ctx.lineTo(-30, -4); ctx.closePath(); })),
    btn('btn_throw', (ctx) => { ctx.save(); ctx.scale(1.3, 1.3); ctx.translate(-22, -22); powerups().find(p => p.name === 'proj_acorn'); paint(ctx, () => ellipse(ctx, 22, 25, 12, 13), { base: '#E8A23A', box: [10, 12, 24, 26], lw: 3, hl: 0.6 }); paint(ctx, () => { ctx.beginPath(); ctx.moveTo(7, 19); ctx.quadraticCurveTo(22, 4, 37, 19); ctx.quadraticCurveTo(22, 24, 7, 19); ctx.closePath(); }, { base: '#7A4A1E', box: [7, 6, 30, 16], lw: 2.5, hl: 0.3 }); ctx.restore(); }),
  ];
}

function allItems() { return [...collectibles(), ...powerups(), ...levelObjects(), ...hintIcons(), ...pets(), ...effects(), ...controls()]; }
