// Original enemies of the Gloom. All face LEFT by default; the engine mirrors them when walking right.
'use strict';

function angryEyes(ctx, x1, y1, x2, y2, r, look = -0.5, brow = '#1a1020') {
  eye(ctx, x1, y1, r, r * 1.1, [look, 0.2], '#2a1830');
  eye(ctx, x2, y2, r, r * 1.1, [look, 0.2], '#2a1830');
  ctx.strokeStyle = brow; ctx.lineWidth = 3.4; ctx.lineCap = 'round';
  ctx.beginPath(); ctx.moveTo(x1 - r, y1 - r * 1.2); ctx.lineTo(x1 + r * 0.8, y1 - r * 0.6); ctx.stroke();
  ctx.beginPath(); ctx.moveTo(x2 + r, y2 - r * 1.2); ctx.lineTo(x2 - r * 0.8, y2 - r * 0.6); ctx.stroke();
}

function enemyBumbleen() {
  const shell = '#5B4BD6';
  const legs = (ctx, ph) => {
    ctx.strokeStyle = '#231a3a'; ctx.lineWidth = 5; ctx.lineCap = 'round';
    for (let i = 0; i < 3; i++) { const x = 30 + i * 18, o = (i % 2 === ph) ? 5 : -5; ctx.beginPath(); ctx.moveTo(x, 62); ctx.lineTo(x + o, 76); ctx.stroke(); }
  };
  const body = (ctx, ph) => {
    legs(ctx, ph);
    paint(ctx, () => { ctx.beginPath(); ctx.ellipse(50, 56, 38, 14, 0, 0, Math.PI * 2); }, { base: '#2E2450', box: [12, 42, 76, 28], lw: 3.5, hl: 0.1 });
    const dome = () => { ctx.beginPath(); ctx.moveTo(14, 58); ctx.bezierCurveTo(14, 14, 88, 12, 90, 58); ctx.closePath(); };
    paint(ctx, dome, { base: shell, box: [14, 18, 76, 40], lw: 4, hl: 0.55, gloss: true });
    ctx.strokeStyle = shade(shell, -0.45); ctx.lineWidth = 2.5; ctx.beginPath(); ctx.moveTo(54, 22); ctx.lineTo(56, 57); ctx.stroke();
    ctx.fillStyle = shade(shell, 0.45); circle(ctx, 40, 36, 6); ctx.fill(); circle(ctx, 70, 38, 5); ctx.fill();
    // head
    paint(ctx, () => circle(ctx, 18, 52, 15), { base: '#2E2450', box: [3, 37, 30, 30], lw: 3.5, hl: 0.35 });
    ctx.strokeStyle = '#2E2450'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(12, 40); ctx.quadraticCurveTo(4, 26, 10, 20); ctx.moveTo(20, 38); ctx.quadraticCurveTo(22, 24, 30, 20); ctx.stroke();
    ctx.fillStyle = '#FFCB45'; circle(ctx, 10, 20, 3.5); ctx.fill(); circle(ctx, 30, 20, 3.5); ctx.fill();
    angryEyes(ctx, 12, 52, 24, 52, 5.5);
  };
  return [
    spriteSS('en_bumbleen_a', 96, 80, (ctx) => body(ctx, 0), [50, 76]),
    spriteSS('en_bumbleen_b', 96, 80, (ctx) => body(ctx, 1), [50, 76]),
    spriteSS('en_bumbleen_flat', 96, 40, (ctx) => {
      paint(ctx, () => { ctx.beginPath(); ctx.ellipse(48, 28, 42, 10, 0, 0, Math.PI * 2); }, { base: shell, box: [6, 18, 84, 20], lw: 3.5, hl: 0.4 });
      ctx.strokeStyle = '#1a1020'; ctx.lineWidth = 2.6; for (const x of [34, 56]) { ctx.beginPath(); ctx.moveTo(x - 4, 22); ctx.lineTo(x + 4, 30); ctx.moveTo(x + 4, 22); ctx.lineTo(x - 4, 30); ctx.stroke(); }
    }, [48, 38]),
  ];
}

