# 0180 – Parta jako samostatné místo, srozumitelná obrazovka a tutoriály v dev nástrojích

## Kontext
Týdenní výzva a raid boss byly schované jako dlaždice v Aréně. Obrazovka party měla všechny texty stejným
pixelovým písmem v podobné velikosti (WoodUi.readable stahuje velikosti k sobě), takže nováček netušil, co dělat.

## Rozhodnutí
- Nové tlačítko **Parta** v HUD mapy (ikona tří postav, `ic_px_party`) otevírá obrazovku party. Tečka na
  tlačítku = neotevřená truhla. Dlaždice v Aréně zmizela; Aréna = jen souboje.
- Obrazovka se jmenuje **PARTA** a má oddíly s rezavým nadpisem mezi linkami a jednou větou, k čemu jsou:
  *Truhla týdne*, *Raid boss týdne*, *Body*.
- Písmo: pixelové jen na nadpisy, čísla a tlačítka; vysvětlení obyčejným bezpatkovým písmem (sans-serif),
  aby bylo na první pohled jasné, co je nadpis, co hodnota a co návod.
- Bez party: karta **Jak na to** (4 kroky: parta → body každý den → pondělní truhla → raid boss) a hned pod ní
  oddíl *Začni tady* s volbou party. Záložka Parta se ukáže až v partě.
- Dev nástroje → Cutscény → *Tutoriály a úvody*: úvod pro testery, Gudwinův tutoriál mapy, úvodní let a
  „Všechny úvody znovu jako nový hráč“ (smaže příznaky viděných úvodů).
