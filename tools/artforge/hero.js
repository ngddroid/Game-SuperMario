// Rufi — original red-panda explorer. Part-based rig sprites (animated in-engine).
'use strict';

const FURS = {
  amber:  { fur: '#E8743B', furL: '#F7A267', limb: '#4A2A20', cream: '#FFF3E2', ring: '#F9D7AE', tailDark: '#7B3A20', tear: '#B44E25', nose: '#2B1712', iris: '#3B2212' },
  snow:   { fur: '#E7EDF6', furL: '#FFFFFF', limb: '#7F8AA3', cream: '#FFFFFF', ring: '#C4D0E2', tailDark: '#8E9AB4', tear: '#A9B6CC', nose: '#34384A', iris: '#2D4A7A' },
  golden: { fur: '#F4B23A', furL: '#FFD978', limb: '#8C4E14', cream: '#FFF7D6', ring: '#FFE7A0', tailDark: '#B8701C', tear: '#C98418', nose: '#3B220C', iris: '#5A3208' },
  shadow: { fur: '#55407A', furL: '#7A63A6', limb: '#1E1730', cream: '#C9BCF0', ring: '#8C77C2', tailDark: '#2A1F44', tear: '#3A2C58', nose: '#120C1E', iris: '#7CF5FF' },
};

function heroHead(f) {
  return spriteSS('head', 100, 88, (ctx) => {
    const cx = 50, cy = 46;
    const head = () => smoothPoly(ctx, [
      [cx - 6, cy - 37], [cx + 22, cy - 33], [cx + 40, cy - 16], [cx + 45, cy + 6], [cx + 49, cy + 16], // right cheek tuft
      [cx + 38, cy + 24], [cx + 20, cy + 33], [cx, cy + 36], [cx - 20, cy + 33], [cx - 38, cy + 24],
      [cx - 47, cy + 15], [cx - 43, cy + 4], [cx - 40, cy - 16], [cx - 26, cy - 32],
    ]);
    paint(ctx, head, { base: f.fur, light: f.furL, box: [cx - 49, cy - 37, 98, 73], lw: 4, hl: 0.35, shadeAmt: 0.3 });
    ctx.save(); head(); ctx.clip();
    // white eyebrow patches
    ctx.fillStyle = f.cream;
    ellipse(ctx, cx - 14, cy - 15, 9, 6, -0.2); ctx.fill();
    ellipse(ctx, cx + 22, cy - 15, 9, 6, 0.2); ctx.fill();
    // cheeks / muzzle mask
    smoothPoly(ctx, [[cx - 40, cy + 6], [cx - 22, cy + 2], [cx - 6, cy + 8], [cx + 4, cy + 4], [cx + 12, cy + 8], [cx + 30, cy + 2], [cx + 46, cy + 8], [cx + 40, cy + 26], [cx + 18, cy + 36], [cx - 2, cy + 38], [cx - 24, cy + 34], [cx - 42, cy + 22]]);
    ctx.fillStyle = lin(ctx, 0, cy, 0, cy + 38, [[0, f.cream], [1, shade(f.cream, -0.08)]]); ctx.fill();
    // tear marks
    ctx.fillStyle = rgba(f.tear, 0.95);
    smoothPoly(ctx, [[cx - 22, cy - 2], [cx - 14, cy + 2], [cx - 16, cy + 18], [cx - 24, cy + 22], [cx - 26, cy + 10]]); ctx.fill();
    smoothPoly(ctx, [[cx + 30, cy - 2], [cx + 22, cy + 2], [cx + 24, cy + 18], [cx + 32, cy + 22], [cx + 34, cy + 10]]); ctx.fill();
    // forehead soft highlight
    ctx.fillStyle = rad(ctx, cx + 2, cy - 26, 0, cx + 2, cy - 26, 30, [[0, 'rgba(255,255,255,0.28)'], [1, 'rgba(255,255,255,0)']]);
    ctx.fillRect(cx - 40, cy - 40, 80, 40);
    ctx.restore();
    // nose
    flat(ctx, () => smoothPoly(ctx, [[cx + 1, cy + 9], [cx + 13, cy + 9], [cx + 7, cy + 16]]), f.nose, null);
    ctx.fillStyle = 'rgba(255,255,255,0.6)'; ellipse(ctx, cx + 5, cy + 10.5, 2.6, 1.4); ctx.fill();
    // re-stroke outline crisp
    head(); ctx.lineWidth = 4; ctx.strokeStyle = outlineOf(f.fur); ctx.stroke();
  }, [50, 80]);
}

