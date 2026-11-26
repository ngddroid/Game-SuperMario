#!/usr/bin/env python3
"""Build all game art: atlases -> app/src/main/assets/atlas, UI icons + animal previews -> res/drawable-nodpi, store icon -> docs/store.
Targets: main, ui, animals, animal_previews, bgs, realm:<key>  (no args = all)."""
import base64, io, os, sys
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from run import render

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
ASSETS = os.path.join(ROOT, 'app/src/main/assets/atlas')
DRAW = os.path.join(ROOT, 'app/src/main/res/drawable-nodpi')
STORE = os.path.join(ROOT, 'docs/store')
REALMS = ['meadow', 'forest', 'caves', 'desert', 'frost', 'lagoon', 'candy', 'volcano', 'grove', 'clockwork']

def decode(url):
    return Image.open(io.BytesIO(base64.b64decode(url.split(',', 1)[1])))

BG = os.path.join(ROOT, 'app/src/main/assets/bg')

def build_bgs():
    data = render(os.path.join(HERE, 'bgs.html'))
    if 'error' in data:
        raise SystemExit(f'bgs: {data["error"]}')
    os.makedirs(BG, exist_ok=True); total = 0
    for name, url in data['images'].items():
        path = os.path.join(BG, name + '.webp')
        decode(url).save(path, 'WEBP', quality=90, method=6, alpha_quality=100)
        total += os.path.getsize(path)
    return f"bgs: {len(data['images'])} panoramas, {total // 1024}KB"

def build(target):
    if target == 'bgs':
        return build_bgs()
    data = render(os.path.join(HERE, 'build.html'), 'target=' + target)
    if 'error' in data:
        raise SystemExit(f'{target}: {data["error"]}')
    out = []
    for a in data.get('atlases', []):
        im = decode(a['png'])
        path = os.path.join(ASSETS, a['name'] + '.webp')
        im.save(path, 'WEBP', lossless=True, quality=100, method=6)
        with open(os.path.join(ASSETS, a['name'] + '.txt'), 'w') as f:
            f.write(a['regions'] + '\n')
        out.append(f"{a['name']} {a['w']}x{a['h']} {os.path.getsize(path)//1024}KB")
    for name, url in data.get('images', {}).items():
        im = decode(url)
        if name == 'icon_play512':
            os.makedirs(STORE, exist_ok=True); im.convert('RGB').save(os.path.join(STORE, 'icon_512.png')); continue
        im.save(os.path.join(DRAW, name + '.png'), optimize=True)
    if data.get('images'): out.append(f"{len(data['images'])} ui images")
    if data.get('catalog'):
        with open(os.path.join(HERE, 'animals_catalog.txt'), 'w') as f:
            f.write(data['catalog'])
        out.append(f"{data['catalog'].count(chr(10))} animals in catalog")
    return target + ': ' + ', '.join(out)

if __name__ == '__main__':
    os.makedirs(ASSETS, exist_ok=True); os.makedirs(DRAW, exist_ok=True)
    targets = sys.argv[1:] or (['main', 'ui', 'animals', 'animal_previews', 'bgs'] + ['realm:' + r for r in REALMS])
    with ThreadPoolExecutor(4) as ex:
        for line in ex.map(build, targets):
            print(line)
