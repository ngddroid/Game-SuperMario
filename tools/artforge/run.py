#!/usr/bin/env python3
"""Render an artforge HTML page in headless Chrome and write the images it emits.
The page must put JSON {"images": {name: dataURL}, "meta": {...}} into <pre id="out">."""
import base64, json, os, re, subprocess, sys, html, tempfile, shutil

CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
PROFILE = "/private/tmp/claude-501/-Users-ngd-vi--claude-spares-spare-WIz45X/cc43d2bf-1c56-4b26-880b-4d1553a8cd4d/scratchpad/chrome-prof"

def render(page, query=""):
    url = "file://" + os.path.abspath(page) + (("?" + query) if query else "")
    os.makedirs(PROFILE, exist_ok=True)
    prof = tempfile.mkdtemp(dir=PROFILE)
    out = subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--no-first-run", f"--user-data-dir={prof}",
                          "--virtual-time-budget=120000", "--run-all-compositor-stages-before-draw",
                          "--js-flags=--max-old-space-size=4096", "--dump-dom", url],
                         capture_output=True, text=True, timeout=600)
    shutil.rmtree(prof, ignore_errors=True)
    m = re.search(r'<pre id="out">(.*?)</pre>', out.stdout, re.S)
    if not m:
        sys.stderr.write(out.stdout[-2000:] + "\n" + out.stderr[-3000:])
        raise SystemExit("no output from page")
    return json.loads(html.unescape(m.group(1)))

def save_images(data, outdir):
    os.makedirs(outdir, exist_ok=True)
    for name, url in data.get("images", {}).items():
        b = base64.b64decode(url.split(",", 1)[1])
        with open(os.path.join(outdir, name + ".png"), "wb") as f:
            f.write(b)
    return list(data.get("images", {}).keys())

if __name__ == "__main__":
    page, outdir = sys.argv[1], sys.argv[2]
    q = sys.argv[3] if len(sys.argv) > 3 else ""
    data = render(page, q)
    if "error" in data: print("PAGE ERROR:", data["error"])
    names = save_images(data, outdir)
    print("wrote", len(names), "images to", outdir)
