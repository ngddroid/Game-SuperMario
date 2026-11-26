// UI icons (exported as individual PNGs for the Compose UI), store previews and the app icon.
'use strict';

function uiIcon(name, draw, size = 128) { return spriteSS('ic_' + name, size, size, (ctx) => { ctx.save(); ctx.scale(size / 128, size / 128); draw(ctx); ctx.restore(); }); }
const OUT = '#2A1A3A';
function glossy(ctx, path, base, lw = 6) { paint(ctx, path, { base, box: [8, 8, 112, 112], lw, hl: 0.55, gloss: true, outline: OUT }); }

function uiIcons() {
  const I = [];
  I.push(uiIcon('coin', (ctx) => coinFace(ctx, 64, 64, 54)));
  I.push(uiIcon('gem', (ctx) => { glow(ctx, 64, 64, 60, '#7CF5FF', 0.5); const p = () => starPath(ctx, 64, 68, 5, 22, 52, -Math.PI / 2, 1); ctx.fillStyle = lin(ctx, 30, 14, 100, 118, [[0, '#E6FDFF'], [0.4, '#56E0F5'], [0.75, '#7A6BFF'], [1, '#C45AF0']]); p(); ctx.fill(); ctx.lineWidth = 6; ctx.strokeStyle = '#2A2A7A'; p(); ctx.stroke(); sparkle(ctx, 46, 40, 12); }));
  I.push(uiIcon('heart', (ctx) => glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(64, 112); ctx.bezierCurveTo(8, 76, 6, 22, 36, 16); ctx.bezierCurveTo(52, 12, 62, 24, 64, 36); ctx.bezierCurveTo(66, 24, 76, 12, 92, 16); ctx.bezierCurveTo(122, 22, 120, 76, 64, 112); ctx.closePath(); }, '#F2384E')));
  I.push(uiIcon('star', (ctx) => glossy(ctx, () => starPath(ctx, 64, 68, 5, 24, 56, -Math.PI / 2, 1), '#FFD23A')));
  I.push(uiIcon('star_empty', (ctx) => { const p = () => starPath(ctx, 64, 68, 5, 24, 56, -Math.PI / 2, 1); ctx.fillStyle = 'rgba(40,30,70,0.35)'; p(); ctx.fill(); ctx.lineWidth = 6; ctx.strokeStyle = 'rgba(255,255,255,0.9)'; p(); ctx.stroke(); }));
  I.push(uiIcon('lock', (ctx) => { ctx.lineWidth = 14; ctx.strokeStyle = OUT; ctx.beginPath(); ctx.arc(64, 54, 26, Math.PI, 0); ctx.stroke(); ctx.lineWidth = 8; ctx.strokeStyle = '#C8D2DE'; ctx.stroke(); glossy(ctx, () => rrect(ctx, 22, 52, 84, 64, 14), '#FFB42E'); flat(ctx, () => { circle(ctx, 64, 78, 9); }, OUT, null); ctx.fillStyle = OUT; rrect(ctx, 60, 80, 8, 20, 4); ctx.fill(); }));
  I.push(uiIcon('home', (ctx) => { glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(14, 64); ctx.lineTo(64, 18); ctx.lineTo(114, 64); ctx.lineTo(100, 64); ctx.lineTo(100, 112); ctx.lineTo(28, 112); ctx.lineTo(28, 64); ctx.closePath(); }, '#FF8A3A'); glossy(ctx, () => rrect(ctx, 52, 74, 24, 38, 6), '#7A4A1E', 4); }));
  I.push(uiIcon('map', (ctx) => { glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(10, 30); ctx.lineTo(44, 18); ctx.lineTo(84, 30); ctx.lineTo(118, 18); ctx.lineTo(118, 98); ctx.lineTo(84, 110); ctx.lineTo(44, 98); ctx.lineTo(10, 110); ctx.closePath(); }, '#7AD07A'); ctx.strokeStyle = 'rgba(42,26,58,0.35)'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(44, 18); ctx.lineTo(44, 98); ctx.moveTo(84, 30); ctx.lineTo(84, 110); ctx.stroke(); ctx.setLineDash([7, 6]); ctx.strokeStyle = '#E23A4A'; ctx.lineWidth = 5; ctx.beginPath(); ctx.moveTo(24, 90); ctx.quadraticCurveTo(60, 40, 98, 52); ctx.stroke(); ctx.setLineDash([]); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(92, 44); ctx.lineTo(106, 58); ctx.moveTo(106, 44); ctx.lineTo(92, 58); }, null, null); ctx.strokeStyle = '#E23A4A'; ctx.lineWidth = 6; ctx.beginPath(); ctx.moveTo(92, 42); ctx.lineTo(106, 58); ctx.moveTo(106, 42); ctx.lineTo(92, 58); ctx.stroke(); }));
  I.push(uiIcon('shop', (ctx) => { ctx.lineWidth = 10; ctx.strokeStyle = OUT; ctx.beginPath(); ctx.arc(64, 44, 22, Math.PI, 0); ctx.stroke(); glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(18, 44); ctx.lineTo(110, 44); ctx.lineTo(102, 114); ctx.lineTo(26, 114); ctx.closePath(); }, '#9A6AFF'); coinFace(ctx, 64, 80, 20); }));
  I.push(uiIcon('palette', (ctx) => { glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(64, 12); ctx.bezierCurveTo(130, 12, 128, 92, 92, 96); ctx.bezierCurveTo(74, 98, 84, 116, 64, 116); ctx.bezierCurveTo(4, 116, 4, 12, 64, 12); ctx.closePath(); }, '#F6E2B8'); for (const [x, y, c] of [[40, 44, '#E23A4A'], [64, 32, '#FFD23A'], [90, 44, '#3DB6F0'], [36, 74, '#5BD14A']]) flat(ctx, () => circle(ctx, x, y, 11), c, OUT, 4); }));
  I.push(uiIcon('profile', (ctx) => { glossy(ctx, () => circle(ctx, 64, 44, 28), '#FF9A5A'); glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(16, 116); ctx.bezierCurveTo(18, 74, 110, 74, 112, 116); ctx.closePath(); }, '#3DB6F0'); }));
  I.push(uiIcon('gear', (ctx) => { glossy(ctx, () => { ctx.beginPath(); for (let i = 0; i < 16; i++) { const a = i / 16 * Math.PI * 2, q = (i % 2) ? 56 : 44; i ? ctx.lineTo(64 + Math.cos(a) * q, 64 + Math.sin(a) * q) : ctx.moveTo(64 + Math.cos(a) * q, 64 + Math.sin(a) * q); } ctx.closePath(); }, '#9AA6B4'); flat(ctx, () => circle(ctx, 64, 64, 16), '#F4F6FA', OUT, 6); }));
  I.push(uiIcon('play', (ctx) => glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(32, 18); ctx.lineTo(110, 64); ctx.lineTo(32, 110); ctx.closePath(); }, '#5BD14A')));
  I.push(uiIcon('pause', (ctx) => { glossy(ctx, () => rrect(ctx, 24, 18, 28, 92, 10), '#FFD23A'); glossy(ctx, () => rrect(ctx, 76, 18, 28, 92, 10), '#FFD23A'); }));
  I.push(uiIcon('music', (ctx) => { ctx.lineWidth = 12; ctx.strokeStyle = OUT; ctx.beginPath(); ctx.moveTo(48, 92); ctx.lineTo(48, 24); ctx.lineTo(104, 14); ctx.lineTo(104, 82); ctx.stroke(); ctx.lineWidth = 6; ctx.strokeStyle = '#FF7AC0'; ctx.stroke(); glossy(ctx, () => ellipse(ctx, 36, 96, 18, 14, -0.3), '#FF7AC0'); glossy(ctx, () => ellipse(ctx, 92, 86, 18, 14, -0.3), '#FF7AC0'); }));
  I.push(uiIcon('sound', (ctx) => { glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(14, 46); ctx.lineTo(40, 46); ctx.lineTo(70, 18); ctx.lineTo(70, 110); ctx.lineTo(40, 82); ctx.lineTo(14, 82); ctx.closePath(); }, '#3DB6F0'); ctx.strokeStyle = OUT; ctx.lineCap = 'round'; for (const r of [20, 38]) { ctx.lineWidth = 10; ctx.beginPath(); ctx.arc(74, 64, r, -0.8, 0.8); ctx.stroke(); } ctx.strokeStyle = '#3DB6F0'; for (const r of [20, 38]) { ctx.lineWidth = 5; ctx.beginPath(); ctx.arc(74, 64, r, -0.8, 0.8); ctx.stroke(); } }));
  I.push(uiIcon('vibrate', (ctx) => { glossy(ctx, () => rrect(ctx, 40, 14, 48, 100, 12), '#9A6AFF'); flat(ctx, () => rrect(ctx, 48, 24, 32, 70, 6), '#E8E0FF', null); ctx.strokeStyle = OUT; ctx.lineWidth = 6; ctx.lineCap = 'round'; for (const s of [-1, 1]) { ctx.beginPath(); ctx.moveTo(64 + s * 38, 40); ctx.lineTo(64 + s * 46, 52); ctx.lineTo(64 + s * 38, 64); ctx.lineTo(64 + s * 46, 76); ctx.lineTo(64 + s * 38, 88); ctx.stroke(); } }));
  I.push(uiIcon('info', (ctx) => { glossy(ctx, () => circle(ctx, 64, 64, 52), '#3DB6F0'); ctx.fillStyle = '#fff'; circle(ctx, 64, 38, 9); ctx.fill(); rrect(ctx, 56, 54, 16, 46, 6); ctx.fill(); }));
  I.push(uiIcon('check', (ctx) => { glossy(ctx, () => circle(ctx, 64, 64, 52), '#5BD14A'); ctx.strokeStyle = '#fff'; ctx.lineWidth = 14; ctx.lineCap = 'round'; ctx.lineJoin = 'round'; ctx.beginPath(); ctx.moveTo(38, 66); ctx.lineTo(56, 84); ctx.lineTo(92, 46); ctx.stroke(); }));
  I.push(uiIcon('close', (ctx) => { glossy(ctx, () => circle(ctx, 64, 64, 52), '#F2384E'); ctx.strokeStyle = '#fff'; ctx.lineWidth = 14; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(44, 44); ctx.lineTo(84, 84); ctx.moveTo(84, 44); ctx.lineTo(44, 84); ctx.stroke(); }));
  I.push(uiIcon('back', (ctx) => { glossy(ctx, () => circle(ctx, 64, 64, 52), '#FF8A3A'); ctx.strokeStyle = '#fff'; ctx.lineWidth = 14; ctx.lineCap = 'round'; ctx.lineJoin = 'round'; ctx.beginPath(); ctx.moveTo(72, 36); ctx.lineTo(44, 64); ctx.lineTo(72, 92); ctx.stroke(); }));
  I.push(uiIcon('trophy', (ctx) => { ctx.lineWidth = 10; ctx.strokeStyle = OUT; ctx.beginPath(); ctx.arc(28, 44, 16, Math.PI * 0.5, Math.PI * 1.5); ctx.arc(100, 44, 16, Math.PI * 1.5, Math.PI * 0.5); ctx.stroke(); glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(28, 18); ctx.lineTo(100, 18); ctx.bezierCurveTo(100, 70, 80, 80, 64, 82); ctx.bezierCurveTo(48, 80, 28, 70, 28, 18); ctx.closePath(); }, '#FFC23A'); glossy(ctx, () => rrect(ctx, 54, 80, 20, 16, 4), '#E8A21E', 4); glossy(ctx, () => rrect(ctx, 34, 96, 60, 18, 6), '#8A5A34', 4); }));
  I.push(uiIcon('calendar', (ctx) => { glossy(ctx, () => rrect(ctx, 14, 22, 100, 92, 14), '#F4F6FA'); glossy(ctx, () => rrect(ctx, 14, 22, 100, 28, [14, 14, 0, 0]), '#F2384E'); ctx.fillStyle = OUT; for (let r = 0; r < 3; r++) for (let c = 0; c < 4; c++) { rrect(ctx, 26 + c * 22, 60 + r * 16, 12, 9, 3); ctx.fill(); } ctx.fillStyle = '#5BD14A'; rrect(ctx, 70, 76, 12, 9, 3); ctx.fill(); }));
  I.push(uiIcon('gift', (ctx) => { glossy(ctx, () => rrect(ctx, 18, 54, 92, 60, 10), '#9A6AFF'); glossy(ctx, () => rrect(ctx, 12, 38, 104, 22, 8), '#B48AFF'); flat(ctx, () => rrect(ctx, 56, 38, 16, 76, 3), '#FFD23A', OUT, 4); for (const s of [-1, 1]) glossy(ctx, () => ellipse(ctx, 64 + s * 18, 28, 18, 11, s * 0.4), '#FFD23A', 4); }));
  I.push(uiIcon('wheel', (ctx) => { const cols = ['#F2384E', '#FFD23A', '#5BD14A', '#3DB6F0', '#9A6AFF', '#FF8A3A']; for (let i = 0; i < 6; i++) { ctx.beginPath(); ctx.moveTo(64, 64); ctx.arc(64, 64, 52, i / 6 * Math.PI * 2, (i + 1) / 6 * Math.PI * 2); ctx.closePath(); ctx.fillStyle = cols[i]; ctx.fill(); } ctx.lineWidth = 6; ctx.strokeStyle = OUT; circle(ctx, 64, 64, 52); ctx.stroke(); flat(ctx, () => circle(ctx, 64, 64, 12), '#F4F6FA', OUT, 4); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(52, 4); ctx.lineTo(76, 4); ctx.lineTo(64, 24); ctx.closePath(); }, '#F4F6FA', OUT, 4); }));
  I.push(uiIcon('mission', (ctx) => { glossy(ctx, () => rrect(ctx, 22, 14, 84, 100, 10), '#F6E2B8'); ctx.strokeStyle = OUT; ctx.lineWidth = 5; ctx.lineCap = 'round'; for (let i = 0; i < 3; i++) { ctx.beginPath(); ctx.moveTo(56, 40 + i * 24); ctx.lineTo(90, 40 + i * 24); ctx.stroke(); } ctx.strokeStyle = '#5BD14A'; ctx.lineWidth = 6; for (let i = 0; i < 2; i++) { ctx.beginPath(); ctx.moveTo(34, 40 + i * 24); ctx.lineTo(40, 46 + i * 24); ctx.lineTo(48, 34 + i * 24); ctx.stroke(); } }));
  I.push(uiIcon('bolt', (ctx) => glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(78, 8); ctx.lineTo(30, 72); ctx.lineTo(60, 72); ctx.lineTo(46, 120); ctx.lineTo(98, 52); ctx.lineTo(68, 52); ctx.closePath(); }, '#FFD23A')));
  I.push(uiIcon('ad', (ctx) => { glossy(ctx, () => rrect(ctx, 10, 26, 108, 78, 14), '#3DB6F0'); flat(ctx, () => rrect(ctx, 20, 36, 88, 58, 8), '#E8F6FF', null); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(54, 48); ctx.lineTo(80, 65); ctx.lineTo(54, 82); ctx.closePath(); }, '#F2384E', OUT, 3); ctx.strokeStyle = OUT; ctx.lineWidth = 6; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(44, 10); ctx.lineTo(60, 26); ctx.moveTo(84, 10); ctx.lineTo(68, 26); ctx.stroke(); }));
  I.push(uiIcon('crown', (ctx) => glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(14, 104); ctx.lineTo(10, 36); ctx.lineTo(40, 62); ctx.lineTo(64, 18); ctx.lineTo(88, 62); ctx.lineTo(118, 36); ctx.lineTo(114, 104); ctx.closePath(); }, '#F6C431')));
  I.push(uiIcon('plus', (ctx) => { glossy(ctx, () => circle(ctx, 64, 64, 52), '#5BD14A'); ctx.strokeStyle = '#fff'; ctx.lineWidth = 16; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(64, 36); ctx.lineTo(64, 92); ctx.moveTo(36, 64); ctx.lineTo(92, 64); ctx.stroke(); }));
  I.push(uiIcon('replay', (ctx) => { glossy(ctx, () => circle(ctx, 64, 64, 52), '#3DB6F0'); ctx.strokeStyle = '#fff'; ctx.lineWidth = 12; ctx.lineCap = 'round'; ctx.beginPath(); ctx.arc(64, 66, 26, -2.4, 2.2); ctx.stroke(); flat(ctx, () => { ctx.beginPath(); ctx.moveTo(30, 32); ctx.lineTo(52, 40); ctx.lineTo(34, 56); ctx.closePath(); }, '#fff', null); }));
  I.push(uiIcon('share', (ctx) => { glossy(ctx, () => circle(ctx, 64, 64, 52), '#9A6AFF'); ctx.strokeStyle = '#fff'; ctx.lineWidth = 7; ctx.beginPath(); ctx.moveTo(84, 40); ctx.lineTo(44, 64); ctx.lineTo(84, 88); ctx.stroke(); for (const [x, y] of [[84, 40], [44, 64], [84, 88]]) flat(ctx, () => circle(ctx, x, y, 11), '#fff', null); }));
  I.push(uiIcon('doc', (ctx) => { glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(24, 10); ctx.lineTo(82, 10); ctx.lineTo(106, 34); ctx.lineTo(106, 118); ctx.lineTo(24, 118); ctx.closePath(); }, '#F4F6FA'); ctx.strokeStyle = '#9AA6B4'; ctx.lineWidth = 6; ctx.lineCap = 'round'; for (let i = 0; i < 4; i++) { ctx.beginPath(); ctx.moveTo(40, 50 + i * 16); ctx.lineTo(90, 50 + i * 16); ctx.stroke(); } }));
  I.push(uiIcon('shield', (ctx) => glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(64, 10); ctx.lineTo(110, 26); ctx.bezierCurveTo(110, 80, 90, 104, 64, 118); ctx.bezierCurveTo(38, 104, 18, 80, 18, 26); ctx.closePath(); }, '#3DB6F0')));
  I.push(uiIcon('magnet', (ctx) => { ctx.lineCap = 'butt'; ctx.lineWidth = 34; ctx.strokeStyle = OUT; ctx.beginPath(); ctx.arc(64, 54, 34, Math.PI, 0); ctx.lineTo(98, 100); ctx.moveTo(30, 54); ctx.lineTo(30, 100); ctx.stroke(); ctx.lineWidth = 24; ctx.strokeStyle = '#F2384E'; ctx.beginPath(); ctx.arc(64, 54, 34, Math.PI, 0); ctx.lineTo(98, 84); ctx.moveTo(30, 54); ctx.lineTo(30, 84); ctx.stroke(); ctx.strokeStyle = '#E8EEF6'; ctx.beginPath(); ctx.moveTo(30, 86); ctx.lineTo(30, 104); ctx.moveTo(98, 86); ctx.lineTo(98, 104); ctx.stroke(); }));
  I.push(uiIcon('double', (ctx) => { coinFace(ctx, 50, 70, 38); coinFace(ctx, 78, 56, 38); }));
  I.push(uiIcon('lantern', (ctx) => { glow(ctx, 64, 66, 64, '#FFC85A', 0.8); glossy(ctx, () => smoothPoly(ctx, [[38, 30], [90, 30], [100, 66], [90, 104], [38, 104], [28, 66]]), '#FFC85A'); glossy(ctx, () => rrect(ctx, 44, 14, 40, 14, 5), '#6A5A7A', 4); }));
  I.push(uiIcon('flag', (ctx) => { glossy(ctx, () => rrect(ctx, 26, 10, 12, 110, 5), '#8A5A34', 4); glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(38, 14); ctx.quadraticCurveTo(70, 4, 108, 22); ctx.lineTo(108, 62); ctx.quadraticCurveTo(70, 48, 38, 60); ctx.closePath(); }, '#5BD14A'); }));
  I.push(uiIcon('skull', (ctx) => { glossy(ctx, () => { ctx.beginPath(); ctx.arc(64, 54, 42, Math.PI * 0.85, Math.PI * 2.15); ctx.lineTo(86, 112); ctx.lineTo(42, 112); ctx.closePath(); }, '#F4F6FA'); ctx.fillStyle = OUT; ellipse(ctx, 48, 58, 11, 13); ctx.fill(); ellipse(ctx, 80, 58, 11, 13); ctx.fill(); }));
  I.push(uiIcon('timer', (ctx) => { glossy(ctx, () => circle(ctx, 64, 70, 48), '#F4F6FA'); glossy(ctx, () => rrect(ctx, 54, 6, 20, 16, 5), '#F2384E', 4); ctx.strokeStyle = OUT; ctx.lineWidth = 8; ctx.lineCap = 'round'; ctx.beginPath(); ctx.moveTo(64, 70); ctx.lineTo(64, 40); ctx.moveTo(64, 70); ctx.lineTo(84, 82); ctx.stroke(); }));
  I.push(uiIcon('rocket', (ctx) => { glossy(ctx, () => { ctx.beginPath(); ctx.moveTo(64, 8); ctx.bezierCurveTo(92, 30, 92, 70, 82, 94); ctx.lineTo(46, 94); ctx.bezierCurveTo(36, 70, 36, 30, 64, 8); ctx.closePath(); }, '#F4F6FA'); flat(ctx, () => circle(ctx, 64, 50, 12), '#3DB6F0', OUT, 5); glow(ctx, 64, 106, 22, '#FF8A3A', 1); }));
  I.push(uiIcon('paw', (ctx) => { glossy(ctx, () => ellipse(ctx, 64, 82, 30, 26), '#FF9A5A'); for (const [x, y] of [[30, 50], [50, 30], [78, 30], [98, 50]]) glossy(ctx, () => ellipse(ctx, x, y, 13, 16), '#FF9A5A', 5); }));
  return I;
}

