# 0173 – Parta a týdenní výzva

## Kontext
Asynchronní multiplayer už je (Aréna, výměny, kamarádi – ADR 0076–0082). Samuel chtěl kooperativní týdenní výzvu
party a později komunitního bosse. Pravidla jsme ladili v rozhovoru 12. 12. 2026 (rozbor v projektu: `claude/multiplayer-rozbor.md`).

## Rozhodnutí

### Denní body (`PartyScore`, max 20 za den)
Vždy vůči **osobním** cílům, nikdy absolutně; za extrémy se nic nedostává.

| Kategorie | Max | Pravidlo |
|---|---|---|
| Energie | 5 | plné v pásmu ±10 % cíle, k ±30 % lineárně na 0; nic nezapsáno = 0 |
| Bílkoviny | 4 | od 50 % cíle lineárně, plné od 95 % |
| Silový trénink | 3 | odcvičený (série, hodinky, „Jdu na trénink → Hotovo“) **nebo plánovaný den volna** |
| Kardio / sport | 2 | minuty z hodinek (kardio + ostatní, chůze ne) + 20 min za potvrzené rychlé kardio; 10 min = 1, 20 min = 2 |
| Kroky | 3 | po třetinách **ideálu z profilu** (8000, nad 60 let 7000, při hubnutí +2000; 6–12 tisíc), vlastní cíl se nebere |
| Voda | 2 | 60 % = 1, cíl = 2 |
| Ranní rituál | 1 | vyplněný |
| Spánek | +2 bonus | z hodinek: 6 h = 1, 7 h = 2; jen dorovná chybějící body, strop dne zůstává 20 |

### Týden a ranky (`PartyWeek`, `PartyEval`)
- Týden po–ne (ISO, klíč `2026-W50`). Maximum člena = 20 × dny od připojení do neděle bez dnů pauzy (nemoc, dovolená).
- Rank party = body / maximum všech členů: **50 % bronz, 70 % stříbro, 85 % zlato** (truhla).
- Kdo sám nedá aspoň 30 % svého maxima, truhlu nedostane (černý pasažér v náhodné partě).

### Truhly (`Chest`)
- Garantovaný obsah s rozsahem podle ranku (Makrobally, multivitamín, nakopávače, u zlata mince) + **jeden kaskádový hod**:
  k100 na legendární → epický → vzácný → neobvyklý → běžný (poslední jistý). Rank zlepšuje šance, ne počet hodů.
  Legendární = kosmetika (klobouky, ADR 0174); když má hráč všechny, rozloží se na 300 mincí.
- **Bez pojistky (pity)** – vzácnost legendárního dropu má zůstat (rozhodnutí Samuela).

### Party (`PartyRepository`, `PartySync`, firestore.rules)
- Hráč je nejvýš v jedné partě (2–6 členů): **stálá parta kamarádů** (kód 6 znaků) nebo **náhodná parta na týden**
  (lobby: otevřené party téhož týdne, transakce na volné místo); náhodná se po vyhodnocení týdne opustí.
- Firestore: `parties/{id}` (členové, jména) a `parties/{id}/weeks/{týden}/m/{uid}` s body `d1–d7`. Sdílí se jen jméno
  a body – nikdy jídlo, váha ani spánek. Pravidla hlídají tvar, rozsah 0–20, přidat / odebrat jde jen sebe.
- Body se počítají z místních dat a nahrávají při otevření appky (nejvýš jednou za 20 min) a na obrazovce party;
  po přelomu týdne se minulý týden dopočítá celý, vyhodnotí a truhla čeká na otevření.
- Bez serveru platí důvěra: podvodník podvede hlavně svou partu.

### Boss (příští krok)
Komunitní raid pro všechny hráče, kdo nevyhraje, nedostane nic. Střídají se 3 Makromoni (Vessan, ohnivý, ledový);
tajný boss = **vzpomínka na Trpitele**, jen pro hráče, kteří zvolili konec příběhu – ostatní vidí jen „v temnotě se něco hýbe“.
Body dne (stejná jednotka) budou jeho poškození.

### Obrazovka

Klenotnice (pixel art z `tools/mapgen/party_art.py`) s velkou truhlou na podstavci. Materiál truhly ukazuje tempo
party (dřevo → bronz → stříbro → zlato); neotevřená truhla z minulého týdne svítí a otevírá se klepnutím (zatřese
se, otevře, ukáže kořist). Pod ní ukazatel nabíjený body celé party vůči maximu **celého** týdne se značkami 50/70/85 %,
věta o tempu a odpočet do pondělní půlnoci. Dole dvě záložky bez dlouhého scrollování: **Moje body** (8 kategorií
s ikonou v mřížce 2 × 4, dnes x/max a týden x/max) a **Parta** (pořadí členů, tečky dnů, body, kód, pauza, odchod).
Pravidla jsou za tlačítkem „?“. Debug: `--es debug_party demo` ukáže smyšlenou partu a truhlu.

## Důsledky
- Pravidla `firestore.rules` je potřeba nasadit v konzoli Firebase (Rules → Publikovat).
- Čísla (váhy kategorií, prahy ranků, šance) jsou konstanty v `PartyScore` / `PartyRank` / `Chest` a pokrývá je `PartyScoreTest`.