function enemySpikeshell() {
  const body = (ctx, stretch) => {
    paint(ctx, () => smoothPoly(ctx, [[8 - stretch, 76], [6 - stretch, 60], [16 - stretch, 48], [30, 56], [70, 66], [92, 72], [92, 78]]), { base: '#7AD18A', box: [6, 48, 86, 30], lw: 3.5, hl: 0.4 });
    ctx.strokeStyle = '#3E7A4A'; ctx.lineWidth = 3; ctx.lineCap = 'round';
    ctx.beginPath(); ctx.moveTo(14 - stretch, 52); ctx.lineTo(8 - stretch, 30); ctx.moveTo(22 - stretch, 52); ctx.lineTo(24 - stretch, 30); ctx.stroke();
    flat(ctx, () => circle(ctx, 8 - stretch, 28, 6.5), '#ffffff', '#2a1a12', 2); ctx.fillStyle = '#1a1020'; circle(ctx, 6 - stretch, 29, 3); ctx.fill();
    flat(ctx, () => circle(ctx, 24 - stretch, 28, 6.5), '#ffffff', '#2a1a12', 2); ctx.fillStyle = '#1a1020'; circle(ctx, 22 - stretch, 29, 3); ctx.fill();
    // shell
    const sc = [58, 46];
    paint(ctx, () => circle(ctx, sc[0], sc[1], 28), { base: '#C0476A', box: [30, 18, 56, 56], lw: 4, hl: 0.45, gloss: true });
    ctx.strokeStyle = '#6E1E3A'; ctx.lineWidth = 3; ctx.beginPath();
    for (let a = 0; a < Math.PI * 4.2; a += 0.1) { const r = 24 - a * 1.7; const x = sc[0] + Math.cos(a) * r, y = sc[1] + Math.sin(a) * r; a ? ctx.lineTo(x, y) : ctx.moveTo(x, y); } ctx.stroke();
    // spikes
    for (const a of [-2.6, -2.0, -1.4, -0.8, -0.2]) {
      const bx = sc[0] + Math.cos(a) * 26, by = sc[1] + Math.sin(a) * 26, tx = sc[0] + Math.cos(a) * 42, ty = sc[1] + Math.sin(a) * 42;
      const nx = -Math.sin(a) * 6, ny = Math.cos(a) * 6;
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(bx + nx, by + ny); ctx.lineTo(tx, ty); ctx.lineTo(bx - nx, by - ny); ctx.closePath(); }, { base: '#D7DEE8', box: [Math.min(bx, tx) - 6, Math.min(by, ty) - 6, 14, 14], lw: 2.5, hl: 0.6 });
    }
  };
  return [
    spriteSS('en_spikeshell_a', 100, 82, (ctx) => body(ctx, 0), [52, 78]),
    spriteSS('en_spikeshell_b', 100, 82, (ctx) => body(ctx, 4), [52, 78]),
  ];
}

