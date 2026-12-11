# 0169 – Kontrola hodnot na 100 g a úpravy šablon

## Kontext
Ruční zápis suroviny šel uložit s nesmyslnými hodnotami (cukry nad sacharidy). Šablony jídel šlo jen přepsat.

## Rozhodnutí
- `MacroSanity.problem`: cukry ≤ sacharidy, nasycené ≤ tuky, sůl ≤ 100 g na 100 g; `IngredientFormSheet.submit` při chybě ukáže důvod a neuloží.
- Úprava šablony má vedle „Uložit“ i „Jako novou“ (stejný název dostane příponu „(kopie)“), v úpravě je „Smazat šablonu“,
  uložení pod existujícím názvem nabídne „Přepsat“ a už uložená jídla v posledních 7 dnech nemají záložku.
- Zlatý úlovek (prut, ADR 0168): bonusová ryba je nejvzácnější druh místa (`Gathering.rarest`).
- Pity systém pro artefakty z Gudwina se **nedělá**: devět nezávislých 5% hodů dává ~37 % šanci na aspoň jeden artefakt za výhru.
- CI na GitHubu se nedělá: `google-services.json` je mimo repozitář a klíče do Actions nevkládám.