/** Store previews: Rufi wearing each skin, rendered with the rig. */
const SKINS = [
  { id: 'explorer', fur: 'amber', hat: 'goggles', body: 'satchel', scarf: '#22B5A8' },
  { id: 'ninja', fur: 'amber', hat: 'hat_ninja', scarf: '#2B2F3A' },
  { id: 'astronaut', fur: 'amber', hat: 'hat_astro', body: 'suit_astro', scarf: '#3D7BE0' },
  { id: 'pirate', fur: 'amber', hat: 'hat_pirate', patch: true, scarf: '#D9343A' },
  { id: 'knight', fur: 'amber', hat: 'hat_knight', body: 'armor_body', scarf: '#3D7BE0' },
  { id: 'robo', fur: 'snow', hat: 'hat_robo', scarf: '#FF5A6E' },
  { id: 'snowy', fur: 'snow', hat: 'hat_beanie', scarf: '#3D7BE0' },
  { id: 'wizard', fur: 'amber', hat: 'hat_wizard', scarf: '#5B3FB8' },
  { id: 'samurai', fur: 'amber', hat: 'hat_samurai', scarf: '#B0282E' },
  { id: 'hero', fur: 'shadow', hat: 'hat_hero', scarf: '#E23A4A', eye: 'glow' },
  { id: 'golden', fur: 'golden', hat: 'hat_crown', scarf: '#F6C431' },
  { id: 'shadow', fur: 'shadow', hat: 'goggles', scarf: '#9A6AFF', eye: 'glow' },
];
function storePreviews() {
  const S = {}; for (const f of Object.keys(FURS)) heroSet(f).forEach(s => S[s.name] = s); heroShared().forEach(s => S[s.name] = s);
  const out = SKINS.map(sk => spriteSS('skin_' + sk.id, 220, 240, (ctx) => {
    ctx.translate(118, 226); ctx.scale(1.25, 1.25);
    drawRufi(ctx, S, sk.fur, { eye: sk.eye || 'open', mouth: 'smile', armA: -0.3 }, { hat: sk.hat, body: sk.body, patch: sk.patch, scarf: sk.scarf });
  }));
  const pet = (id, name) => spriteSS('petui_' + id, 160, 160, (ctx) => { const s = pets().find(p => p.name === name); ctx.drawImage(s.canvas, 80 - s.w, 80 - s.h, s.w * 2, s.h * 2); });
  out.push(pet('firefly', 'pet_firefly_0'), pet('bot', 'pet_bot_0'), pet('owl', 'pet_owl_0'), pet('dragon', 'pet_dragon_0'));
  out.push(spriteSS('rufi_hero_pose', 300, 320, (ctx) => { ctx.translate(160, 306); ctx.scale(1.7, 1.7); drawRufi(ctx, S, 'amber', { armA: -2.5, armB: -2.2, eye: 'happy', mouth: 'open', tail: 0.2, bob: 2 }, { body: 'satchel' }); }));
  out.push(spriteSS('rufi_wave', 300, 320, (ctx) => { ctx.translate(160, 306); ctx.scale(1.7, 1.7); drawRufi(ctx, S, 'amber', { armA: -2.8, eye: 'open', mouth: 'open' }, { body: 'satchel' }); }));
  out.push(spriteSS('rufi_jump_pose', 300, 320, (ctx) => { ctx.translate(160, 300); ctx.scale(1.7, 1.7); drawRufi(ctx, S, 'amber', { legA: 0.5, legB: -0.2, armA: -2.4, armB: -2.0, tail: 0.5, eye: 'focus', mouth: 'open' }, { body: 'satchel' }); }));
  return out;
}