function enemyHopper() {
  const base = '#4CBF5A';
  const frog = (ctx, jump) => {
    if (jump) {
      ctx.strokeStyle = outlineOf(base); ctx.lineWidth = 9; ctx.lineCap = 'round';
      ctx.beginPath(); ctx.moveTo(60, 60); ctx.lineTo(80, 84); ctx.moveTo(40, 60); ctx.lineTo(54, 86); ctx.stroke();
      ctx.strokeStyle = base; ctx.lineWidth = 5; ctx.beginPath(); ctx.moveTo(60, 60); ctx.lineTo(80, 84); ctx.moveTo(40, 60); ctx.lineTo(54, 86); ctx.stroke();
    } else {
      paint(ctx, () => ellipse(ctx, 66, 72, 18, 10), { base: shade(base, -0.1), box: [48, 62, 36, 20], lw: 3.5, hl: 0.2 });
    }
    paint(ctx, () => ellipse(ctx, 46, 56, 34, 26), { base: base, box: [12, 30, 68, 52], lw: 4, hl: 0.45 });
    flat(ctx, () => ellipse(ctx, 40, 66, 22, 13), '#F6E27A', null);
    for (const x of [26, 52]) { paint(ctx, () => circle(ctx, x, 34, 12), { base: base, box: [x - 12, 22, 24, 24], lw: 3.5, hl: 0.4 }); eye(ctx, x - 1, 33, 7, 8, [-0.5, 0], '#1a1020'); }
    ctx.strokeStyle = '#1f4a26'; ctx.lineWidth = 3; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(18, 54); ctx.quadraticCurveTo(34, 62, 52, 54); ctx.stroke();
    ctx.fillStyle = '#FF8FA8'; ellipse(ctx, 22, 50, 5, 3); ctx.fill(); ellipse(ctx, 56, 50, 5, 3); ctx.fill();
    if (!jump) { ctx.strokeStyle = outlineOf(base); ctx.lineWidth = 7; ctx.beginPath(); ctx.moveTo(24, 76); ctx.lineTo(16, 84); ctx.stroke(); }
  };
  return [spriteSS('en_hopper_a', 96, 92, (ctx) => frog(ctx, false), [46, 84]), spriteSS('en_hopper_jump', 96, 92, (ctx) => frog(ctx, true), [46, 84])];
}

function enemyFlitbat() {
  const base = '#7A4FC9';
  const bat = (ctx, up) => {
    const wing = (dir) => {
      ctx.save(); ctx.translate(50, 40); ctx.scale(dir, up ? -1 : 1);
      paint(ctx, () => { ctx.beginPath(); ctx.moveTo(4, -4); ctx.quadraticCurveTo(26, -26, 46, -14); ctx.quadraticCurveTo(40, -4, 44, 4); ctx.quadraticCurveTo(32, 0, 30, 8); ctx.quadraticCurveTo(18, 2, 8, 10); ctx.closePath(); }, { base: shade(base, -0.1), box: [4, -26, 42, 36], lw: 3.2, hl: 0.25 });
      ctx.restore();
    };
    wing(-1); wing(1);
    paint(ctx, () => circle(ctx, 50, 44, 20), { base: base, box: [30, 24, 40, 40], lw: 4, hl: 0.5 });
    paint(ctx, () => smoothPoly(ctx, [[34, 32], [36, 14], [44, 28]]), { base: base, box: [34, 14, 10, 18], lw: 3, hl: 0.3 });
    paint(ctx, () => smoothPoly(ctx, [[56, 28], [64, 14], [66, 32]]), { base: base, box: [56, 14, 10, 18], lw: 3, hl: 0.3 });
    angryEyes(ctx, 43, 42, 57, 42, 5, -0.4);
    ctx.fillStyle = '#ffffff'; ctx.beginPath(); ctx.moveTo(45, 54); ctx.lineTo(48, 60); ctx.lineTo(51, 54); ctx.fill(); ctx.beginPath(); ctx.moveTo(53, 54); ctx.lineTo(56, 60); ctx.lineTo(59, 54); ctx.fill();
  };
  return [spriteSS('en_flitbat_a', 100, 84, (ctx) => bat(ctx, false), [50, 44]), spriteSS('en_flitbat_b', 100, 84, (ctx) => bat(ctx, true), [50, 44])];
}

