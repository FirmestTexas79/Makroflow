# 0207 – Trénink: jedna otázka na krok

**Stav:** hotovo v kódu, vzhled neověřen na telefonu · **Datum:** 2026-12-29

## Kontext
Samuel ukazoval aplikaci rodině a u tréninku se zastavil: je složitý a nepřehledný, všechno je béžové a texty
přetékají. Průchod kódem to potvrdil: jeden cvik ukazoval 11 údajů a ovládacích prvků a otevřené byly všechny
naráz, zápis série měl 10 bloků, začít trénink šlo dvěma různými výběry (karta → „Jiný“, činka → „Jdu na trénink“)
a stejný den se jmenoval „Nohy“ i „LEGS“.

## Rozhodnutí
Každá obrazovka odpovídá na jednu otázku, má jednu hlavní akci a zbytek je za jedním klepnutím.

| Krok | Otázka | Hlavní akce | Za klepnutím |
|---|---|---|---|
| Plán | Co dnes? | Začít / Pokračovat | Jiný trénink, Dnešní výpis |
| Trénink | Co mám teď zvednout? | Zapsat sérii | Technika, Náhrada, Vývoj |
| Zápis | Kolik to bylo? | Uložit sérii | co naložit, štítky |
| Výpis | Jak to šlo? | Hotovo | – |

- **Trénink:** otevřený je jen cvik na řadě (`SessionFocus`), ostatní jsou jeden řádek. Po zápisu nabídne „Další: …“.
  Nahoře pevná tmavá hlavička s postupem. Varianta A/B jen před první sérií.
- **Barvy mají význam:** bílá s tmavým rámem = na řadě, olivová = zapsáno, krémová = čeká, oranžová = cíl.
  Jen existující barvy značky (`brand_*`, `profile_card`), hlavička vypadá jako karta „Dnešní trénink“ se štítkem
  `PageBadge.Training` (upraveno v 0208).
- **Vývoj** = minule + odhad 1RM + graf (dřív tři místa na kartě).
- **Zápis:** pořadí druh → váha → co naložit → opakování → rezerva. Obrázek náčiní je sbalený (zapamatuje se).
  „Lehké“ a „selhání“ zmizely, protože totéž říká rezerva (3+ / 0). Při rezervě 0 se štítek FAILURE uloží sám,
  staré zápisy zůstávají. „RIR“ se v textech jmenuje rezerva.
- **Jeden výběr tréninku:** „Jiný trénink“; kardio, partie a čas jsou v něm na posledním řádku. Činka v rohu zůstává
  jen v Kardiu a když trénink běží nebo je naplánovaný.
- **Jedno jméno:** Push / Pull / Nohy / Celé tělo všude (`WorkoutTemplates.Kind.label`). Klíče v DB se nemění.
- **Zalamování:** hlavní tlačítko přes celou šířku, štítek „✓ 1 série“, partie na jeden řádek.

## Důsledky
Nic se neztratilo z dat ani z výpočtů. Neudělané nálezy z celé aplikace jsou v `docs/STROM.md`.
