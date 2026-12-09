#!/usr/bin/env python3
"""Sestaví katalog potravin app/src/main/assets/foods.db (ADR 0155, fáze 2).

Zdroje:
  * USDA FoodData Central – SR Legacy (public domain): usda.tsv z usda_extract.py
    + ruční české názvy v tools/foods/cs/*.tsv (fdc_id<TAB>název)
  * Open Food Facts (ODbL 1.0): off_cz.tsv – výtah produktů prodávaných v ČR
    (vytváří off_filter.py z celého CSV exportu OFF)

Výstup: SQLite tabulka `foods` (hodnoty na 100 g) + `meta` (verze, atribuce),
ODbL výtah OFF části jako TSV (povinnost sdílet odvozenou databázi).

Použití: build_catalog.py usda.tsv off_cz.tsv out_dir [--max-off N]
"""
import csv, glob, json, os, re, sqlite3, sys, unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
VERSION = 5  # = FoodCatalogDb.VERSION

def norm(s):
    s = unicodedata.normalize("NFKD", s.lower())
    s = "".join(ch for ch in s if not unicodedata.combining(ch))
    s = re.sub(r"[^a-z0-9]+", " ", s)
    return " ".join(s.split())

def fnum(v):
    try:
        x = float(v)
        return x if x == x and x >= 0 else None
    except (TypeError, ValueError):
        return None

def plausible(kcal, p, c, f, fiber=None, sugar=None, sat=None, salt=None):
    if None in (kcal, p, c, f): return False
    if kcal > 950 or p > 100 or c > 100 or f > 100: return False
    if p + c + f > 105: return False
    if sugar is not None and sugar > c + 0.5: return False
    if sat is not None and sat > f + 0.5: return False
    if salt is not None and salt > 100: return False
    calc = 4 * p + 4 * c + 9 * f
    if kcal > 30 and abs(calc - kcal) > max(60, 0.35 * kcal): return False
    return True

# ---- porce (USDA) → česky ----
UNITS = [
    (r"^cups?\b", "hrnek"), (r"^(tbsp|tablespoons?)\b", "lžíce"), (r"^(tsp|teaspoons?)\b", "lžička"),
    (r"^slices?\b", "plátek"), (r"^fillets?\b", "filet"), (r"^(pieces?|units?|large|medium|small|individual|fruit|egg|potato|pepper|mini)\b", "kus"),
    (r"^bars?\b", "tyčinka"), (r"^(servings?|nlea)\b", "porce"), (r"^(links?|sausages?|frankfurters?)\b", "párek"),
    (r"^(patty|patties)\b", "karbanátek"), (r"^(cookies?|cakes?)\b", "kus"), (r"^rolls?\b", "rohlík"),
    (r"^(packages?|packets?|containers?|cans?)\b", "balení"), (r"^cubes?\b", "kostka"), (r"^leaf|leaves\b", "list"),
    (r"^chops?\b", "kotleta"), (r"^tortillas?\b", "tortilla"), (r"^pats?\b", "plátek"), (r"^legs?\b", "stehno"),
    (r"^bagels?\b", "bagel"), (r"^crackers?\b", "krekr"), (r"^strips?\b", "plátek"),
]

def portion_cs(desc, grams):
    if not grams: return None, None
    g = round(float(grams), 1)
    if g <= 0: return None, None
    m = re.match(r"^\s*([\d.]+)\s+(.*)$", (desc or "").lower())
    if not m: return g, "porce"
    qty, rest = m.group(1), m.group(2)
    if rest.startswith("fl oz"): return g, "%s ml" % round(float(qty) * 29.57)
    if re.match(r"^oz\b", rest): return g, "porce"
    for pat, cz in UNITS:
        if re.match(pat, rest):
            q = float(qty)
            q = ("%g" % q).replace(".", ",")
            return g, cz if q == "1" else "%s× %s" % (q, cz)
    return g, "porce"

# Okrajové položky (tuk, kůže, vnitřnosti, sušené prášky) až za běžnými – „kuře“ má najít prsa, ne tuk
NICHE = re.compile(r"\b(tuk|kuze|jatra|jatrova|srdce|zaludk\w*|drobky|krk|kost\w*|mozek|ledvin\w*|jazyk|prasek|susen\w*|dehydr\w*)\b")

# ---- OFF ----
FOREIGN = re.compile(r"[äöüßľĺŕôąęłńśźżőűà-åèêëìîïòóõøùûñçăâșşțţ\u0370-\u03ff\u0400-\u04ff]")
GERMAN = re.compile(r"\b(mit|und|für|fur|aus|ohne|vom|geschmack|vollmilch|schokolade|nudeln|brot|käse|wurst|getränk)\b")
CZ_CHARS = re.compile(r"[ěščřžýáíéůúťďň]")
# polština bez diakritiky („Skyr Wanilia Jogurt Typu Islandzkiego“, „o smaku“, -owy/-owe s „w“) – FOREIGN ji nechytí;
# jen slova, která česky bez háčků neexistují (česká „mleko“, „typu“, „bez cukru“ zůstávají)
POLISH = re.compile(r"\bo smaku\b|\bsmaku\b|waniliow|czekolad|ziemniaczan|wiejsk|\bptasie\b|mleczk|mleczn|swiderki|\btwarog|\bszynk|\bkurczak|\bnapoj|\bciastk|\bkielbas|wieprzow|islandzk|\bbialk|truskawk|\bz sosem\b|\bw czekoladzie\b|\blody\b|\w+ow(?:y|e|a|ego|ym|ych)\b|\bjogurt naturalny\b|\bplatki\b|\bslodk|\bgorzk|\bpieczyw|\bsalatk|\bzupa\b")
SKIP_CATS = ("en:pet-food", "en:dog-food", "en:cat-food", "en:baby-food", "en:infant", "en:dietary-supplements",
             "en:food-additives", "en:non-food")