function enemyTurret() {
  const pod = (ctx, open) => {
    for (const [a, l] of [[-2.4, 30], [-0.7, 30], [-1.9, 26], [-1.2, 26]]) paint(ctx, () => leafPath(ctx, 44, 92, l, 9, a), { base: '#3E8E3A', box: [14, 60, 60, 34], lw: 3, hl: 0.3 });
    ctx.strokeStyle = '#2E6A2A'; ctx.lineWidth = 6; ctx.beginPath(); ctx.moveTo(44, 92); ctx.quadraticCurveTo(48, 72, 44, 60); ctx.stroke();
    const podC = '#2FA4B8';
    paint(ctx, () => ellipse(ctx, 46, 40, 30, 26), { base: podC, box: [16, 14, 60, 52], lw: 4, hl: 0.5, gloss: true });
    ctx.save(); ellipse(ctx, 46, 40, 30, 26); ctx.clip(); ctx.strokeStyle = shade(podC, -0.35); ctx.lineWidth = 3;
    for (const x of [50, 60, 70]) { ctx.beginPath(); ctx.moveTo(x, 12); ctx.quadraticCurveTo(x + 8, 40, x, 68); ctx.stroke(); } ctx.restore();
    // nozzle facing left
    paint(ctx, () => rrect(ctx, 6, 32, 22, 20, 6), { base: shade(podC, -0.15), box: [6, 32, 22, 20], lw: 3.5, hl: 0.35 });
    ctx.fillStyle = '#0E2A30'; ellipse(ctx, 8, 42, 4, open ? 9 : 6); ctx.fill();
    eye(ctx, 40, 30, 6, 7, [-0.6, 0], '#1a1020');
    ctx.strokeStyle = '#1a1020'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(32, 21); ctx.lineTo(46, 24); ctx.stroke();
  };
  return [spriteSS('en_turret_a', 88, 100, (ctx) => pod(ctx, false), [44, 96]), spriteSS('en_turret_b', 88, 100, (ctx) => pod(ctx, true), [44, 96]),
    spriteSS('proj_seed', 34, 34, (ctx) => { paint(ctx, () => ellipse(ctx, 17, 17, 12, 10), { base: '#9A5B2C', box: [5, 7, 24, 20], lw: 3, hl: 0.6, gloss: true }); })];
}

function enemyGolem() {
  const rock = '#8C8A9E';
  const g = (ctx, step, cracked) => {
    const lf = step ? 4 : -4;
    paint(ctx, () => rrect(ctx, 30 + lf, 88, 22, 22, 7), { base: shade(rock, -0.15), box: [30, 88, 22, 22], lw: 3.5, hl: 0.2 });
    paint(ctx, () => rrect(ctx, 66 - lf, 88, 22, 22, 7), { base: shade(rock, -0.15), box: [66, 88, 22, 22], lw: 3.5, hl: 0.2 });
    const body = () => smoothPoly(ctx, [[18, 92], [12, 56], [24, 24], [58, 12], [92, 22], [106, 56], [100, 94], [60, 100]], true);
    paint(ctx, body, { base: rock, box: [12, 12, 94, 88], lw: 4.5, hl: 0.45 });
    ctx.save(); body(); ctx.clip();
    speckle(ctx, 14, 14, 92, 86, 26, [shade(rock, -0.25), shade(rock, 0.2)], 2, 6, 77, 0.8);
    ctx.fillStyle = '#5DAA4A'; smoothPoly(ctx, [[20, 30], [40, 14], [70, 10], [96, 22], [80, 30], [60, 24], [40, 32]]); ctx.fill();
    ctx.restore();
    ctx.fillStyle = '#1c1a26'; rrect(ctx, 24, 46, 46, 16, 8); ctx.fill();
    glow(ctx, 36, 54, 14, '#5AF2FF', 0.9); glow(ctx, 58, 54, 14, '#5AF2FF', 0.9);
    ctx.fillStyle = '#C8FCFF'; circle(ctx, 36, 54, 4.5); ctx.fill(); circle(ctx, 58, 54, 4.5); ctx.fill();
    paint(ctx, () => rrect(ctx, 2, 58 + (step ? 2 : -2), 22, 30, 10), { base: shade(rock, 0.05), box: [2, 56, 22, 30], lw: 3.5, hl: 0.3 });
    if (cracked) { ctx.strokeStyle = '#2a2830'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(70, 16); ctx.lineTo(62, 34); ctx.lineTo(74, 46); ctx.lineTo(66, 66); ctx.stroke(); ctx.beginPath(); ctx.moveTo(30, 80); ctx.lineTo(44, 72); ctx.lineTo(50, 84); ctx.stroke(); }
  };
  return [spriteSS('en_golem_a', 118, 112, (ctx) => g(ctx, 0, false), [60, 108]), spriteSS('en_golem_b', 118, 112, (ctx) => g(ctx, 1, false), [60, 108]), spriteSS('en_golem_crack', 118, 112, (ctx) => g(ctx, 0, true), [60, 108])];
}