function heroEar(f) {
  return spriteSS('ear', 40, 44, (ctx) => {
    const p = () => smoothPoly(ctx, [[6, 40], [8, 18], [18, 4], [28, 10], [34, 26], [34, 40]]);
    paint(ctx, p, { base: f.fur, light: f.furL, box: [4, 4, 32, 38], lw: 3.5, hl: 0.3 });
    flat(ctx, () => smoothPoly(ctx, [[12, 38], [13, 21], [19, 11], [26, 16], [29, 28], [28, 38]]), f.cream, null);
    flat(ctx, () => smoothPoly(ctx, [[15, 38], [16, 24], [20, 16], [25, 20], [26, 30], [25, 38]]), shade(f.limb, 0.15), null);
  }, [20, 40]);
}

function heroEyes() {
  const out = [];
  out.push(spriteSS('eye_open', 26, 30, (ctx) => eye(ctx, 13, 15, 10, 12.5, [0.4, 0.1])));
  out.push(spriteSS('eye_closed', 26, 30, (ctx) => { ctx.lineWidth = 3.4; ctx.lineCap = 'round'; ctx.strokeStyle = '#2a1a12'; ctx.beginPath(); ctx.moveTo(4, 16); ctx.quadraticCurveTo(13, 22, 22, 16); ctx.stroke(); }));
  out.push(spriteSS('eye_happy', 26, 30, (ctx) => { ctx.lineWidth = 3.6; ctx.lineCap = 'round'; ctx.strokeStyle = '#2a1a12'; ctx.beginPath(); ctx.moveTo(4, 19); ctx.quadraticCurveTo(13, 6, 22, 19); ctx.stroke(); }));
  out.push(spriteSS('eye_hurt', 26, 30, (ctx) => { ctx.lineWidth = 3.4; ctx.lineCap = 'round'; ctx.strokeStyle = '#2a1a12'; ctx.beginPath(); ctx.moveTo(5, 9); ctx.lineTo(20, 15); ctx.lineTo(5, 21); ctx.stroke(); }));
  out.push(spriteSS('eye_focus', 26, 30, (ctx) => { eye(ctx, 13, 16, 10, 11, [0.6, 0.2]); ctx.fillStyle = 'rgba(42,26,18,0.42)'; ctx.save(); ctx.beginPath(); ctx.moveTo(1, 2); ctx.lineTo(25, 10); ctx.lineTo(25, 0); ctx.lineTo(1, 0); ctx.closePath(); ctx.fill(); ctx.restore(); ctx.lineWidth = 3; ctx.strokeStyle = '#2a1a12'; ctx.beginPath(); ctx.moveTo(2, 4); ctx.lineTo(24, 10); ctx.stroke(); }));
  out.push(spriteSS('eye_wide', 26, 30, (ctx) => eye(ctx, 13, 15, 11, 13.5, [0, 0])));
  out.push(spriteSS('eye_glow', 26, 30, (ctx) => { glow(ctx, 13, 15, 13, '#7CF5FF', 0.9); flat(ctx, () => ellipse(ctx, 13, 15, 8, 10), '#CFFBFF', '#1A3B4A', 2); }));
  return out;
}