/** Adaptive icon layers (432x432 = 108dp @4x) and the Play Store icon. */
function appIcons() {
  const S = {}; heroSet('amber').forEach(s => S[s.name] = s); heroShared().forEach(s => S[s.name] = s);
  const bg = (ctx, w) => {
    ctx.fillStyle = rad(ctx, w * 0.5, w * 0.38, w * 0.05, w * 0.5, w * 0.5, w * 0.75, [[0, '#7FD8FF'], [0.55, '#2C6BD8'], [1, '#1A2E7A']]); ctx.fillRect(0, 0, w, w);
    ctx.save(); ctx.globalAlpha = 0.18; ctx.fillStyle = '#ffffff'; for (let i = 0; i < 12; i++) { ctx.beginPath(); ctx.moveTo(w / 2, w * 0.44); const a = i / 12 * Math.PI * 2; ctx.lineTo(w / 2 + Math.cos(a) * w, w * 0.44 + Math.sin(a) * w); ctx.lineTo(w / 2 + Math.cos(a + 0.18) * w, w * 0.44 + Math.sin(a + 0.18) * w); ctx.closePath(); ctx.fill(); } ctx.restore();
    ctx.fillStyle = '#5BD14A'; ctx.beginPath(); ctx.ellipse(w * 0.5, w * 1.02, w * 0.75, w * 0.26, 0, 0, Math.PI * 2); ctx.fill();
  };
  const fg = (ctx, w, k) => {
    glow(ctx, w * 0.76, w * 0.36, w * 0.2, '#FFC85A', 0.9);
    ctx.save(); ctx.translate(w * 0.76, w * 0.36); ctx.scale(w / 432 * 0.9, w / 432 * 0.9); ctx.rotate(0.2); ctx.drawImage(levelObjects().find(o => o.name === 'lantern_big').canvas, -65, -80); ctx.restore();
    ctx.save(); ctx.translate(w * 0.46, w * 0.8); ctx.scale(w / 432 * 1.75 * k, w / 432 * 1.75 * k);
    drawRufi(ctx, S, 'amber', { armA: -2.6, armB: -0.6, eye: 'happy', mouth: 'open', tail: 0.25 }, { body: 'satchel' });
    ctx.restore();
  };
  return [
    sprite('icon_bg', 432, 432, (ctx) => bg(ctx, 432)),
    spriteSS('icon_fg', 432, 432, (ctx) => fg(ctx, 432, 0.82)),
    spriteSS('icon_mono', 432, 432, (ctx) => { fg(ctx, 432, 0.82); ctx.globalCompositeOperation = 'source-in'; ctx.fillStyle = '#ffffff'; ctx.fillRect(0, 0, 432, 432); }),
    spriteSS('icon_play512', 512, 512, (ctx) => { bg(ctx, 512); fg(ctx, 512, 1.0); }),
    spriteSS('splash_icon', 288, 288, (ctx) => { glow(ctx, 144, 140, 140, '#FFC85A', 0.5); ctx.save(); ctx.translate(144, 250); ctx.scale(1.35, 1.35); drawRufi(ctx, S, 'amber', { armA: -2.6, eye: 'happy', mouth: 'open' }, { body: 'satchel' }); ctx.restore(); }),
  ];
}
