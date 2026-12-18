#!/usr/bin/env python3
"""
Ověření odhadu výdeje na skutečných datech (docs/adr/0202, bod C2).

Vstup: databáze aplikace stažená z telefonu (debug build):
    adb -s <telefon> exec-out run-as cz.uhk.macroflow cat databases/macroflow_database > build/macroflow.db
    (před tím app zavřít, ať je WAL zapsaný; případně stáhnout i -wal a -shm)

Spuštění:  python3 tools/energy_check/check_energy.py build/macroflow.db [--days 56]

Co dělá (nezávisle na aplikaci, jen z uložených dat):
  1. kvalita dat – kolik dní je zapsané jídlo, kolik vážení, dny zjevně nedopsané,
  2. trend váhy lineární regresí (14 / 28 / všechny dny) → kg za týden,
  3. „skutečný“ výdej z bilance: průměrný příjem − sklon váhy × 7700 kcal/kg,
  4. porovnání s modelem aplikace (adaptive_tdee.modelTdee), s její korekcí (adaptiveTdee)
     a s hodinkami Garmin (wearable_day.totalKcal),
  5. týdenní přehled.
Výstup je čitelný text pro ADR / chat.
"""
import sqlite3, sys, statistics, argparse
from datetime import date, timedelta

KCAL_PER_KG = 7700.0


def q(con, sql, *a):
    try:
        return con.execute(sql, a).fetchall()
    except sqlite3.OperationalError:
        return []


def regression(points):
    """[(den, kg)] -> (sklon kg/den, směrodatná chyba sklonu) nebo None."""
    if len(points) < 3:
        return None
    xs = [p[0] for p in points]; ys = [p[1] for p in points]
    mx, my = statistics.fmean(xs), statistics.fmean(ys)
    sxx = sum((x - mx) ** 2 for x in xs)
    if sxx == 0:
        return None
    b = sum((x - mx) * (y - my) for x, y in zip(xs, ys)) / sxx
    res = [y - (my + b * (x - mx)) for x, y in zip(xs, ys)]
    s2 = sum(r * r for r in res) / max(1, len(points) - 2)
    return b, (s2 / sxx) ** 0.5


