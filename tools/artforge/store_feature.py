#!/usr/bin/env python3
"""Play Store feature graphic (1024x500, 24-bit PNG, no alpha): painted meadow backdrop + real game sprites + title.
Renders store.html (character overlay) in headless Chrome, then composes with PIL -> docs/store/feature_graphic_1024x500.png"""
import base64, io, os, sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter
sys.path.insert(0, os.path.dirname(__file__))
from run import render

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
W, H = 1024, 500
FONT = os.path.join(ROOT, 'app/src/main/res/font/lilita_one.ttf')

def main():
    data = render(os.path.join(HERE, 'store.html'))
    if 'error' in data: raise SystemExit(data['error'])
    chars = Image.open(io.BytesIO(base64.b64decode(data['images']['feature_chars'].split(',', 1)[1]))).convert('RGBA')
    bg = Image.open(os.path.join(ROOT, 'app/src/main/res/drawable-nodpi/scene_meadow.webp')).convert('RGBA')
    s = max(W / bg.width, H / bg.height)
    bg = bg.resize((round(bg.width * s), round(bg.height * s)), Image.LANCZOS)
    ox, oy = (bg.width - W) // 2, (bg.height - H) // 2
    bg = bg.crop((ox, oy, ox + W, oy + H))
    shade = Image.new('L', (W, H), 0); d = ImageDraw.Draw(shade)
    for x in range(W): d.line([(x, 0), (x, H)], fill=int(max(0, 1 - x / 520) ** 1.6 * 110))
    dark = Image.new('RGBA', (W, H), (16, 28, 80, 255)); dark.putalpha(shade); bg.alpha_composite(dark)
    bg.alpha_composite(chars)

    def title(txt, size, x, y, top, bot, stroke, sw):
        f = ImageFont.truetype(FONT, size)
        m = Image.new('L', (W, H), 0); ImageDraw.Draw(m).text((x, y), txt, font=f, fill=255)
        st = Image.new('L', (W, H), 0); ImageDraw.Draw(st).text((x, y), txt, font=f, fill=255, stroke_width=sw, stroke_fill=255)
        sh = Image.new('RGBA', (W, H), (10, 10, 40, 255)); sh.putalpha(st.filter(ImageFilter.GaussianBlur(6)).point(lambda v: int(v * 0.55))); bg.alpha_composite(sh, (0, 6))
        sl = Image.new('RGBA', (W, H), stroke + (255,)); sl.putalpha(st); bg.alpha_composite(sl)
        g = Image.new('RGBA', (W, H)); gd = ImageDraw.Draw(g); bb = m.getbbox()
        for yy in range(bb[1], bb[3] + 1):
            t = (yy - bb[1]) / max(1, bb[3] - bb[1]); gd.line([(0, yy), (W, yy)], fill=tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3)) + (255,))
        g.putalpha(m); bg.alpha_composite(g)

    title('Lantern', 112, 48, 92, (255, 246, 200), (255, 190, 60), (90, 40, 10), 9)
    title('Leap', 112, 96, 200, (255, 246, 200), (255, 170, 40), (90, 40, 10), 9)
    title("Rufi's Adventure", 40, 62, 330, (255, 255, 255), (200, 235, 255), (30, 40, 100), 6)
    out = os.path.join(ROOT, 'docs/store/feature_graphic_1024x500.png')
    bg.convert('RGB').save(out); print('wrote', out)

if __name__ == '__main__':
    main()