function heroMouths() {
  const s = '#2a1a12';
  return [
    spriteSS('mouth_smile', 30, 20, (ctx) => { ctx.lineWidth = 3; ctx.lineCap = 'round'; ctx.strokeStyle = s; ctx.beginPath(); ctx.moveTo(5, 6); ctx.quadraticCurveTo(10, 12, 15, 7); ctx.quadraticCurveTo(20, 12, 25, 6); ctx.stroke(); }),
    spriteSS('mouth_open', 30, 22, (ctx) => {
      ctx.beginPath(); ctx.moveTo(6, 4); ctx.quadraticCurveTo(15, 6, 24, 4); ctx.quadraticCurveTo(22, 19, 15, 19); ctx.quadraticCurveTo(8, 19, 6, 4); ctx.closePath();
      ctx.fillStyle = '#5A1E1E'; ctx.fill(); ctx.save(); ctx.clip(); ctx.fillStyle = '#FF7F8E'; ellipse(ctx, 15, 18, 7, 5); ctx.fill(); ctx.restore();
      ctx.lineWidth = 2.6; ctx.strokeStyle = s; ctx.stroke();
    }),
    spriteSS('mouth_o', 30, 22, (ctx) => { flat(ctx, () => ellipse(ctx, 15, 11, 5, 6.5), '#5A1E1E', s, 2.4); }),
    spriteSS('mouth_grit', 30, 20, (ctx) => { flat(ctx, () => rrect(ctx, 6, 5, 18, 9, 4), '#ffffff', s, 2.4); ctx.strokeStyle = s; ctx.lineWidth = 1.6; ctx.beginPath(); ctx.moveTo(15, 5); ctx.lineTo(15, 14); ctx.moveTo(6, 9.5); ctx.lineTo(24, 9.5); ctx.stroke(); }),
    spriteSS('mouth_sad', 30, 20, (ctx) => { ctx.lineWidth = 3; ctx.lineCap = 'round'; ctx.strokeStyle = s; ctx.beginPath(); ctx.moveTo(7, 13); ctx.quadraticCurveTo(15, 5, 23, 13); ctx.stroke(); }),
  ];
}

function heroBody(f) {
  return spriteSS('body', 62, 58, (ctx) => {
    const p = () => smoothPoly(ctx, [[16, 54], [8, 40], [10, 22], [20, 9], [34, 5], [46, 10], [53, 24], [54, 40], [46, 54], [30, 57]]);
    paint(ctx, p, { base: f.fur, light: f.furL, box: [8, 5, 46, 52], lw: 4, hl: 0.3 });
    ctx.save(); p(); ctx.clip();
    // dark belly/underside typical of red pandas
    ctx.fillStyle = lin(ctx, 0, 36, 0, 58, [[0, rgba(f.limb, 0)], [0.35, rgba(f.limb, 0.85)], [1, f.limb]]);
    ellipse(ctx, 33, 56, 26, 18); ctx.fill();
    // chest fluff
    ctx.fillStyle = rgba(f.cream, 0.9);
    smoothPoly(ctx, [[30, 8], [40, 10], [44, 18], [38, 24], [32, 20], [28, 14]]); ctx.fill();
    ctx.restore();
    p(); ctx.lineWidth = 4; ctx.strokeStyle = outlineOf(f.fur); ctx.stroke();
  }, [31, 52]);
}

function heroArm(f) {
  return spriteSS('arm', 26, 36, (ctx) => {
    const p = () => smoothPoly(ctx, [[6, 5], [19, 4], [20, 16], [22, 26], [15, 33], [6, 31], [4, 22], [5, 13]]);
    paint(ctx, p, { base: f.limb, box: [4, 4, 18, 29], lw: 3.2, hl: 0.3 });
    ctx.fillStyle = rgba(f.cream, 0.18); ellipse(ctx, 13, 27, 6, 4); ctx.fill();
  }, [12, 8]);
}

function heroLeg(f) {
  return spriteSS('leg', 34, 36, (ctx) => {
    const p = () => smoothPoly(ctx, [[8, 3], [20, 3], [21, 18], [24, 24], [31, 27], [31, 33], [18, 34], [8, 33], [6, 18]]);
    paint(ctx, p, { base: f.limb, box: [6, 3, 26, 31], lw: 3.2, hl: 0.25 });
    ctx.strokeStyle = rgba('#000000', 0.25); ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(24, 30); ctx.lineTo(24, 34); ctx.moveTo(28, 29); ctx.lineTo(28, 33); ctx.stroke();
  }, [14, 6]);
}

