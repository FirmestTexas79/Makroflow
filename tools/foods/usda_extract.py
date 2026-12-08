"""
Katalog potravin (docs/adr/0155), krok 1: USDA FoodData Central SR Legacy (public domain / CC0) → TSV na 100 g.
Použití: python tools/foods/usda_extract.py <rozbalená složka SR Legacy> <výstup.tsv>
Vybírá jen smysluplné kategorie a hodnoty; český název doplní usda_cs.tsv (ruční překlad).
"""
import csv, json, os, sys

SRC, OUT = sys.argv[1], sys.argv[2]
N = {1008: "kcal", 1062: "kj", 1003: "p", 1005: "c", 1004: "f", 1079: "fiber", 2000: "sugar", 1258: "sat", 1093: "na_mg",
     1087: "ca_mg", 1089: "fe_mg", 1090: "mg_mg", 1092: "k_mg", 1114: "vitd_ug", 1178: "b12_ug", 1162: "vitc_mg"}
SKIP_CAT = {3, 24, 25, 26, 27}          # dětská výživa, indiánská jídla, restaurace, značkové, kontrolní vzorky
MICROS = ["ca_mg", "fe_mg", "mg_mg", "k_mg", "vitd_ug", "b12_ug", "vitc_mg"]

def rows(name):
    with open(os.path.join(SRC, name), newline="", encoding="utf-8") as f:
        yield from csv.DictReader(f)

cats = {int(r["id"]): r["description"] for r in rows("food_category.csv")}
foods = {int(r["fdc_id"]): (r["description"], int(r["food_category_id"] or 0)) for r in rows("food.csv")}
vals = {}
for r in rows("food_nutrient.csv"):
    nid = int(r["nutrient_id"])
    if nid in N:
        vals.setdefault(int(r["fdc_id"]), {})[N[nid]] = float(r["amount"])
units = {int(r["id"]): r["name"] for r in rows("measure_unit.csv")}
portion = {}
for r in rows("food_portion.csv"):
    fid = int(r["fdc_id"])
    if fid in portion or not r["gram_weight"]:
        continue
    desc = " ".join(x for x in (r["amount"], units.get(int(r["measure_unit_id"] or 0), "") if r["measure_unit_id"] != "9999" else "",
                                 r["modifier"], r["portion_description"]) if x).strip()
    portion[fid] = (float(r["gram_weight"]), desc)

n = 0
with open(OUT, "w", newline="", encoding="utf-8") as f:
    w = csv.writer(f, delimiter="\t")
    w.writerow(["fdc_id", "en", "cat", "kcal", "p", "c", "f", "fiber", "sugar", "sat", "salt", "micros", "portion_g", "portion_en"])
    for fid, (desc, cat) in sorted(foods.items()):
        v = vals.get(fid, {})
        if cat in SKIP_CAT or "kcal" not in v or not all(k in v for k in ("p", "c", "f")):
            continue
        low = desc.lower()
        if any(s in low for s in ("babyfood", "infant formula", "usda commodity", "school lunch", "trimmed to 1/8", "imitation")):
            continue
        salt = round(v["na_mg"] * 2.5 / 1000, 3) if "na_mg" in v else ""
        micros = {k: round(v[k], 2) for k in MICROS if k in v}
        pg, pd = portion.get(fid, ("", ""))
        w.writerow([fid, desc, cats.get(cat, ""), round(v["kcal"]), round(v["p"], 2), round(v["c"], 2), round(v["f"], 2),
                    round(v.get("fiber", 0), 2), v.get("sugar", ""), v.get("sat", ""), salt,
                    json.dumps(micros, separators=(",", ":")) if micros else "", pg, pd])
        n += 1
print("ok", n)
