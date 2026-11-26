// Ten original bosses, one per realm. Facing LEFT. Frames: _a idle, _b attack.
'use strict';

function bossEyes(ctx, x1, y1, x2, y2, r, iris, attack) {
  eye(ctx, x1, y1, r, r * 1.05, [-0.6, attack ? 0.3 : 0.1], iris);
  eye(ctx, x2, y2, r, r * 1.05, [-0.6, attack ? 0.3 : 0.1], iris);
  ctx.strokeStyle = '#140a14'; ctx.lineWidth = 7; ctx.lineCap = 'round';
  ctx.beginPath(); ctx.moveTo(x1 - r * 1.1, y1 - r * 1.3); ctx.lineTo(x1 + r * 0.9, y1 - r * (attack ? 0.4 : 0.7)); ctx.stroke();
  ctx.beginPath(); ctx.moveTo(x2 + r * 1.1, y2 - r * 1.3); ctx.lineTo(x2 - r * 0.9, y2 - r * (attack ? 0.4 : 0.7)); ctx.stroke();
}
function stubLegs(ctx, xs, y, w, h, c) { for (const x of xs) paint(ctx, () => rrect(ctx, x - w / 2, y, w, h, w * 0.4), { base: shade(c, -0.15), box: [x - w / 2, y, w, h], lw: 5, hl: 0.25 }); }

