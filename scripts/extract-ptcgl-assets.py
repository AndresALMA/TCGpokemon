"""
Extractor de assets de Pokemon TCG Live
Uso: python extract-ptcgl-assets.py

Extrae automaticamente todas las texturas del juego instalado y
del cache de Unity, y las organiza en FE/public/assets/ptcgl/
"""

import UnityPy
import os
import re
import shutil
import sys
from pathlib import Path

# ── Rutas ────────────────────────────────────────────────────────────
GAME_DATA  = Path("C:/Users/msi/The Pokémon Company International/Pokémon Trading Card Game Live/Pokemon TCG Live_Data")
UNITY_CACHE = Path("C:/Users/msi/AppData/LocalLow/Unity/pokemon_Pokemon TCG Live")
DEST       = Path(__file__).parent.parent / "FE/public/assets/ptcgl"

sys.stdout.reconfigure(encoding='utf-8')

# ── Helpers ──────────────────────────────────────────────────────────
def safe_name(name: str) -> str:
    return re.sub(r'[|<>:"/\\?*]', '_', name)

def load_bundle(folder: Path):
    """Encuentra y retorna el path al archivo de bundle dentro de la carpeta."""
    if folder.is_file():
        return folder
    for f in folder.iterdir():
        if f.name == '__lock' or f.name.startswith('.'):
            continue
        if f.is_file():
            return f
        # Estructura __data
        data = f / "__data"
        if data.exists():
            return data
    return None

def extract_textures(source, dest_dir: Path, min_size=32):
    """Extrae todas las Texture2D de un archivo/bundle a dest_dir."""
    dest_dir.mkdir(parents=True, exist_ok=True)
    env = UnityPy.load(str(source))
    count = 0
    for obj in env.objects:
        if obj.type.name != "Texture2D":
            continue
        try:
            d = obj.read()
            if d.m_Width < min_size:
                continue
            out = dest_dir / f"{safe_name(d.m_Name)}.png"
            if not out.exists():
                d.image.save(str(out))
            count += 1
        except Exception:
            pass
    return count

def extract_sprites(source, dest_dir: Path):
    """Extrae Sprites individuales (cortados de atlases)."""
    dest_dir.mkdir(parents=True, exist_ok=True)
    env = UnityPy.load(str(source))
    count = 0
    for obj in env.objects:
        if obj.type.name != "Sprite":
            continue
        try:
            d = obj.read()
            if not d.m_Name or d.image.width < 8:
                continue
            out = dest_dir / f"{safe_name(d.m_Name)}.png"
            if not out.exists():
                d.image.save(str(out))
            count += 1
        except Exception:
            pass
    return count


# ════════════════════════════════════════════════════════════════════
print("=" * 60)
print("  PTCGL Asset Extractor")
print("=" * 60)

total = 0

# ── 1. COSMÉTICOS (cn_ / cs_ / db_ del cache de Unity) ───────────────
print("\n[1/5] Cosmeticos (monedas, fundas, cajas, card backs)...")

def get_cosmetic_category(folder_name: str):
    n = folder_name.lower()
    if n.startswith("cn_back_"):                    return "cosmeticos/cardbacks"
    if n.startswith("cs_") and n.endswith("-t"):    return "cosmeticos/fundas"
    if n.startswith("db_") and n.endswith("-t"):    return "cosmeticos/cajas"
    if (n.startswith("cn_")
            and "_mtl" not in n
            and "_slv" not in n
            and "_back" not in n):                  return "cosmeticos/monedas"
    return None

for folder in sorted(UNITY_CACHE.iterdir()):
    cat = get_cosmetic_category(folder.name)
    if not cat:
        continue
    bundle = load_bundle(folder)
    if not bundle:
        continue
    n = extract_textures(bundle, DEST / cat)
    total += n

for cat in ["cosmeticos/monedas", "cosmeticos/cajas", "cosmeticos/fundas", "cosmeticos/cardbacks"]:
    count = len(list((DEST / cat).glob("*.png"))) if (DEST / cat).exists() else 0
    print(f"  {cat}: {count} archivos")

# ── 2. TABLERO (board_* del cache + sharedassets del juego) ──────────
print("\n[2/5] Tablero (base + tipos + zonas)...")

board_kw = ["gameboard","playmat","cardslot","t_board_","highlight_slot",
            "tex_bb_","icn_board","t_gameboard","gameboard_blue"]

for filename in ["sharedassets6.assets","sharedassets3.assets",
                 "sharedassets1.assets","sharedassets4.assets","resources.assets"]:
    src = GAME_DATA / filename
    if not src.exists(): continue
    env = UnityPy.load(str(src))
    for obj in env.objects:
        if obj.type.name != "Texture2D": continue
        try:
            d = obj.read()
            if not any(k in d.m_Name.lower() for k in board_kw): continue
            if d.m_Width < 32: continue
            out = DEST / "tablero/base" / f"{safe_name(d.m_Name)}.png"
            if not out.exists():
                (DEST / "tablero/base").mkdir(parents=True, exist_ok=True)
                d.image.save(str(out))
                total += 1
        except Exception: pass