function heroTail(f) {
  return spriteSS('tail', 92, 96, (ctx) => {
    // bushy tail that sweeps back from the hips and curls upward (character faces right)
    const pts = [[84, 86], [70, 88], [50, 84], [30, 74], [16, 58], [10, 40], [14, 22], [26, 10], [40, 8], [48, 16], [46, 30], [42, 42], [46, 54], [58, 62], [74, 64], [88, 70]];
    const p = () => smoothPoly(ctx, pts);
    paint(ctx, p, { base: f.fur, light: f.furL, box: [10, 8, 80, 80], lw: 4, hl: 0.25 });
    ctx.save(); p(); ctx.clip();
    const rings = [[66, 76, 0.25], [44, 72, 0.75], [27, 56, 1.15], [22, 36, 1.55]];
    for (const [x, y, a] of rings) { ctx.save(); ctx.translate(x, y); ctx.rotate(a); ctx.fillStyle = f.ring; rrect(ctx, -5.5, -34, 11, 68, 5.5); ctx.fill(); ctx.restore(); }
    ctx.fillStyle = rad(ctx, 30, 14, 0, 30, 14, 24, [[0, f.tailDark], [0.65, f.tailDark], [1, rgba(f.tailDark, 0)]]);
    ellipse(ctx, 30, 14, 24, 20); ctx.fill();
    ctx.strokeStyle = rgba('#ffffff', 0.28); ctx.lineWidth = 2; ctx.lineCap = 'round';
    for (let i = 0; i < 5; i++) { ctx.beginPath(); const a = 0.6 + i * 0.35; ctx.arc(40, 50, 30, a, a + 0.25); ctx.stroke(); }
    ctx.restore();
    p(); ctx.lineWidth = 4; ctx.strokeStyle = outlineOf(f.fur); ctx.stroke();
  }, [82, 78]);
}

