"""
Extractor incremental de avatares PTCGL.
- Thumbnails (-t) de ropa/accesorios -> avatares/thumbnails/
- Texturas de avatar/ropa nuevas      -> avatares/texturas/<bundle>/
Solo extrae lo que no exista todavia.
"""

import UnityPy
import re
import sys
from pathlib import Path

CACHE = Path("C:/Users/msi/AppData/LocalLow/Unity/pokemon_Pokemon TCG Live")
DEST  = Path(__file__).parent.parent / "FE/public/assets/ptcgl/avatares"

sys.stdout.reconfigure(encoding='utf-8')

PREFIXES = ("avatar_", "eyebrows_", "body_", "hair_", "upper_", "lower_",
            "hat_", "shoes_", "glasses_", "bag_", "gloves_", "socks_",
            "accessory_", "facialhair_", "eyes_", "outfit_")

def safe(n): return re.sub(r'[|<>:"/\\?*]', '_', n)

def bundle_file(folder: Path):
    for f in folder.iterdir():
        if f.name == '__lock' or f.name.startswith('.'): continue
        if f.is_file(): return f
        if (f / "__data").exists(): return f / "__data"
    return None

def extract(bundle, out_dir: Path, min_size=8):
    out_dir.mkdir(parents=True, exist_ok=True)
    env = UnityPy.load(str(bundle))
    n = 0
    for obj in env.objects:
        if obj.type.name != "Texture2D": continue
        try:
            d = obj.read()
            if d.m_Width < min_size: continue
            out = out_dir / f"{safe(d.m_Name)}.png"
            if not out.exists():
                d.image.save(str(out))
                n += 1
        except Exception: pass
    return n

thumbs = tex = 0
for folder in sorted(CACHE.iterdir()):
    name = folder.name.lower()
    if not name.startswith(PREFIXES): continue
    b = bundle_file(folder)
    if not b: continue
    if name.endswith("-t"):
        thumbs += extract(b, DEST / "thumbnails")
    else:
        out = DEST / "texturas" / folder.name
        if out.exists(): continue
        tex += extract(b, out)

print(f"Thumbnails nuevos: {thumbs}")
print(f"Texturas nuevas:   {tex}")
print(f"Destino: {DEST}")