function enemyWisp() {
  const w = (ctx, f) => {
    glow(ctx, 40, 52, 40, '#FF9A2E', 0.8);
    const flame = () => smoothPoly(ctx, [[40, 4 + f * 4], [52, 24], [62, 46], [60, 66], [40, 80], [20, 66], [18, 46], [26, 30], [32, 20 - f * 3]]);
    ctx.fillStyle = rad(ctx, 40, 60, 2, 40, 50, 40, [[0, '#FFF6B0'], [0.45, '#FFC23A'], [1, '#FF5A1E']]); flame(); ctx.fill();
    ctx.strokeStyle = '#B8320E'; ctx.lineWidth = 3; flame(); ctx.stroke();
    ctx.fillStyle = '#3a0a04'; ellipse(ctx, 32, 54, 4, 6); ctx.fill(); ellipse(ctx, 47, 54, 4, 6); ctx.fill();
    ctx.fillStyle = '#ffffff'; circle(ctx, 31, 52, 1.6); ctx.fill(); circle(ctx, 46, 52, 1.6); ctx.fill();
    ctx.strokeStyle = '#3a0a04'; ctx.lineWidth = 2.5; ctx.beginPath(); ctx.arc(40, 62, 5, 0.2, Math.PI - 0.2); ctx.stroke();
  };
  return [spriteSS('en_wisp_a', 80, 88, (ctx) => w(ctx, 0), [40, 60]), spriteSS('en_wisp_b', 80, 88, (ctx) => w(ctx, 1), [40, 60])];
}

function enemyPengo() {
  const navy = '#2D3E6E';
  const walk = (ctx, ph) => {
    for (const [x, o] of [[32, ph ? 3 : -3], [52, ph ? -3 : 3]]) flat(ctx, () => ellipse(ctx, x + o, 86, 10, 5), '#FF9A2E', '#8A4A10', 2.5);
    paint(ctx, () => smoothPoly(ctx, [[44, 6], [66, 18], [72, 50], [66, 80], [44, 88], [22, 80], [16, 50], [22, 18]]), { base: navy, box: [16, 6, 56, 82], lw: 4, hl: 0.4 });
    flat(ctx, () => smoothPoly(ctx, [[40, 30], [54, 38], [58, 62], [50, 82], [34, 82], [26, 62], [30, 38]]), '#F4F8FF', null);
    eye(ctx, 34, 26, 6, 7, [-0.6, 0], '#1a1020');
    flat(ctx, () => smoothPoly(ctx, [[22, 34], [8, 38], [22, 42]]), '#FF9A2E', '#8A4A10', 2.5);
    ctx.fillStyle = '#FF8FA8'; ellipse(ctx, 40, 40, 4, 2.5); ctx.fill();
    paint(ctx, () => smoothPoly(ctx, [[66, 40], [80, 58], [70, 64], [62, 52]]), { base: navy, box: [62, 40, 18, 24], lw: 3, hl: 0.2 });
    flat(ctx, () => rrect(ctx, 20, 6, 50, 10, 5), '#D9343A', '#6A1014', 2.5);
  };
  return [spriteSS('en_pengo_a', 88, 96, (ctx) => walk(ctx, 0), [44, 92]), spriteSS('en_pengo_b', 88, 96, (ctx) => walk(ctx, 1), [44, 92]),
    spriteSS('en_pengo_slide', 104, 60, (ctx) => {
      paint(ctx, () => ellipse(ctx, 54, 34, 44, 20), { base: navy, box: [10, 14, 88, 40], lw: 4, hl: 0.4 });
      flat(ctx, () => ellipse(ctx, 56, 42, 34, 11), '#F4F8FF', null);
      eye(ctx, 22, 28, 6, 7, [-0.6, 0], '#1a1020'); flat(ctx, () => smoothPoly(ctx, [[12, 34], [0, 38], [12, 42]]), '#FF9A2E', '#8A4A10', 2.5);
    }, [54, 54])];
}

