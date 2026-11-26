// Rufi rig layout (pixels at 128 px/tile, origin = feet centre, y up). Mirrored in Kotlin (RufiRig.kt).
'use strict';
const RIG = {
  hip: [0, 27],
  backLeg: [-7, 27], frontLeg: [6, 27],
  body: [0, 22],
  tail: [-13, 30],
  backArm: [-8, 60], frontArm: [11, 59],
  neck: [4, 63],
  scarf: [5, 62],
  // head-local (origin head pivot, y up)
  earBack: [-24, 64], earFront: [20, 67],
  eyeBack: [-7, 34], eyeFront: [22, 34],
  mouth: [15, 15],
  goggles: [4, 58],
  tailRest: -0.05,
};
// per-accessory head-local anchor (x, y) — where the accessory pivot sits on the head
const HAT_POS = { goggles: [4, 58], hat_ninja: [4, 56], hat_astro: [4, 6], hat_pirate: [4, 70], hat_knight: [4, 8], hat_robo: [6, 40], hat_beanie: [4, 62],
  hat_wizard: [2, 66], hat_samurai: [4, 64], hat_hero: [8, 36], hat_crown: [4, 70], eyepatch: [22, 36] };
// Draw sprite `s` so its pivot lands at (x,y) (y up, world px), rotation (rad, ccw), scale.
function placeSprite(ctx, s, x, y, rot = 0, sx = 1, sy = 1, alpha = 1, tint = null) {
  ctx.save(); if (tint) ctx.filter = 'brightness(0.72) saturate(0.9)'; ctx.translate(x, -y); ctx.rotate(-rot); ctx.scale(sx, sy); ctx.globalAlpha = alpha;
  ctx.drawImage(s.canvas, -s.px, -s.py);
  ctx.restore();
}
/** pose: {legA, legB, armA, armB, lean, headTilt, bob, tail, eye, mouth, squashX, squashY, earA, earB} */
// opts.prefix (e.g. 'an_fox_') draws another character's 6 parts with the same rig; default = Rufi fur parts.
function drawRufi(ctx, S, fur, pose, opts = {}) {
  const pre = opts.prefix || `rufi_${fur}_`;
  const g = n => S[pre + n], sh = n => S[`rufi_${n}`];
  const p = Object.assign({ legA: 0, legB: 0, armA: 0, armB: 0, lean: 0, headTilt: 0, bob: 0, tail: 0, eye: 'open', mouth: 'smile', sx: 1, sy: 1, earA: 0, earB: 0 }, pose);
  ctx.save(); ctx.scale(p.sx, p.sy);
  const dark = 'rgba(20,10,30,0.28)';
  placeSprite(ctx, g('tail'), RIG.tail[0], RIG.tail[1] + p.bob, RIG.tailRest + p.tail);
  placeSprite(ctx, g('leg'), RIG.backLeg[0], RIG.backLeg[1] + p.bob * 0.3, p.legB, 1, 1, 1, dark);
  placeSprite(ctx, g('arm'), RIG.backArm[0], RIG.backArm[1] + p.bob, p.armB, 1, 1, 1, dark);
  placeSprite(ctx, g('leg'), RIG.frontLeg[0], RIG.frontLeg[1] + p.bob * 0.3, p.legA);
  placeSprite(ctx, g('body'), RIG.body[0], RIG.body[1] + p.bob, p.lean);
  if (opts.body) placeSprite(ctx, sh(opts.body), RIG.body[0], RIG.body[1] + p.bob, p.lean);
  placeSprite(ctx, tinted(sh('scarf_knot'), opts.scarf || '#22B5A8'), RIG.scarf[0], RIG.scarf[1] + p.bob, p.lean);
  // head group
  ctx.save(); ctx.translate(RIG.neck[0], -(RIG.neck[1] + p.bob)); ctx.rotate(-p.headTilt);
  placeSprite(ctx, g('ear'), RIG.earBack[0], RIG.earBack[1], 0.28 + p.earB, 1, 1, 1, 'rgba(20,10,30,0.18)');
  placeSprite(ctx, g('head'), 0, 0, 0);
  placeSprite(ctx, g('ear'), RIG.earFront[0], RIG.earFront[1], -0.22 + p.earA);
  placeSprite(ctx, sh('eye_' + p.eye), RIG.eyeBack[0], RIG.eyeBack[1], 0, 0.9, 1);
  placeSprite(ctx, sh('eye_' + p.eye), RIG.eyeFront[0], RIG.eyeFront[1], 0, 1, 1);
  placeSprite(ctx, sh('mouth_' + p.mouth), RIG.mouth[0], RIG.mouth[1], 0);
  if (opts.hat !== null) { const hn = opts.hat || 'goggles'; const hp = HAT_POS[hn]; placeSprite(ctx, sh(hn), hp[0], hp[1], 0); }
  if (opts.patch) placeSprite(ctx, sh('eyepatch'), HAT_POS.eyepatch[0], HAT_POS.eyepatch[1], 0);
  ctx.restore();
  placeSprite(ctx, g('arm'), RIG.frontArm[0], RIG.frontArm[1] + p.bob, p.armA);
  ctx.restore();
}

const _tintCache = {};
function tinted(s, color) {
  const k = s.name + color; if (_tintCache[k]) return _tintCache[k];
  const c = document.createElement('canvas'); c.width = s.w; c.height = s.h; const x = c.getContext('2d');
  x.drawImage(s.canvas, 0, 0); x.globalCompositeOperation = 'multiply'; x.fillStyle = color; x.fillRect(0, 0, s.w, s.h);
  x.globalCompositeOperation = 'destination-in'; x.drawImage(s.canvas, 0, 0);
  return (_tintCache[k] = { name: k, canvas: c, w: s.w, h: s.h, px: s.px, py: s.py });
}