function bossDraw(key, ctx, atk) {
  const W = 320, H = 300;
  switch (key) {
    case 'meadow': { // Thornback Boar
      const c = '#9A5A3A';
      stubLegs(ctx, [90, 150, 210, 260], 230, 36, 64, c);
      paint(ctx, () => smoothPoly(ctx, [[40, 200], [52, 120], [120, 70], [220, 66], [290, 110], [306, 190], [270, 246], [120, 252]]), { base: c, box: [40, 66, 266, 186], lw: 6, hl: 0.4 });
      for (let i = 0; i < 6; i++) { const x = 130 + i * 28, y = 76 + Math.abs(i - 2.5) * 5; paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x - 12, y + 12); ctx.lineTo(x + 2, y - 40 - (i % 2) * 10); ctx.lineTo(x + 14, y + 12); ctx.closePath(); }, { base: '#5BAA3A', box: [x - 12, y - 50, 26, 62], lw: 4, hl: 0.4 }); }
      paint(ctx, () => ellipse(ctx, 70, 170, 58, 52), { base: shade(c, 0.08), box: [12, 118, 116, 104], lw: 6, hl: 0.45 });
      paint(ctx, () => ellipse(ctx, 34, 186, 26, 20), { base: '#E8A08A', box: [8, 166, 52, 40], lw: 5, hl: 0.4 });
      ctx.fillStyle = '#4A1A1A'; ellipse(ctx, 26, 186, 5, 7); ctx.fill(); ellipse(ctx, 42, 186, 5, 7); ctx.fill();
      for (const [x, d] of [[52, -1], [76, 1]]) paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x, 206); ctx.quadraticCurveTo(x - 18 * d, 216, x - 10 * d, atk ? 176 : 186); ctx.lineTo(x + 6, 204); ctx.closePath(); }, { base: '#FFF4DC', box: [x - 20, 176, 30, 40], lw: 3.5, hl: 0.5 });
      bossEyes(ctx, 58, 140, 96, 142, 13, '#5A1A0A', atk);
      paint(ctx, () => smoothPoly(ctx, [[90, 112], [112, 80], [124, 116]]), { base: c, box: [90, 80, 34, 36], lw: 4, hl: 0.3 });
      break;
    }
    case 'forest': { // Old Mossjaw: walking stump
      const c = '#8A5A34';
      for (const [x, a] of [[80, -0.4], [150, 0], [230, 0.3]]) { ctx.save(); ctx.translate(x, 250); ctx.rotate(a); paint(ctx, () => smoothPoly(ctx, [[-16, -10], [16, -10], [22, 40], [-22, 44]]), { base: shade(c, -0.15), box: [-22, -10, 44, 54], lw: 5, hl: 0.2 }); ctx.restore(); }
      paint(ctx, () => rrect(ctx, 50, 60, 230, 200, 50), { base: c, box: [50, 60, 230, 200], lw: 6, hl: 0.35 });
      ctx.save(); rrect(ctx, 50, 60, 230, 200, 50); ctx.clip(); ctx.strokeStyle = rgba(outlineOf(c), 0.4); ctx.lineWidth = 4; for (let x = 70; x < 280; x += 26) { ctx.beginPath(); ctx.moveTo(x, 60); ctx.bezierCurveTo(x + 10, 140, x - 10, 200, x + 6, 260); ctx.stroke(); } ctx.restore();
      paint(ctx, () => smoothPoly(ctx, [[40, 90], [80, 40], [160, 24], [250, 34], [296, 80], [270, 100], [160, 84], [60, 104]]), { base: '#4FA83A', box: [40, 24, 256, 80], lw: 5, hl: 0.45 });
      ctx.fillStyle = '#2A1408'; const jaw = atk ? 46 : 22; rrect(ctx, 70, 170, 130, jaw, 14); ctx.fill();
      ctx.fillStyle = '#F2E6C8'; for (let x = 78; x < 196; x += 20) { ctx.beginPath(); ctx.moveTo(x, 170); ctx.lineTo(x + 8, 182); ctx.lineTo(x + 16, 170); ctx.fill(); }
      glow(ctx, 92, 132, 28, '#B8FF6A', 0.7); glow(ctx, 160, 132, 28, '#B8FF6A', 0.7);
      flat(ctx, () => ellipse(ctx, 92, 132, 14, 16), '#E8FFB0', '#1A3A0A', 4); flat(ctx, () => ellipse(ctx, 160, 132, 14, 16), '#E8FFB0', '#1A3A0A', 4);
      ctx.fillStyle = '#1A3A0A'; circle(ctx, 88, 134, 6); ctx.fill(); circle(ctx, 156, 134, 6); ctx.fill();
      break;
    }
    case 'caves': { // Prism Crab
      const c = '#7A5AC8';
      ctx.strokeStyle = outlineOf(c); ctx.lineWidth = 12; ctx.lineCap = 'round';
      for (const [x, d] of [[110, -1], [150, -1], [200, 1], [240, 1]]) { ctx.beginPath(); ctx.moveTo(x, 200); ctx.lineTo(x + d * 26, 240); ctx.lineTo(x + d * 30, 290); ctx.stroke(); }
      ctx.strokeStyle = c; ctx.lineWidth = 7; for (const [x, d] of [[110, -1], [150, -1], [200, 1], [240, 1]]) { ctx.beginPath(); ctx.moveTo(x, 200); ctx.lineTo(x + d * 26, 240); ctx.lineTo(x + d * 30, 290); ctx.stroke(); }
      paint(ctx, () => ellipse(ctx, 180, 180, 110, 64), { base: c, box: [70, 116, 220, 128], lw: 6, hl: 0.5, gloss: true });
      for (const [x, h, col] of [[140, 90, '#5AF2FF'], [180, 120, '#FF8AE8'], [222, 86, '#5AF2FF'], [254, 60, '#B8FF6A']]) { glow(ctx, x, 140 - h * 0.4, 40, col, 0.5); paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x - 18, 140); ctx.lineTo(x - 6, 140 - h); ctx.lineTo(x + 6, 140 - h - 10); ctx.lineTo(x + 18, 140); ctx.closePath(); }, { base: col, box: [x - 18, 140 - h - 10, 36, h + 10], lw: 4, hl: 0.6 }); }
      const claw = (x, y, open) => { paint(ctx, () => ellipse(ctx, x, y, 44, 34), { base: shade(c, 0.1), box: [x - 44, y - 34, 88, 68], lw: 5, hl: 0.5 }); ctx.fillStyle = '#1a1030'; ctx.beginPath(); ctx.moveTo(x - 46, y); ctx.lineTo(x - 6, y - (open ? 18 : 4)); ctx.lineTo(x - 6, y + (open ? 18 : 4)); ctx.closePath(); ctx.fill(); };
      claw(50, atk ? 120 : 160, atk); claw(80, atk ? 210 : 200, false);
      ctx.strokeStyle = outlineOf(c); ctx.lineWidth = 6; ctx.beginPath(); ctx.moveTo(120, 140); ctx.lineTo(116, 96); ctx.moveTo(150, 132); ctx.lineTo(152, 92); ctx.stroke();
      flat(ctx, () => circle(ctx, 116, 92, 16), '#ffffff', '#1a1030', 4); flat(ctx, () => circle(ctx, 152, 88, 16), '#ffffff', '#1a1030', 4);
      ctx.fillStyle = '#1a1030'; circle(ctx, 110, 94, 7); ctx.fill(); circle(ctx, 146, 90, 7); ctx.fill();
      break;
    }
    case 'desert': { // Sandscale Serpent
      const c = '#3DB89A';
      for (let i = 5; i >= 0; i--) { const x = 280 - i * 8 - Math.sin(i) * 20, y = 270 - i * 28; paint(ctx, () => ellipse(ctx, x - i * 14, y, 56 - i * 2, 36), { base: i % 2 ? c : shade(c, 0.1), box: [x - i * 14 - 56, y - 36, 112, 72], lw: 5, hl: 0.35 }); }
      paint(ctx, () => smoothPoly(ctx, [[150, 70], [210, 40], [250, 60], [220, 100]]), { base: '#FFB84A', box: [150, 40, 100, 60], lw: 4, hl: 0.4 });
      paint(ctx, () => smoothPoly(ctx, [[30, 120], [60, 70], [140, 50], [200, 80], [210, 140], [150, 170], [60, 164]]), { base: c, box: [30, 50, 180, 120], lw: 6, hl: 0.45 });
      ctx.fillStyle = shade(c, 0.35); for (let i = 0; i < 5; i++) { ellipse(ctx, 120 + i * 16, 70 + (i % 2) * 10, 9, 6); ctx.fill(); }
      if (atk) { ctx.fillStyle = '#4A0A1A'; smoothPoly(ctx, [[34, 130], [80, 130], [110, 160], [50, 170]]); ctx.fill(); ctx.fillStyle = '#fff'; ctx.beginPath(); ctx.moveTo(50, 132); ctx.lineTo(56, 150); ctx.lineTo(62, 132); ctx.fill(); }
      ctx.strokeStyle = '#E23A4A'; ctx.lineWidth = 5; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(34, 138); ctx.lineTo(4, atk ? 150 : 144); ctx.moveTo(14, 146); ctx.lineTo(4, 136); ctx.stroke();
      bossEyes(ctx, 86, 100, 126, 96, 12, '#8A5A06', atk);
      break;
    }
    case 'frost': { // Blizzard Yeti
      const c = '#EAF4FF';
      stubLegs(ctx, [120, 220], 220, 56, 76, '#C8DCF0');
      paint(ctx, () => smoothPoly(ctx, [[70, 230], [60, 140], [100, 70], [170, 44], [240, 70], [280, 140], [270, 230], [170, 250]]), { base: c, box: [60, 44, 220, 206], lw: 6, hl: 0.35 });
      ctx.save(); smoothPoly(ctx, [[70, 230], [60, 140], [100, 70], [170, 44], [240, 70], [280, 140], [270, 230], [170, 250]]); ctx.clip(); ctx.strokeStyle = 'rgba(140,170,210,0.5)'; ctx.lineWidth = 3; for (let i = 0; i < 18; i++) { const x = 70 + (i * 37) % 200, y = 80 + (i * 53) % 160; ctx.beginPath(); ctx.moveTo(x, y); ctx.quadraticCurveTo(x + 6, y + 8, x + 2, y + 16); ctx.stroke(); } ctx.restore();
      paint(ctx, () => ellipse(ctx, 140, 130, 62, 50), { base: '#7FB2DE', box: [78, 80, 124, 100], lw: 5, hl: 0.35 });
      for (const [x, d] of [[96, -1], [196, 1]]) paint(ctx, () => { ctx.beginPath(); ctx.moveTo(x, 70); ctx.quadraticCurveTo(x + d * 40, 40, x + d * 30, 4); ctx.quadraticCurveTo(x + d * 10, 40, x - d * 14, 62); ctx.closePath(); }, { base: '#C8D2DE', box: [x - 40, 4, 80, 70], lw: 4, hl: 0.5 });
      bossEyes(ctx, 118, 118, 160, 118, 13, '#1A4A8A', atk);
      ctx.fillStyle = '#2A1A3A'; if (atk) { rrect(ctx, 110, 148, 60, 26, 12); ctx.fill(); ctx.fillStyle = '#fff'; ctx.fillRect(116, 148, 10, 8); ctx.fillRect(154, 148, 10, 8); } else { rrect(ctx, 118, 152, 44, 10, 5); ctx.fill(); }
      paint(ctx, () => ellipse(ctx, 60, atk ? 120 : 180, 30, 38), { base: c, box: [30, 82, 60, 136], lw: 5, hl: 0.3 });
      break;
    }
    case 'lagoon': { // Captain Clawde (lobster captain)
      const c = '#E2483A';
      ctx.strokeStyle = outlineOf(c); ctx.lineWidth = 10; ctx.lineCap = 'round'; for (const x of [150, 190, 230]) { ctx.beginPath(); ctx.moveTo(x, 220); ctx.lineTo(x + 10, 292); ctx.stroke(); }
      paint(ctx, () => smoothPoly(ctx, [[110, 240], [100, 150], [140, 100], [210, 96], [256, 140], [290, 230], [210, 256]]), { base: c, box: [100, 96, 190, 160], lw: 6, hl: 0.45 });
      ctx.strokeStyle = rgba(outlineOf(c), 0.45); ctx.lineWidth = 4; for (let y = 150; y < 250; y += 24) { ctx.beginPath(); ctx.moveTo(110, y); ctx.quadraticCurveTo(190, y + 10, 280, y); ctx.stroke(); }
      const claw = (x, y, open) => { paint(ctx, () => ellipse(ctx, x, y, 50, 36, -0.3), { base: shade(c, 0.05), box: [x - 50, y - 36, 100, 72], lw: 5, hl: 0.5 }); ctx.fillStyle = '#3A0A0A'; ctx.beginPath(); ctx.moveTo(x - 52, y - 6); ctx.lineTo(x - 4, y - (open ? 22 : 6)); ctx.lineTo(x - 4, y + (open ? 14 : 2)); ctx.closePath(); ctx.fill(); };
      claw(64, atk ? 110 : 170, atk); claw(80, 220, false);
      bossEyes(ctx, 150, 136, 192, 132, 13, '#2A1A0A', atk);
      paint(ctx, () => smoothPoly(ctx, [[110, 104], [140, 60], [230, 56], [262, 100], [186, 90]]), { base: '#2A2230', box: [110, 56, 152, 48], lw: 5, hl: 0.3 });
      ctx.strokeStyle = '#E8C15A'; ctx.lineWidth = 4; ctx.beginPath(); ctx.moveTo(120, 98); ctx.quadraticCurveTo(186, 84, 252, 96); ctx.stroke();
      flat(ctx, () => circle(ctx, 186, 76, 11), '#F2F2F2', '#2A2230', 3);
      ctx.strokeStyle = outlineOf(c); ctx.lineWidth = 4; ctx.beginPath(); ctx.moveTo(150, 110); ctx.quadraticCurveTo(110, 40, 60, 30); ctx.moveTo(176, 106); ctx.quadraticCurveTo(160, 30, 120, 10); ctx.stroke();
      break;
    }
    case 'candy': { // Jellybop Queen
      const c = '#FF7AC0';
      glow(ctx, 160, 170, 160, c, 0.35);
      const body = () => { ctx.beginPath(); ctx.moveTo(40, 280); ctx.bezierCurveTo(30, 100, 290, 100, 280, 280); for (let i = 0; i < 6; i++) { const x0 = 280 - i * 40; ctx.quadraticCurveTo(x0 - 20, 296 - (atk ? 14 : 0), x0 - 40, 280); } ctx.closePath(); };
      ctx.globalAlpha = 0.92; paint(ctx, body, { base: c, box: [30, 110, 260, 180], lw: 6, hl: 0.65, gloss: true }); ctx.globalAlpha = 1;
      ctx.fillStyle = 'rgba(255,255,255,0.4)'; for (const [x, y, r] of [[110, 230, 12], [220, 210, 9], [170, 260, 7]]) { circle(ctx, x, y, r); ctx.fill(); }
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(100, 130); ctx.lineTo(96, 70); ctx.lineTo(130, 100); ctx.lineTo(160, 50); ctx.lineTo(190, 100); ctx.lineTo(224, 70); ctx.lineTo(220, 130); ctx.closePath(); }, { base: '#F6C431', box: [96, 50, 128, 80], lw: 5, hl: 0.6, gloss: true });
      for (const [x, cc] of [[130, '#5AC8FF'], [160, '#E23A4A'], [190, '#8AE85A']]) flat(ctx, () => circle(ctx, x, 116, 8), cc, '#6A4808', 3);
      bossEyes(ctx, 126, 180, 184, 180, 16, '#5A0A3A', atk);
      ctx.fillStyle = '#5A0A3A'; if (atk) { ellipse(ctx, 156, 226, 30, 18); ctx.fill(); } else { ctx.strokeStyle = '#5A0A3A'; ctx.lineWidth = 5; ctx.beginPath(); ctx.arc(156, 214, 18, 0.3, Math.PI - 0.3); ctx.stroke(); }
      break;
    }
    case 'volcano': { // Magma Golem
      const c = '#3A2E36';
      glow(ctx, 160, 160, 170, '#FF5A1E', 0.35);
      stubLegs(ctx, [110, 220], 230, 60, 66, c);
      paint(ctx, () => smoothPoly(ctx, [[60, 240], [50, 150], [90, 70], [170, 40], [260, 70], [290, 160], [280, 240], [170, 256]]), { base: c, box: [50, 40, 240, 216], lw: 6, hl: 0.3 });
      ctx.save(); ctx.globalCompositeOperation = 'lighter'; ctx.strokeStyle = 'rgba(255,130,40,0.95)'; ctx.lineWidth = 6; ctx.lineCap = 'round';
      for (const pts of [[[120, 60], [140, 110], [118, 150], [150, 200]], [[230, 70], [210, 120], [240, 170]], [[90, 180], [130, 210], [120, 240]]]) { ctx.beginPath(); pts.forEach((p, i) => i ? ctx.lineTo(p[0], p[1]) : ctx.moveTo(p[0], p[1])); ctx.stroke(); }
      ctx.restore();
      glow(ctx, 110, 120, 30, '#FFD23A', 1); glow(ctx, 160, 116, 30, '#FFD23A', 1);
      flat(ctx, () => ellipse(ctx, 110, 120, 14, 10), '#FFF6B0', '#8A2A06', 3); flat(ctx, () => ellipse(ctx, 160, 116, 14, 10), '#FFF6B0', '#8A2A06', 3);
      ctx.fillStyle = atk ? '#FF8A2E' : '#1a0a06'; rrect(ctx, 100, 160, 70, atk ? 34 : 14, 8); ctx.fill();
      paint(ctx, () => ellipse(ctx, 40, atk ? 110 : 170, 36, 44), { base: shade(c, 0.1), box: [4, 66, 72, 148], lw: 5, hl: 0.3 });
      break;
    }
    case 'grove': { // Gloom Owl
      const c = '#4A3A7A';
      glow(ctx, 160, 150, 160, '#9A6AFF', 0.4);
      paint(ctx, () => ellipse(ctx, 60, atk ? 110 : 170, 50, 80, atk ? -0.9 : 0.2), { base: shade(c, -0.1), box: [10, 60, 100, 200], lw: 5, hl: 0.2 });
      paint(ctx, () => ellipse(ctx, 270, 170, 44, 76, -0.2), { base: shade(c, -0.1), box: [226, 94, 88, 152], lw: 5, hl: 0.2 });
      paint(ctx, () => smoothPoly(ctx, [[90, 260], [70, 160], [90, 80], [160, 50], [230, 80], [250, 160], [230, 260], [160, 280]]), { base: c, box: [70, 50, 180, 230], lw: 6, hl: 0.4 });
      paint(ctx, () => smoothPoly(ctx, [[96, 70], [100, 20], [130, 60]]), { base: c, box: [96, 20, 34, 50], lw: 5, hl: 0.3 });
      paint(ctx, () => smoothPoly(ctx, [[190, 60], [220, 20], [224, 70]]), { base: c, box: [190, 20, 34, 50], lw: 5, hl: 0.3 });
      flat(ctx, () => ellipse(ctx, 160, 200, 54, 60), '#7A6AAE', null);
      ctx.strokeStyle = 'rgba(40,30,70,0.5)'; ctx.lineWidth = 3; for (let y = 170; y < 250; y += 18) { ctx.beginPath(); ctx.arc(140, y, 10, 0.2, Math.PI - 0.2); ctx.arc(180, y, 10, 0.2, Math.PI - 0.2); ctx.stroke(); }
      for (const x of [126, 194]) { flat(ctx, () => circle(ctx, x, 120, 32), '#2A1A4A', null); glow(ctx, x, 120, 34, '#7CF5FF', atk ? 1 : 0.7); flat(ctx, () => circle(ctx, x, 120, 18), '#CFFBFF', '#1A3A4A', 3); ctx.fillStyle = '#0A1A2A'; ellipse(ctx, x - 4, 122, 6, atk ? 14 : 9); ctx.fill(); }
      flat(ctx, () => smoothPoly(ctx, [[150, 146], [170, 146], [160, 172]]), '#FFB42E', '#6A3A06', 3);
      break;
    }
    case 'clockwork': { // Gearmind
      const c = '#8E9AAA';
      stubLegs(ctx, [120, 210], 236, 44, 60, '#5A6470');
      paint(ctx, () => rrect(ctx, 80, 150, 170, 100, 24), { base: c, box: [80, 150, 170, 100], lw: 6, hl: 0.45 });
      flat(ctx, () => rrect(ctx, 130, 176, 70, 44, 10), '#2A3240', '#1A1E26', 4);
      for (let i = 0; i < 3; i++) { glow(ctx, 148 + i * 18, 198, 10, ['#FF5A6E', '#FFD23A', '#5BD14A'][i], 0.9); }
      const gear = (cx, cy, rr, n) => { ctx.beginPath(); for (let i = 0; i < n * 2; i++) { const a = i / (n * 2) * Math.PI * 2 + (atk ? 0.2 : 0), q = (i % 2) ? rr : rr * 0.8; i ? ctx.lineTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q) : ctx.moveTo(cx + Math.cos(a) * q, cy + Math.sin(a) * q); } ctx.closePath(); };
      paint(ctx, () => gear(166, 90, 76, 12), { base: '#D9A441', box: [90, 14, 152, 152], lw: 6, hl: 0.5 });
      flat(ctx, () => circle(ctx, 160, 92, 40), '#1E2A3A', '#0A0E14', 5);
      glow(ctx, 154, 92, 34, atk ? '#FF3A2E' : '#5AF2FF', 1); flat(ctx, () => circle(ctx, 154, 92, 16), atk ? '#FFB0A0' : '#CFFBFF', null);
      paint(ctx, () => rrect(ctx, 30, atk ? 120 : 170, 60, 28, 12), { base: c, box: [30, 120, 60, 28], lw: 5, hl: 0.4 });
      paint(ctx, () => circle(ctx, 30, atk ? 134 : 184, 20), { base: '#5A6470', box: [10, 114, 40, 40], lw: 5, hl: 0.4 });
      break;
    }
  }
}

function bossSprites(key) {
  return [spriteSS(`${key}_boss_a`, 320, 300, (ctx) => bossDraw(key, ctx, false), [160, 296]), spriteSS(`${key}_boss_b`, 320, 300, (ctx) => bossDraw(key, ctx, true), [160, 296])];
}