SKIP_NAME = re.compile(r"\b(test|unknown|neznám|xxx)\b", re.I)

# ---- Balení a tekutiny (docs/adr/0165) ----
# „140 g“, „4 x 125 g“ (= jeden kus 125 g), „0,5 l“, „33 cl“, „1kg“ → (množství v g nebo ml, je_tekutina)
_Q_MULTI = re.compile(r"(\d+)\s*[x×*]\s*(\d+(?:[.,]\d+)?)\s*(kg|g|ml|cl|dl|l)\b", re.I)
_Q_ONE = re.compile(r"(\d+(?:[.,]\d+)?)\s*(kg|g|ml|cl|dl|l)\b", re.I)
_Q_MUL = {"kg": 1000, "g": 1, "l": 1000, "dl": 100, "cl": 10, "ml": 1}

def parse_quantity(q):
    if not q: return None, None
    q = q.replace("\u00a0", " ")
    m = _Q_MULTI.search(q) or _Q_ONE.search(q)
    if not m: return None, None
    num, unit = (m.group(2), m.group(3)) if m.re is _Q_MULTI else (m.group(1), m.group(2))
    try: v = float(num.replace(",", ".")) * _Q_MUL[unit.lower()]
    except ValueError: return None, None
    if not 5 <= v <= 2000: return None, None
    return round(v, 1), unit.lower() in ("l", "dl", "cl", "ml")

# Tekutiny podle názvu (USDA a OFF bez jednotky) – výchozí množství 100 ml místo balení
LIQUID = re.compile(r"\b(mleko|mlecny napoj|napoj\w*|dzus\w*|stava|voda|vody|pivo|vino|kefir\w*|podmasli|limonada|cola|"
                    r"smoothie|syrovatka|acidofil\w*|mosto?|ledovy caj|iced tea|ayran|kombucha)\b")
NOT_LIQUID = re.compile(r"\b(susen\w*|prasek|instant\w*|kondenzovan\w*|cokolad\w*|tycink\w*|susenk\w*|zmrzlin\w*|pudink\w*)\b")

def is_liquid_name(n):
    k = norm(n)
    return bool(LIQUID.search(k)) and not NOT_LIQUID.search(k)

def clean_name(s):
    s = re.sub(r"\s+", " ", s.replace("\\", " ")).strip(" -,.;")
    # název obchodu na začátku („Rohlík.cz Segedínský guláš“) mate hledání – „rohlík“ má najít rohlíky
    s = re.sub(r"^(rohl[ií]k\.cz|rohlik cz)\s*[-:]?\s*", "", s, flags=re.I)
    if s.isupper() and len(s) > 3: s = s.capitalize()
    return s[:1].upper() + s[1:] if s else s

def micros_off(js):
    if not js: return None
    try: d = json.loads(js)
    except ValueError: return None
    key = {"ca": "ca_mg", "fe": "fe_mg", "mg": "mg_mg", "k": "k_mg", "d": "vitd_ug", "b12": "b12_ug", "c": "vitc_mg"}
    out = {key[k]: v for k, v in d.items() if k in key}
    return json.dumps(out, separators=(",", ":")) if out else None