function enemyBomber() {
  const b = (ctx, armed, ph) => {
    ctx.strokeStyle = '#1a1020'; ctx.lineWidth = 5; ctx.lineCap = 'round';
    for (let i = 0; i < 2; i++) { const x = 30 + i * 22, o = (i === ph) ? 5 : -5; ctx.beginPath(); ctx.moveTo(x, 70); ctx.lineTo(x + o, 82); ctx.stroke(); }
    paint(ctx, () => circle(ctx, 44, 50, 30), { base: armed ? '#4A1E1E' : '#2E2E3A', box: [14, 20, 60, 60], lw: 4, hl: 0.55, gloss: true });
    if (armed) glow(ctx, 44, 50, 34, '#FF3A2E', 0.55);
    ctx.strokeStyle = '#8A6A4A'; ctx.lineWidth = 4; ctx.beginPath(); ctx.moveTo(52, 22); ctx.quadraticCurveTo(60, 8, 70, 12); ctx.stroke();
    glow(ctx, 70, 12, 12, '#FFB42E', 1); sparkle(ctx, 70, 12, 7, '#FFF6B0');
    angryEyes(ctx, 30, 48, 46, 48, 6, -0.4, armed ? '#FF6A4A' : '#1a1020');
  };
  return [spriteSS('en_bomber_a', 88, 88, (ctx) => b(ctx, false, 0), [44, 84]), spriteSS('en_bomber_b', 88, 88, (ctx) => b(ctx, false, 1), [44, 84]), spriteSS('en_bomber_armed', 88, 88, (ctx) => b(ctx, true, 0), [44, 84])];
}

function enemyGloomling() {
  const g = (ctx, f) => {
    glow(ctx, 44, 44, 44, '#9A6AFF', 0.5);
    const body = () => { ctx.beginPath(); ctx.moveTo(10, 70); ctx.bezierCurveTo(6, 20, 82, 20, 78, 70);
      for (let i = 0; i < 4; i++) { const x0 = 78 - i * 17; ctx.quadraticCurveTo(x0 - 8, 62 + (i + f) % 2 * 12, x0 - 17, 70); } ctx.closePath(); };
    ctx.globalAlpha = 0.92; paint(ctx, body, { base: '#8C6AE0', box: [8, 24, 72, 52], lw: 3.5, hl: 0.55 }); ctx.globalAlpha = 1;
    ctx.fillStyle = '#1a0f2e'; ellipse(ctx, 30, 44, 6, 9); ctx.fill(); ellipse(ctx, 50, 44, 6, 9); ctx.fill();
    ctx.fillStyle = '#E8E0FF'; circle(ctx, 28, 41, 2.2); ctx.fill(); circle(ctx, 48, 41, 2.2); ctx.fill();
    ctx.fillStyle = '#1a0f2e'; ellipse(ctx, 40, 58, 5, 3.5); ctx.fill();
  };
  return [spriteSS('en_gloomling_a', 88, 84, (ctx) => g(ctx, 0), [44, 50]), spriteSS('en_gloomling_b', 88, 84, (ctx) => g(ctx, 1), [44, 50])];
}

