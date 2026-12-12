# 0175 – Raid boss party (souboj na výšku)

## Kontext

Po týdenní výzvě (0173) chce Samuel skupinový souboj s bossem: boss „jako živě“ v reálném místě, tým hráčů
před ním, na výšku (Final Fantasy / Octopath, ne pohled zleva doprava jako běžný souboj). Animace a logika
útoků mají zůstat stejné jako v běžném souboji, ale v nové scéně. Na Spark tarifu nemáme server, takže
skutečný souboj více hráčů v jednu chvíli nejde.

## Rozhodnutí

- **HP má každá parta svoje** (kopie bosse na týden). Max HP = 3000 jednotek × počet členů (aspoň 2).
  Ubrané HP zůstává mezi pokusy; úkol party je bosse během týdne „ukousat“.
- **Boss se střídá po týdnech** (ISO týden mod 3): Ignileo – srdce vulkánu, Aquavulp – vrchol ledových hor,
  Vessan – stará hospoda (interiér). Tajná vzpomínka na Trpitele (jen pro hráče, kteří zvolili konec;
  ostatní vidí „V temnotě se něco hýbe…“) přijde v další fázi.
- **Pokusy:** 2 denně + 1, když hráč ten den opravdu trénoval (silový trénink nebo ≥ 20 min kardia).
- **Duchové party bojují s tebou:** vedoucí Makromon každého dalšího člena (z jeho ducha v Aréně), řídí je
  AI. Jejich zranění se počítá do tvého pokusu. Když duch v Aréně chybí, člen se nezobrazí.
- **Pokus = souboj s „tělem“ bosse** přizpůsobeným hráči: level = level tvého vedoucího Makromona + 3,
  statistiky z druhu (Ignileo ← Ignaroth, Aquavulp ← Serpfin, Vessan ← Vessan #049, docs/adr/0176), HP těla = HP druhu × (4 + 3 × počet
  bojovníků). Zranění se převede na jednotky (celé tělo = 1000), takže slabý i silný hráč přispívá podobně,
  když hraje dobře. Pokus končí po 8 kolech, když padne celý tvůj tým, nebo když je tělo na nule (1000 jednotek).
- **Kolo:** ty (útok / lék / výměna), pak duchové, pak boss. Boss útočí na jednoho, nebo se 1 kolo „nadechuje“
  a další kolo zasáhne celý tým silným útokem (Erupce, Vánice, Sud). Fáze podle HP party (75/50/25 %):
  silnější útoky, častější nádech, v poslední fázi útočí dvakrát.
- **Stavy:** popálení a otrava bosse ubírají 1/16 HP druhu za kolo; spánek, paralýza, zmatení a omráčení
  boss odolá. Snížení útoku / obrany na bosse funguje.
- **Obrazovka na výšku:** nahoře jmenovka bosse v pixelovém rámu („VZPOMÍNKA · SRDCE VULKÁNU“) a velký
  ukazatel HP party se značkami fází, pod ním žetony KOLO a UKOUSNUTO; uprostřed scéna lokace s velkým bossem
  (dýchá, před nádechem září); dole **karty týmu** – tvůj Makromon zlatě, duchové a pomocníci vedle, sprity
  v plných barvách a celočíselném zvětšení, HP a stav na kartě. (Původní siluety proti světlu byly nečitelné.)
  Útok: karta poskočí, střela letí nahoru, záblesk, otřes, čísla zranění jako ve Final Fantasy.
  Panel: zpráva v rámečku, útoky 2 × 2 s typem a PP, Léky / Výměna / Odejít.
- **Předsíň:** karta stavu bosse (kolik je ukousnuto, fáze, kdo kolik ukousal), karta pokusů (kosočtverce),
  tlačítko vstupu, černé **„?“** otevře okno s pravidly.
- **Krypta vzpomínek** pod Městem (schody na trávníku vpravo od plotu, `tools/mapgen/town/crypt_entrance.py`):
  loď se sloupy a sarkofágy, **Oltář vzpomínek** a tři výklenky se vzpomínkami (plamen, lucerna, krystal);
  nad mísou se vznáší průsvitná vzpomínka bosse týdne. Do boje se vstupuje **jen u oltáře**; banner
  v Týdenní výzvě otevře předsíň jen k prohlédnutí. Mapa: `tools/mapgen/gen_crypt.py`.
- **Vývojářský nástroj** (jen debug build): v předsíni „Vyvolat trenéry“ – tři specialisté s Makromonem typu
  nejúčinnějšího proti bossovi (`Specialists`), aby šlo bojovat i bez dalších hráčů.
- **Data:** `parties/{pid}/raids/{týden}/m/{uid}` {name, dmg, attempts, updatedAt}. Každý píše jen svůj
  dokument; pravidla: attempts přesně +1, dmg přibude nejvýš o 1000. HP party = max − součet dmg.
- **Odměna:** když HP party klesne na 0, každý, kdo zaútočil aspoň jednou, dostane raidovou truhlu
  (stejná jako zlatá truhla týdenní výzvy). Neporažený boss nedává nic.

## Důsledky

- Souboj má vlastní logiku `RaidFight` (čistý Kotlin, testy) a vlastní pohled; běžný souboj zůstává beze změny.
- Podvod je možný jen úpravou aplikace a poškodí jen vlastní partu (stejně jako 0173).
- Vyvážení (3000/člen, 8 kol, tělo 4 + 3 × bojovníci) je v konstantách `Raid` – doladí se podle hraní.
