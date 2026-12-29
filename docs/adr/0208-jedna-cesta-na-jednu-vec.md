# 0208 – Jedna cesta na jednu věc

**Stav:** hotovo v kódu · **Datum:** 2026-12-29

## Kontext
Strom aplikace (`docs/STROM.md`) ukázal místa, kde se cesty opakují nebo vedou jinam, než slibují. Samuel schválil
body 1, 2 a 5 s podmínkou, že vzhled zůstane ve stylu Makroflow.

## Rozhodnutí
- **Dlaždice Trénink** na Přehledu vede do Plánu. Text skládá `training/WorkoutTile.kt` z toho, co se opravdu cvičilo
  (série, běžící zápis, Dokončit). Dřív psala „Trénink hotový“ 75 minut po plánovaném čase, i když se necvičilo.
  Hodina se mění v Plánu klepnutím na den.
- **Jídlo:** „Přidat jídlo“ nahoře = zapsat, co jsem snědl. Tlačítko ve Snacích se jmenuje „Do špajzky“ = nová potravina
  (foto, kód, ručně) a pod ní inspirace. Složit a Zopakovat zůstaly jen v „Přidat jídlo“. „Ideální den“ se jmenuje
  „Co dnes sníst?“ jako na Přehledu.
- **Boční menu:** pryč Profil (je ve spodní liště), Makrodex a Batoh (jsou v Makrosvětě).
- **Vzhled:** žádné nové barvy. Barvy zavedené v 0207 nahradily existující `brand_*`.

## Neudělané
Odhlášení je pořád na dvou místech, protože každé dělá něco jiného (viz `docs/STROM.md`).