zone_kw = ["slot","zone","bench","active","highlight","pip","node","battlelog","board_hex"]
for filename in ["sharedassets6.assets","sharedassets3.assets","sharedassets1.assets"]:
    src = GAME_DATA / filename
    if not src.exists(): continue
    env = UnityPy.load(str(src))
    for obj in env.objects:
        if obj.type.name not in ("Sprite","Texture2D"): continue
        try:
            d = obj.read()
            if not any(k in d.m_Name.lower() for k in zone_kw): continue
            if d.m_Width < 16: continue
            out = DEST / "tablero/zonas" / f"{safe_name(d.m_Name)}.png"
            if not out.exists():
                (DEST / "tablero/zonas").mkdir(parents=True, exist_ok=True)
                d.image.save(str(out))
                total += 1
        except Exception: pass

for folder in sorted(UNITY_CACHE.iterdir()):
    if not folder.name.startswith("board_"): continue
    bundle = load_bundle(folder)
    if not bundle: continue
    btype = folder.name.replace("board_", "")
    n = extract_textures(bundle, DEST / f"tablero/tipos/{btype}")
    total += n

board_base = len(list((DEST / "tablero/base").glob("*.png"))) if (DEST / "tablero/base").exists() else 0
board_zonas = len(list((DEST / "tablero/zonas").glob("*.png"))) if (DEST / "tablero/zonas").exists() else 0
board_tipos = sum(len(list(p.glob("*.png"))) for p in (DEST / "tablero/tipos").iterdir()) if (DEST / "tablero/tipos").exists() else 0
print(f"  tablero/base: {board_base} | zonas: {board_zonas} | tipos: {board_tipos}")

# ── 3. MENÚ PRINCIPAL (sprites + atlas + UI) ─────────────────────────
print("\n[3/5] Menu principal (sprites, atlas, UI)...")

atlas_kw = ["atlas_frontend","atlas_match","atlas_fe","splashscreen","setsplashart","herocard"]
ui_kw = ["ui_bnb","splashscreen","button","btn","header","logo","pokemon_tcg_live",
         "playbutton","background","hexbg","rankicon","playermatch","badge"]

for filename in ["resources.assets","sharedassets1.assets","sharedassets3.assets","sharedassets4.assets"]:
    src = GAME_DATA / filename
    if not src.exists(): continue
    # Sprites individuales
    n = extract_sprites(src, DEST / "menu_principal/sprites")
    total += n
    # Atlas sheets y UI sueltos
    env = UnityPy.load(str(src))
    for obj in env.objects:
        if obj.type.name != "Texture2D": continue
        try:
            d = obj.read()
            if d.m_Width < 32: continue
            name_l = d.m_Name.lower()
            if any(k in name_l for k in atlas_kw):
                out_dir = DEST / "menu_principal/atlas_sheets"
            elif any(k in name_l for k in ui_kw):
                out_dir = DEST / "menu_principal/ui_elementos"
            else:
                continue
            out_dir.mkdir(parents=True, exist_ok=True)
            out = out_dir / f"{safe_name(d.m_Name)}.png"
            if not out.exists():
                d.image.save(str(out))
                total += 1
        except Exception: pass

sprites = len(list((DEST / "menu_principal/sprites").glob("*.png"))) if (DEST / "menu_principal/sprites").exists() else 0
atlases = len(list((DEST / "menu_principal/atlas_sheets").glob("*.png"))) if (DEST / "menu_principal/atlas_sheets").exists() else 0
ui_els = len(list((DEST / "menu_principal/ui_elementos").glob("*.png"))) if (DEST / "menu_principal/ui_elementos").exists() else 0
print(f"  sprites: {sprites} | atlas_sheets: {atlases} | ui_elementos: {ui_els}")

# ── 4. RECURSOS BASE (recursos_base del juego) ───────────────────────
print("\n[4/5] Recursos base (cardback, energia, monedas, decks)...")

base_kw = ["cardback","card_back","coinback","coin","txtr_coin","energy","deck","sleeve",
           "booster","pack","currencyicon","theme_deck","shadow_energy","additionalenergyplus"]

src = GAME_DATA / "resources.assets"
if src.exists():
    env = UnityPy.load(str(src))
    for obj in env.objects:
        if obj.type.name != "Texture2D": continue
        try:
            d = obj.read()
            if not any(k in d.m_Name.lower() for k in base_kw): continue
            out = DEST / "recursos_base" / f"{safe_name(d.m_Name)}.png"
            if not out.exists():
                (DEST / "recursos_base").mkdir(parents=True, exist_ok=True)
                d.image.save(str(out))
                total += 1
        except Exception: pass

recursos = len(list((DEST / "recursos_base").glob("*.png"))) if (DEST / "recursos_base").exists() else 0
print(f"  recursos_base: {recursos} archivos")

# ── 5. RESUMEN ────────────────────────────────────────────────────────
print("\n[5/5] Resumen final:")
print("-" * 40)

grand_total = 0
for root, dirs, files in os.walk(DEST):
    pngs = [f for f in files if f.endswith(".png")]
    if pngs:
        rel = Path(root).relative_to(DEST)
        print(f"  {rel}: {len(pngs)}")
        grand_total += len(pngs)

print("-" * 40)
print(f"  TOTAL: {grand_total} PNG")
print(f"\nDestino: {DEST}")
print("\nPlan de implementacion: FE/TABLERO_PLAN.md")
print("=" * 60)