def fmt(v, d=0):
    return "–" if v is None else f"{v:,.{d}f}".replace(",", " ").replace(".", ",")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("db")
    ap.add_argument("--days", type=int, default=56, help="kolik posledních dní projít (výchozí 56)")
    ap.add_argument("--today", default=None, help="den analýzy yyyy-mm-dd (výchozí poslední den s daty)")
    a = ap.parse_args()
    con = sqlite3.connect(a.db)

    intake = {d: k for d, k in q(con, "select date, sum(calories) from consumed_snacks group by date")}
    weights = {d: w for d, w in q(con, "select date, weight from checkins where weight > 0")}
    # jen dny, kdy byly hodinky na ruce: bez nich Garmin vrací jen klidový výdej a kroky chybí
    garmin = {d: k for d, k in q(con, "select date, totalKcal from wearable_day where totalKcal > 0 "
                                      "and coalesce(activeKcal, 0) > 50 and coalesce(steps, 0) > 1500")}
    snaps = {r[0]: r for r in q(con, "select date, status, factor, modelTdee, observedTdee, adaptiveTdee, confidence, "
                                     "trendWeightKg, weightChangeKgPerWeek, weighIns, loggedDays from adaptive_tdee")}
    profile = q(con, "select weight, height, age, gender, goal, activityMultiplier from user_profile limit 1")

    all_days = sorted(set(intake) | set(weights) | set(garmin) | set(snaps))
    if not all_days:
        print("V databázi nejsou žádná data o jídle ani vážení."); return
    end = date.fromisoformat(a.today) if a.today else date.fromisoformat(all_days[-1])
    start = end - timedelta(days=a.days - 1)
    days = [start + timedelta(days=i) for i in range(a.days)]
    key = lambda d: d.isoformat()

    print(f"# Ověření výdeje: {start} – {end} ({a.days} dní)\n")
    if profile:
        w, h, age, g, goal, act = profile[0]
        print(f"Profil: {fmt(w,1)} kg, {fmt(h,0)} cm, {age} let, {g}, cíl {goal}, aktivita {act}\n")

    # model pro den = poslední snapshot k danému dni (průměr modelu za 28 dní)
    snap_dates = sorted(snaps)
    def snap_for(d):
        k = key(d); best = None
        for s in snap_dates:
            if s <= k: best = snaps[s]
            else: break
        return best

    # ── 1. kvalita dat ──
    logged, under, empty = [], [], []
    for d in days[:-1]:  # dnešek není dojedený
        k = key(d); s = snap_for(d); model = s[3] if s else None
        if k not in intake:
            empty.append(k); continue
        if model and intake[k] < 0.5 * model:
            under.append((k, intake[k], model)); continue
        logged.append(d)
    wins = [(d.toordinal(), weights[key(d)]) for d in days if key(d) in weights]
    print("## Kvalita dat")
    print(f"- dny se zapsaným jídlem (≥ 50 % výdeje): {len(logged)} z {len(days) - 1}")
    print(f"- dny nedopsané (< 50 % výdeje, aplikace je nepočítá): {len(under)}"
          + ("" if not under else " – " + ", ".join(f"{k} {fmt(v)} kcal" for k, v, _ in under[:6]) + (" …" if len(under) > 6 else "")))
    print(f"- dny bez zápisu: {len(empty)}")
    print(f"- vážení: {len(wins)} (průměrně {fmt(len(wins) / (a.days / 7), 1)}× týdně)")
    reg_all = regression(wins)
    if reg_all and len(wins) > 3:
        mx = statistics.fmean(x for x, _ in wins); my = statistics.fmean(y for _, y in wins)
        res = [y - (my + reg_all[0] * (x - mx)) for x, y in wins]
        jumps = [abs(b[1] - a_[1]) for a_, b in zip(wins, wins[1:]) if b[0] - a_[0] <= 3]
        print(f"- rozptyl vážení kolem trendu: ± {fmt(statistics.pstdev(res), 1)} kg; "
              f"největší skok během 3 dní {fmt(max(jumps) if jumps else None, 1)} kg"
              + (" – vážení jsou hodně rozkolísaná (jiný čas/oblečení/váha?)" if statistics.pstdev(res) > 0.8 else ""))
    print(f"- dny s hodinkami na ruce: {sum(1 for d in days if key(d) in garmin)}\n")

    # ── 2.+3. bilance v oknech ──
    print("## Výdej z bilance (nezávisle na aplikaci)")
    print("| okno | vážení | zapsané dny | váha kg/týden | ø příjem | výdej z bilance | ± | model aplikace | aplikace s korekcí | Garmin |")
    print("|---|---|---|---|---|---|---|---|---|---|")
    for win in (14, 28, a.days):
        ws = [d for d in days if d > end - timedelta(days=win)]
        pts = [(d.toordinal(), weights[key(d)]) for d in ws if key(d) in weights]
        lg = [intake[key(d)] for d in ws if d in logged]
        reg = regression(pts)
        mean_in = statistics.fmean(lg) if lg else None
        obs = sd = None
        # z pár zapsaných dní je bilance jen šum – stejný práh jako aplikace (MIN_LOGGED_DAYS = 10)
        if reg and mean_in and len(lg) >= 10:
            obs = mean_in - reg[0] * KCAL_PER_KG
            sd_in = (statistics.stdev(lg) / len(lg) ** 0.5) if len(lg) > 1 else 0
            sd = (sd_in ** 2 + (0.05 * mean_in) ** 2 + (reg[1] * KCAL_PER_KG) ** 2) ** 0.5
        s = snap_for(end)
        gm = [garmin[key(d)] for d in ws if key(d) in garmin]
        print(f"| {win} dní | {len(pts)} | {len(lg)} | {fmt(reg[0] * 7 if reg else None, 2)} | {fmt(mean_in)} | "
              f"{fmt(obs)} | {fmt(sd)} | {fmt(s[3] if s else None)} | {fmt(s[5] if s else None)} | "
              f"{fmt(statistics.fmean(gm) if gm else None)} |")
    print("\n(výdej z bilance se počítá až od 10 zapsaných dní v okně, jinak „–“)\n")

    # ── 4. historie korekce ──
    hist = [snaps[k] for k in snap_dates if start.isoformat() <= k <= end.isoformat()]
    if hist:
        print("## Korekce v aplikaci (adaptive_tdee)")
        print("| den | stav | k | model | z bilance | výsledek | váha trendu | kg/týden | vážení | dny |")
        print("|---|---|---|---|---|---|---|---|---|---|")
        for r in hist[-10:]:
            print(f"| {r[0]} | {r[1]} | {fmt(r[2], 3)} | {fmt(r[3])} | {fmt(r[4])} | {fmt(r[5])} | {fmt(r[7], 1)} | "
                  f"{fmt(r[8], 2)} | {r[9]} | {r[10]} |")
        print()

    # ── 5. týdny ──
    print("## Týdny")
    print("| týden od | zapsané dny | ø příjem | ø váha | Garmin ø |")
    print("|---|---|---|---|---|")
    for i in range(0, a.days, 7):
        wk = days[i:i + 7]
        lg = [intake[key(d)] for d in wk if d in logged]
        ww = [weights[key(d)] for d in wk if key(d) in weights]
        gm = [garmin[key(d)] for d in wk if key(d) in garmin]
        print(f"| {wk[0]} | {len(lg)} | {fmt(statistics.fmean(lg) if lg else None)} | "
              f"{fmt(statistics.fmean(ww) if ww else None, 1)} | {fmt(statistics.fmean(gm) if gm else None)} |")


if __name__ == "__main__":
    main()
