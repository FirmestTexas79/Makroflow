# 0148 – Nástroje světa 3 z kořenů a ladění Vaření

## Kontext
Po Kořenářství (ADR 0147) Samuel schválil: (2) nástroje světa 3, do jejichž receptu patří kořeny z Hlubiny,
(4) doladění čísel a (5) kontrolu ikon a popisků mapy zóny 3 ve hře.

## Rozhodnutí – Hlubinné nástroje (kódy 92–100)
Každá řada nástrojů dostala jeden stupeň nad svým dosud nejlepším nástrojem. Materiál je pro všechny stejný:
tmavě fialová „kamenná“ kůra Kořene Spící se svítícími žilkami, násada z bledého kořene, rudý pruh Srdečního
výhonku. Tvar zůstává jako u nižších stupňů (rodina nástrojů drží tvar).

| nástroj | síla | bonus | nad |
|---|---|---|---|
| Hlubinný krumpáč / sekera / síťka | 380 | +40 % XP, +12 % dvojitý kus, +8 h AFK | obsidián / kobalt (280) |
| Hlubinný česák / prut / lopatka / srp / rýč | 280 | +30 % XP, +10 % dvojitý kus, +6 h AFK | zlatý (150) |
| Hlubinný štětec | 280 | pásmo tempa +55 % (`Archaeology.brushBandBonus`) | zlatý (150) |

Recepty: vždy aspoň jeden kořen z Hlubiny (u silných Kořen Spící a Srdeční výhonek), k tomu to nejlepší z regionu 2
daného povolání (hvězdná ruda, dračí dřevo, skarabeové, pomeranče, lipani, jantar, kosti, bludičkový květ) a
černé bobule. Výroba v dílně jako ostatní nástroje (`GearCrafting.TOOLS`), XP za výrobu 900 / 700.
Art: `tools/skillart/root_art.py` (`DEEP_TOOLS` – přebarvené tvary z `gather2_art`, `region2_gear`, `dig_art`,
`herb_art` + ruční žilky) → `RootArt.kt`.

## Rozhodnutí – ladění Vaření (4. 12. 2026)
Výpočet ukázal, že sběr je vyvážený (XP za hodinu roste plynule 180 → 457 přes všechna povolání i Kořenářství),
ale ranky jídel byly extrémně pomalé: poslední rank Chleba ~100 h jedné stanice, čtyřkořenová jídla 7,5× déle
(celkem až ~7 000 h na jedno jídlo bez zrychlení).
- Porce: základ 2 / 3 / 4 / 6 min (dřív 2 / 4 / 8 / 15), každý rank +3 % (dřív +4,2 %).
- Porcí na rank: ⌈8 · rank^1,25⌉ (dřív ⌈10 · rank^1,35⌉) → rank 29 ≈ 540 porcí (dřív ~940).
- Celkem na rank 30 (bez zrychlení): 1 koření 435 h (dřív 939), 4 koření 1 306 h (dřív 7 040).
- Vylepšení stanic berou koření dokola přes **všechna** běžná a vzácná (dřív napevno 8 – Křen a Zázvor by se nikdy
  nepoužily).
- Kruhy bonusů ve Výhni a Alchymii zůstávají – závisí na tempu uhlí a esencí, ladit až podle hraní.