function heroAccessories() {
  const out = [];
  out.push(spriteSS('goggles', 82, 34, (ctx) => {
    ctx.fillStyle = '#6B4325'; rrect(ctx, 2, 12, 78, 9, 4); ctx.fill(); ctx.strokeStyle = '#3A2010'; ctx.lineWidth = 2.5; ctx.stroke();
    for (const x of [28, 56]) {
      flat(ctx, () => circle(ctx, x, 16, 13), '#B88A4A', '#3A2010', 3);
      ctx.fillStyle = rad(ctx, x - 4, 12, 0, x, 16, 10, [[0, '#BDF8FF'], [0.5, '#45C8E0'], [1, '#1A6E8E']]); circle(ctx, x, 16, 9.5); ctx.fill();
      ctx.fillStyle = 'rgba(255,255,255,0.85)'; ellipse(ctx, x - 3.5, 12, 4, 2.6, -0.5); ctx.fill();
    }
  }, [41, 17]));
  out.push(spriteSS('scarf_knot', 46, 30, (ctx) => {
    const c = '#F2F2F2'; // neutral: tinted per skin in-engine
    paint(ctx, () => smoothPoly(ctx, [[4, 8], [22, 4], [42, 8], [40, 20], [22, 24], [6, 20]]), { base: c, box: [4, 4, 38, 20], lw: 3.4, hl: 0.4 });
    paint(ctx, () => smoothPoly(ctx, [[16, 16], [28, 16], [30, 28], [22, 29], [14, 27]]), { base: shade(c, -0.1), box: [14, 16, 16, 13], lw: 3, hl: 0.2 });
  }, [23, 14]));
  out.push(spriteSS('sprout', 40, 46, (ctx) => {
    ctx.strokeStyle = '#2E7D32'; ctx.lineWidth = 4; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(20, 44); ctx.quadraticCurveTo(18, 30, 21, 20); ctx.stroke();
    paint(ctx, () => leafPath(ctx, 21, 22, 20, 8, -2.2), { base: '#6ED04A', box: [2, 4, 22, 22], lw: 3, hl: 0.5 });
    paint(ctx, () => leafPath(ctx, 21, 22, 18, 7, -0.8), { base: '#7FE05A', box: [18, 6, 20, 20], lw: 3, hl: 0.5 });
  }, [20, 44]));
  out.push(spriteSS('glider_leaf', 140, 70, (ctx) => {
    const p = () => { ctx.beginPath(); ctx.moveTo(6, 44); ctx.bezierCurveTo(30, 6, 110, 2, 134, 40); ctx.bezierCurveTo(110, 28, 34, 28, 6, 44); ctx.closePath(); };
    paint(ctx, p, { base: '#5CC94A', box: [6, 6, 128, 38], lw: 3.5, hl: 0.5 });
    ctx.strokeStyle = '#2F7D2A'; ctx.lineWidth = 2.5; ctx.beginPath(); ctx.moveTo(10, 42); ctx.quadraticCurveTo(70, 14, 130, 38); ctx.stroke();
    for (let i = 1; i < 6; i++) { ctx.beginPath(); ctx.moveTo(10 + i * 20, 42 - i * 4 + 6); ctx.lineTo(18 + i * 20, 22 + i * 0.5); ctx.stroke(); }
    ctx.strokeStyle = '#6B4325'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(70, 30); ctx.lineTo(70, 68); ctx.stroke();
  }, [70, 66]));
  // ---- skin hats / masks (pivot = where they sit on the head, relative to head pivot conventions in-engine) ----
  out.push(spriteSS('hat_ninja', 104, 40, (ctx) => {
    paint(ctx, () => rrect(ctx, 6, 12, 92, 16, 8), { base: '#2B2F3A', box: [6, 12, 92, 16], lw: 3.5, hl: 0.25 });
    flat(ctx, () => rrect(ctx, 44, 13, 18, 14, 3), '#C9CED8', '#1A1D24', 2.5);
    paint(ctx, () => smoothPoly(ctx, [[6, 18], [0, 34], [10, 38], [14, 24]]), { base: '#2B2F3A', box: [0, 18, 14, 20], lw: 3, hl: 0.1 });
  }, [52, 26]));
  out.push(spriteSS('hat_astro', 132, 120, (ctx) => {
    ctx.fillStyle = rad(ctx, 52, 44, 4, 66, 60, 60, [[0, 'rgba(220,245,255,0.22)'], [0.8, 'rgba(160,220,255,0.18)'], [1, 'rgba(120,190,240,0.35)']]);
    circle(ctx, 66, 60, 56); ctx.fill(); ctx.lineWidth = 4; ctx.strokeStyle = '#E8F4FF'; ctx.stroke();
    ctx.fillStyle = 'rgba(255,255,255,0.75)'; ellipse(ctx, 44, 30, 16, 8, -0.6); ctx.fill();
    paint(ctx, () => rrect(ctx, 18, 100, 96, 16, 8), { base: '#DDE6F0', box: [18, 100, 96, 16], lw: 3.5, hl: 0.4 });
  }, [66, 104]));
  out.push(spriteSS('hat_pirate', 120, 64, (ctx) => {
    const p = () => smoothPoly(ctx, [[4, 50], [26, 22], [60, 8], [94, 22], [116, 50], [60, 42]]);
    paint(ctx, p, { base: '#2A2230', box: [4, 8, 112, 44], lw: 4, hl: 0.25 });
    ctx.strokeStyle = '#E8C15A'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(14, 47); ctx.quadraticCurveTo(60, 36, 106, 47); ctx.stroke();
    flat(ctx, () => circle(ctx, 60, 28, 9), '#F2F2F2', '#2A2230', 2.5);
    ctx.fillStyle = '#2A2230'; circle(ctx, 57, 26, 2); ctx.fill(); circle(ctx, 63, 26, 2); ctx.fill();
  }, [60, 48]));
  out.push(spriteSS('hat_knight', 112, 92, (ctx) => {
    const p = () => smoothPoly(ctx, [[10, 86], [8, 40], [26, 12], [56, 4], [86, 12], [104, 40], [102, 86], [56, 90]]);
    paint(ctx, p, { base: '#B9C3CF', box: [8, 4, 96, 86], lw: 4, hl: 0.55, gloss: true });
    ctx.fillStyle = '#2B3340'; rrect(ctx, 44, 46, 50, 10, 4); ctx.fill();
    paint(ctx, () => smoothPoly(ctx, [[56, 6], [44, -2], [70, -6], [66, 6]]), { base: '#D9343A', box: [44, -6, 26, 12], lw: 3, hl: 0.3 });
  }, [56, 82]));
  out.push(spriteSS('hat_robo', 104, 60, (ctx) => {
    paint(ctx, () => rrect(ctx, 10, 26, 84, 24, 12), { base: '#3C4A5E', box: [10, 26, 84, 24], lw: 3.5, hl: 0.3 });
    ctx.fillStyle = lin(ctx, 18, 30, 86, 46, [[0, '#7CF5FF'], [1, '#2AA8E0']]); rrect(ctx, 18, 31, 68, 14, 7); ctx.fill();
    ctx.strokeStyle = '#3C4A5E'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(52, 26); ctx.lineTo(52, 8); ctx.stroke();
    flat(ctx, () => circle(ctx, 52, 7, 6), '#FF5A6E', '#5A1020', 2.5); glow(ctx, 52, 7, 12, '#FF5A6E', 0.7);
  }, [52, 46]));
  out.push(spriteSS('hat_beanie', 104, 64, (ctx) => {
    paint(ctx, () => smoothPoly(ctx, [[8, 54], [14, 24], [52, 6], [90, 24], [96, 54]]), { base: '#3D7BE0', box: [8, 6, 88, 48], lw: 4, hl: 0.35 });
    ctx.save(); smoothPoly(ctx, [[8, 54], [14, 24], [52, 6], [90, 24], [96, 54]]); ctx.clip(); ctx.fillStyle = 'rgba(255,255,255,0.85)'; for (let i = 0; i < 5; i++) { rrect(ctx, 0, 16 + i * 0, 0, 0, 0); } for (let x = 10; x < 100; x += 14) { ctx.fillRect(x, 30, 6, 6); } ctx.restore();
    paint(ctx, () => rrect(ctx, 4, 46, 96, 14, 7), { base: '#F2F6FF', box: [4, 46, 96, 14], lw: 3.5, hl: 0.4 });
    paint(ctx, () => circle(ctx, 52, 8, 9), { base: '#F2F6FF', box: [43, -1, 18, 18], lw: 3, hl: 0.5 });
  }, [52, 54]));
  out.push(spriteSS('hat_wizard', 110, 110, (ctx) => {
    paint(ctx, () => smoothPoly(ctx, [[6, 96], [30, 70], [50, 30], [66, 6], [76, 20], [70, 60], [84, 84], [104, 96], [56, 102]]), { base: '#5B3FB8', box: [6, 6, 98, 96], lw: 4, hl: 0.35 });
    paint(ctx, () => rrect(ctx, 2, 88, 106, 16, 8), { base: '#4A2F9A', box: [2, 88, 106, 16], lw: 3.5, hl: 0.3 });
    for (const [x, y, r] of [[52, 56, 7], [64, 34, 5], [40, 80, 5]]) { flat(ctx, () => starPath(ctx, x, y, 5, r * 0.45, r), '#FFD94A', '#8A5A10', 1.6); }
  }, [55, 98]));
  out.push(spriteSS('hat_samurai', 124, 84, (ctx) => {
    paint(ctx, () => smoothPoly(ctx, [[10, 70], [16, 40], [40, 22], [84, 22], [108, 40], [114, 70], [62, 78]]), { base: '#B0282E', box: [10, 22, 104, 56], lw: 4, hl: 0.35 });
    paint(ctx, () => smoothPoly(ctx, [[62, 30], [30, 4], [42, 2], [62, 20], [82, 2], [94, 4]]), { base: '#E8B83A', box: [30, 2, 64, 28], lw: 3, hl: 0.5 });
    ctx.strokeStyle = '#5A1014'; ctx.lineWidth = 2; for (let y = 48; y < 72; y += 8) { ctx.beginPath(); ctx.moveTo(18, y); ctx.lineTo(106, y); ctx.stroke(); }
  }, [62, 70]));
  out.push(spriteSS('hat_hero', 100, 40, (ctx) => {
    paint(ctx, () => smoothPoly(ctx, [[4, 18], [20, 8], [50, 14], [80, 8], [96, 18], [86, 30], [62, 28], [50, 32], [38, 28], [14, 30]]), { base: '#E23A4A', box: [4, 8, 92, 24], lw: 3.5, hl: 0.4 });
    ctx.fillStyle = '#1A1014'; ellipse(ctx, 32, 20, 8, 5); ctx.fill(); ellipse(ctx, 68, 20, 8, 5); ctx.fill();
  }, [50, 20]));
  out.push(spriteSS('hat_crown', 92, 56, (ctx) => {
    const p = () => { ctx.beginPath(); ctx.moveTo(8, 50); ctx.lineTo(6, 16); ctx.lineTo(24, 30); ctx.lineTo(46, 6); ctx.lineTo(68, 30); ctx.lineTo(86, 16); ctx.lineTo(84, 50); ctx.closePath(); };
    paint(ctx, p, { base: '#F6C431', box: [6, 6, 80, 44], lw: 3.5, hl: 0.6, gloss: true });
    for (const [x, c] of [[24, '#E23A4A'], [46, '#2AB8E0'], [68, '#5BD14A']]) flat(ctx, () => circle(ctx, x, 40, 5), c, '#6A4808', 2);
  }, [46, 48]));
  out.push(spriteSS('eyepatch', 40, 30, (ctx) => {
    ctx.strokeStyle = '#1A1014'; ctx.lineWidth = 2.5; ctx.beginPath(); ctx.moveTo(0, 6); ctx.lineTo(40, 22); ctx.stroke();
    flat(ctx, () => ellipse(ctx, 22, 16, 10, 9), '#1A1014', null);
  }, [22, 16]));
  out.push(spriteSS('armor_body', 64, 56, (ctx) => {
    paint(ctx, () => smoothPoly(ctx, [[12, 50], [8, 26], [20, 10], [44, 10], [56, 26], [52, 50], [32, 54]]), { base: '#AEB8C6', box: [8, 10, 48, 44], lw: 3.5, hl: 0.6, gloss: true });
    ctx.strokeStyle = '#6E7A8C'; ctx.lineWidth = 2; ctx.beginPath(); ctx.moveTo(32, 14); ctx.lineTo(32, 50); ctx.stroke();
  }, [32, 50]));
  out.push(spriteSS('suit_astro', 64, 56, (ctx) => {
    paint(ctx, () => smoothPoly(ctx, [[12, 52], [8, 28], [18, 12], [46, 12], [56, 28], [52, 52], [32, 55]]), { base: '#F2F6FA', box: [8, 12, 48, 43], lw: 3.5, hl: 0.4 });
    flat(ctx, () => rrect(ctx, 22, 26, 20, 12, 3), '#3D7BE0', '#1D3B70', 2);
    ctx.fillStyle = '#FF5A6E'; circle(ctx, 27, 32, 2.2); ctx.fill(); ctx.fillStyle = '#FFD94A'; circle(ctx, 34, 32, 2.2); ctx.fill();
  }, [32, 50]));
  out.push(spriteSS('satchel', 64, 56, (ctx) => {
    ctx.strokeStyle = '#6B4325'; ctx.lineWidth = 5; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(42, 8); ctx.lineTo(18, 44); ctx.stroke();
    ctx.strokeStyle = '#3A2010'; ctx.lineWidth = 1.5; ctx.beginPath(); ctx.moveTo(42, 8); ctx.lineTo(18, 44); ctx.stroke();
    paint(ctx, () => rrect(ctx, 6, 36, 22, 16, 5), { base: '#A8693A', box: [6, 36, 22, 16], lw: 3, hl: 0.35 });
    ctx.fillStyle = '#E8C15A'; rrect(ctx, 15, 40, 5, 5, 1.5); ctx.fill();
  }, [32, 50]));
  return out;
}

/** All hero sprites for one fur palette, prefixed e.g. "rufi_amber_head". */
function heroSet(furName) {
  const f = FURS[furName];
  const parts = [heroHead(f), heroEar(f), heroBody(f), heroArm(f), heroLeg(f), heroTail(f)];
  parts.forEach(p => p.name = `rufi_${furName}_${p.name}`);
  return parts;
}
function heroShared() {
  const s = [...heroEyes(), ...heroMouths(), ...heroAccessories()];
  s.forEach(p => p.name = `rufi_${p.name}`);
  return s;
}