def main():
    usda_path, off_path, out_dir = sys.argv[1:4]
    max_off = int(sys.argv[sys.argv.index("--max-off") + 1]) if "--max-off" in sys.argv else 20000
    os.makedirs(out_dir, exist_ok=True)

    cs = {}
    for p in sorted(glob.glob(os.path.join(HERE, "cs", "*.tsv"))):
        for line in open(p, encoding="utf-8"):
            a = line.rstrip("\n").split("\t")
            if len(a) == 2 and a[0].isdigit(): cs[a[0]] = a[1].strip()

    rows = []   # (name, brand, barcode, src, kcal, p, c, f, fiber, sugar, sat, salt, micros, portion_g, portion_name, rank)
    seen = set()
    for r in csv.DictReader(open(usda_path, encoding="utf-8"), delimiter="\t"):
        name = cs.get(r["fdc_id"])
        if not name: continue
        v = [fnum(r[k]) for k in ("kcal", "p", "c", "f", "fiber", "sugar", "sat", "salt")]
        if not plausible(*v): continue
        key = norm(name)
        if key in seen: continue
        seen.add(key)
        pg, pn = portion_cs(r["portion_en"], r["portion_g"])
        mic = r["micros"] or None
        rank = 800 if NICHE.search(key) else 1000
        rows.append((name, None, None, 0, *v, mic, pg, pn, rank, None, 1 if is_liquid_name(name) else 0))
    n_usda = len(rows)

    cand = []
    for r in csv.DictReader(open(off_path, encoding="utf-8"), delimiter="\t", quoting=csv.QUOTE_NONE):
        name = clean_name(r.get("name") or "")
        if len(name) < 3 or len(name) > 90 or SKIP_NAME.search(name): continue
        low = name.lower()
        if re.search(r"[\u0370-\u03ff\u0400-\u04ff]", low): continue
        if re.search(r"[ðþæøåőű]", low): continue   # islandština, skandinávské jazyky, maďarština – i když mají á/í/ú
        if (FOREIGN.search(low) or GERMAN.search(low) or POLISH.search(low)) and not CZ_CHARS.search(low): continue
        cats = r.get("cat") or ""
        if any(c in cats for c in SKIP_CATS): continue
        code = re.sub(r"\D", "", r.get("code") or "")
        if len(code) not in (8, 12, 13, 14): code = None
        v = [fnum(r[k]) for k in ("kcal", "p", "c", "f", "fiber", "sugar", "sat", "salt")]
        if not plausible(*v): continue
        scans = int(fnum(r.get("scans")) or 0)
        compl = fnum(r.get("completeness")) or 0
        cz = 1 if CZ_CHARS.search(low) else 0
        nd = sum(x is not None for x in v[4:])
        score = scans * 3 + int(compl * 20) + cz * 15 + nd * 3
        brand = (r.get("brands") or "").split(",")[0].strip() or None
        sq = fnum(r.get("serving_q"))
        pg, pn = (round(sq, 1), "porce") if sq and 1 <= sq <= 1000 else (None, None)
        pkg, liq = parse_quantity(r.get("quantity"))
        liquid = 1 if (liq or is_liquid_name(name)) else 0   # „Kefír 500 g“ je pořád nápoj
        cand.append((score, name, brand, code, v, micros_off(r.get("micros")), pg, pn, pkg, liquid))
    cand.sort(key=lambda t: -t[0])
    n_off = 0
    off_rows = []
    codes = set()
    for score, name, brand, code, v, mic, pg, pn, pkg, liquid in cand:
        key = norm(name) + "|" + norm(brand or "")
        if key in seen or (code and code in codes): continue
        seen.add(key)
        if code: codes.add(code)
        rows.append((name, brand, code, 1, *v, mic, pg, pn, min(score, 999), pkg, liquid))
        off_rows.append((code, name, brand, *v))
        n_off += 1
        if n_off >= max_off: break

    db_path = os.path.join(out_dir, "foods.db")
    if os.path.exists(db_path): os.remove(db_path)
    db = sqlite3.connect(db_path)
    db.executescript("""
      PRAGMA page_size=4096;
      CREATE TABLE foods(id INTEGER PRIMARY KEY, name TEXT NOT NULL, norm TEXT NOT NULL, brand TEXT, barcode TEXT,
        src INTEGER NOT NULL, kcal REAL NOT NULL, protein REAL NOT NULL, carbs REAL NOT NULL, fat REAL NOT NULL,
        fiber REAL, sugar REAL, sat_fat REAL, salt REAL, micros TEXT, portion_g REAL, portion_name TEXT, rank INTEGER NOT NULL,
        package_g REAL, liquid INTEGER NOT NULL DEFAULT 0);
      CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT);
    """)
    def r2(x): return None if x is None else round(x, 2)
    db.executemany("INSERT INTO foods(name,norm,brand,barcode,src,kcal,protein,carbs,fat,fiber,sugar,sat_fat,salt,micros,portion_g,portion_name,rank,package_g,liquid) "
                   "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                   [(n, norm(n + " " + (b or "")), b, bc, s, *[r2(x) for x in v4], mic, pg, pn, rk, pkg, liq)
                    for (n, b, bc, s, *rest) in rows
                    for v4, mic, pg, pn, rk, pkg, liq in [(rest[0:8], rest[8], rest[9], rest[10], rest[11], rest[12], rest[13])]])
    db.execute("CREATE INDEX foods_barcode ON foods(barcode) WHERE barcode IS NOT NULL")
    db.executemany("INSERT INTO meta VALUES(?,?)", [
        ("version", str(VERSION)),
        ("attribution", "USDA FoodData Central (SR Legacy), public domain; Open Food Facts (openfoodfacts.org), ODbL 1.0"),
    ])
    db.commit(); db.execute("VACUUM"); db.close()

    with open(os.path.join(out_dir, "foods_off_odbl.tsv"), "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f, delimiter="\t")
        w.writerow(["code", "name", "brand", "kcal", "protein", "carbs", "fat", "fiber", "sugar", "sat_fat", "salt"])
        for row in off_rows: w.writerow(row)
    print("usda", n_usda, "off", n_off, "total", len(rows), "size_kb", os.path.getsize(db_path) // 1024)

if __name__ == "__main__":
    main()
