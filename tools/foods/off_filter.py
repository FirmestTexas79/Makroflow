"""Výtah z celého CSV exportu Open Food Facts: produkty prodávané v ČR s úplnými makry (ADR 0155).

Použití: off_filter.py en.openfoodfacts.org.products.csv.gz off_cz.tsv
(export: https://static.openfoodfacts.org/data/en.openfoodfacts.org.products.csv.gz, ~1,5 GB)
"""
import gzip, csv, sys, json
csv.field_size_limit(10**9)
src, dst = sys.argv[1], sys.argv[2]
f = gzip.open(src, 'rt', encoding='utf-8', errors='replace', newline='')
r = csv.reader(f, delimiter='\t', quoting=csv.QUOTE_NONE)
h = next(r); ix = {k: i for i, k in enumerate(h)}
def g(row, k):
    i = ix[k]; return row[i].strip() if i < len(row) else ''
def num(row, k):
    v = g(row, k)
    try: return float(v)
    except: return None
MIC = [('ca','calcium_100g',1e3),('fe','iron_100g',1e3),('mg','magnesium_100g',1e3),('k','potassium_100g',1e3),('d','vitamin-d_100g',1e6),('b12','vitamin-b12_100g',1e6),('c','vitamin-c_100g',1e3)]
out = open(dst, 'w', encoding='utf-8', newline='')
w = csv.writer(out, delimiter='\t', quoting=csv.QUOTE_NONE, escapechar='\\')
w.writerow(['code','name','brands','quantity','serving_q','cat','pnns2','kcal','p','c','f','fiber','sugar','sat','salt','micros','scans','completeness','countries'])
n = kept = 0
for row in r:
    n += 1
    if len(row) < len(h) - 5: continue
    ct = g(row, 'countries_tags')
    if 'en:czech-republic' not in ct: continue
    name = g(row, 'product_name')
    if not name: continue
    kcal = num(row, 'energy-kcal_100g')
    if kcal is None:
        kj = num(row, 'energy-kj_100g') or num(row, 'energy_100g')
        kcal = kj / 4.184 if kj is not None else None
    p, c, fat = num(row, 'proteins_100g'), num(row, 'carbohydrates_100g'), num(row, 'fat_100g')
    if None in (kcal, p, c, fat): continue
    salt = num(row, 'salt_100g')
    if salt is None:
        na = num(row, 'sodium_100g'); salt = na * 2.5 if na is not None else None
    mic = {}
    for key, col, m in MIC:
        v = num(row, col)
        if v is not None and v > 0: mic[key] = round(v * m, 3)
    def fm(v): return '' if v is None else ('%.2f' % v)
    cats = ','.join(t for t in g(row, 'categories_tags').split(',') if t.startswith('en:'))[:300]
    w.writerow([g(row,'code'), name.replace('\\',' '), g(row,'brands')[:80], g(row,'quantity')[:40], g(row,'serving_quantity'), cats, g(row,'pnns_groups_2'),
                fm(kcal), fm(p), fm(c), fm(fat), fm(num(row,'fiber_100g')), fm(num(row,'sugars_100g')), fm(num(row,'saturated-fat_100g')), fm(salt),
                json.dumps(mic, separators=(',',':')) if mic else '', g(row,'unique_scans_n'), g(row,'completeness'), ct[:200]])
    kept += 1
    if kept % 5000 == 0: print(n, kept, flush=True)
print('done', n, kept, flush=True)
