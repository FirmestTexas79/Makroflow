# 0185 – Štítky sérií a tréninková mapa

## Kontext (QOL Q5, Samuel 13. 12.)
„Ze štítků můžeme na pozadí dělat uživatelovu tréninkovou mapu a využít ji k úpravě tréninku – zrobustnit
uzavřenou samovylepšující se smyčku.“

## Rozhodnutí
- Série má štítky jedním klepnutím v okně zápisu: 🤕 bolest, 🎯 technika, 🪶 lehké, 🔥 do selhání (víc najednou).
  „Do selhání“ zároveň nastaví 0 opakování v rezervě.
- Databáze v48: `workout_sets.tags` (TEXT, čárkou oddělené názvy `SetTag`), migrace 47→48, synchronizace do
  Firestore (`tags`) a do exportu (`trenink.csv`, sloupec `stitky`).
- Progrese (`ProgressiveOverload.decide`): bolest nebo technika v posledním tréninku cviku → váha se nepřidá,
  důvod to řekne (u bolesti s tipem na Náhradu). Lehké a do selhání návrh nemění – vyjadřují je opakování a RIR.
- `TrainingMap`: za 28 dní partie → štítek → počet. Trénink varuje, když se u partie bolest objevila aspoň 2×.
  Dnes první krok smyčky; dál může mapa řídit objem, výběr cviků a lehčí dny (k odsouhlasení).
- Dnešní série v tréninku ukazují štítky jako emoji.
