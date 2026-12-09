# 0163 – Odpočet pauzy i v panelu „Zapsat sérii“

## Kontext
Samuel si během pauzy rád předvyplní další sérii (váhu, opakování) a po pauze ji jen uloží. Panel „Zapsat sérii“
ale zakrýval lištu s odpočtem v okně tréninku – nebylo vidět, kolik pauzy zbývá.

## Rozhodnutí
- Pod nadpisem panelu tmavá pilulka „PAUZA · PŘEDVYPLŇ A ULOŽ“ s odpočtem, průběhem a „+30 s“; po konci
  jantarová „PAUZA SKONČILA · Jdi na to“ (ještě 90 s, pak zmizí – stejně jako lišta v tréninku).
- Zbývající čas i na tlačítku „Uložit sérii · 1:23“ – tam, kam se nakonec klepe.
- Stav pauzy vlastní okno tréninku (`WorkoutSessionSheet.restLeftNow/restTotalMs`), panel ho jen čte přes
  `LogSetSheet.RestLink`; „+30 s“ v panelu prodlouží pauzu i v tréninku. Vibrace na konci jen jednou – z okna tréninku.
- Zápis z Atlasu (bez tréninku) pauzu neukazuje.