function hazards() {
  return [
    spriteSS('saw', 112, 112, (ctx) => {
      const c = 56;
      ctx.beginPath(); for (let i = 0; i < 32; i++) { const a = i / 32 * Math.PI * 2, r = i % 2 ? 44 : 54; i ? ctx.lineTo(c + Math.cos(a) * r, c + Math.sin(a) * r) : ctx.moveTo(c + Math.cos(a) * r, c + Math.sin(a) * r); } ctx.closePath();
      ctx.fillStyle = rad(ctx, c - 14, c - 14, 4, c, c, 54, [[0, '#F4F7FA'], [0.6, '#B8C2CE'], [1, '#6E7A8A']]); ctx.fill(); ctx.strokeStyle = '#3A4250'; ctx.lineWidth = 3.5; ctx.stroke();
      ctx.strokeStyle = 'rgba(58,66,80,0.5)'; ctx.lineWidth = 2; for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2; ctx.beginPath(); ctx.moveTo(c + Math.cos(a) * 14, c + Math.sin(a) * 14); ctx.lineTo(c + Math.cos(a + 0.4) * 38, c + Math.sin(a + 0.4) * 38); ctx.stroke(); }
      paint(ctx, () => circle(ctx, c, c, 12), { base: '#E2683A', box: [c - 12, c - 12, 24, 24], lw: 3, hl: 0.6 });
    }),
    spriteSS('rock_fall', 64, 104, (ctx) => {
      paint(ctx, () => smoothPoly(ctx, [[6, 4], [58, 4], [50, 40], [40, 76], [32, 100], [24, 74], [14, 38]]), { base: '#8C7A9E', box: [6, 4, 52, 96], lw: 4, hl: 0.4 });
      speckle(ctx, 12, 8, 40, 50, 10, ['#6E5E80', '#A898BA'], 2, 4, 5, 0.9);
    }, [32, 4]),
    spriteSS('spring_a', 88, 64, (ctx) => {
      ctx.strokeStyle = '#6E7A8A'; ctx.lineWidth = 6; ctx.beginPath(); for (let i = 0; i <= 4; i++) { const y = 54 - i * 7; ctx.moveTo(20, y); ctx.lineTo(68, y - 3.5); } ctx.stroke();
      paint(ctx, () => rrect(ctx, 10, 52, 68, 12, 4), { base: '#4A5466', box: [10, 52, 68, 12], lw: 3, hl: 0.3 });
      paint(ctx, () => rrect(ctx, 6, 14, 76, 16, 8), { base: '#FF5A6E', box: [6, 14, 76, 16], lw: 3.5, hl: 0.6, gloss: true });
    }, [44, 64]),
    spriteSS('spring_b', 88, 64, (ctx) => {
      ctx.strokeStyle = '#6E7A8A'; ctx.lineWidth = 6; ctx.beginPath(); for (let i = 0; i <= 3; i++) { const y = 56 - i * 3.5; ctx.moveTo(20, y); ctx.lineTo(68, y - 2); } ctx.stroke();
      paint(ctx, () => rrect(ctx, 10, 52, 68, 12, 4), { base: '#4A5466', box: [10, 52, 68, 12], lw: 3, hl: 0.3 });
      paint(ctx, () => rrect(ctx, 4, 36, 80, 14, 7), { base: '#FF5A6E', box: [4, 36, 80, 14], lw: 3.5, hl: 0.6, gloss: true });
    }, [44, 64]),
    spriteSS('geyser_vent', 96, 44, (ctx) => {
      paint(ctx, () => smoothPoly(ctx, [[4, 42], [14, 18], [34, 10], [62, 10], [82, 18], [92, 42]]), { base: '#B8865A', box: [4, 10, 88, 32], lw: 3.5, hl: 0.35 });
      ctx.fillStyle = '#4A2E1A'; ellipse(ctx, 48, 16, 20, 6); ctx.fill();
    }, [48, 42]),
  ];
}

function allEnemies() {
  return [...enemyBumbleen(), ...enemySpikeshell(), ...enemyHopper(), ...enemyFlitbat(), ...enemyTurret(), ...enemyGolem(), ...enemyWisp(), ...enemyPengo(), ...enemyBomber(), ...enemyGloomling(), ...hazards()];
}
