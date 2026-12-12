# 0176 – Vyvážení Makromonů: typy, statistiky, schopnosti, roadmapy útoků, rychlost a zkušenosti

Stav: přijato (2026-12-12)

## Proč

Souboje v Makrosvětě byly nevyvážené: rychlost nic nedělala (hráč táhl vždy první), útoky vlastního typu
neměly bonus, druhy měly statistiky bez měřítka (Gudwin 140 HP / 35 útok, Drakirra slabší než běžné
finální formy), útoky se učily jen při vývoji a strop byl level 50.

## Co se změnilo

- **Typy**: přibyl **Led** (Glacirra, ledové útoky dřív maskované jako voda/normální) a **Bojový** (Aqulinox,
  Gudwin, Tynafior). Druh má až **dva typy**, účinnost se násobí (`BattleEngine.effectiveness`). Tabulka typů
  odpovídá Pokémonům (bez temného, ocelového a kamenného).
- **Statistiky podle vzhledu** a jedné stupnice: 1. stupeň ~210, 2. stupeň ~270, finální forma ~340–360,
  samostatní ~300–340, legendy do 364. Rychlí vypadají rychle (Ignar, Grifben), těžcí jsou pomalí a tuzí (Krystalos).
- **Rychlost a priorita**: v kole táhne první útok s vyšší prioritou (QUICK ATTACK, AQUA JET, ICE SHARD, MACH PUNCH…),
  pak rychlejší Makromon (stupně rychlosti, paralýza, schopnost Rozběh).
- **STAB**: útok vlastního typu ×1,5 (Přizpůsobivost ×2).
- **Schopnosti** (`Ability.kt`): 21 pasivních vlastností – Plamen/Příliv/Zeleň, Levitace, Pevnost, Technik,
  Přizpůsobivost, Šupiny, Tuk, Filtr, Lovec, Nespavost, Vodní závoj, Čistá mysl, Regenerace, Statika, Žhavé tělo,
  Jedovatý trn, Roztomilost, Mrazivé tělo, Rozběh. Platí v soubojích na mapě i v raidu (boss schopnost nemá).
- **Nové efekty útoků**: rychlost nahoru/dolů, léčení (HEAL – polovina HP), vysátí HP (`Move.drain`).
- **Katalog útoků** `Moves.kt` (186 útoků, ~95 nových). Jména starých útoků zůstala (jsou v uložených sadách);
  ledové útoky jsou teď typu Led.
- **Roadmapy** `species/Learnsets.kt`: každý druh začíná 2–3 útoky (první je zraňující a vlastního typu),
  pak se učí s levelem až do 80. Vyvinutý druh umí i útoky předchůdců. Při povýšení se nové útoky rovnou naučí do
  volných míst, jinak čekají v **Kapse → Útoky a roadmapa**, kde jde kdykoli vzít do boje jakýkoli už naučený útok.
  Makrodex ukazuje typy, schopnost a roadmapu druhu.
- **Level až 80**: prvních 50 prahů XP beze změny, dál krok roste o 100.
- **Zkušenosti** (`BattleXp`): výnos druhu (součet statistik / 4) × level soupeře / 5 × poměr levelů
  ((2L+10)/(L+Lp+10))^2,5 × trenér 1,5 × vzácnost 1–3. Silnější druhy v pozdějších lokacích dávají víc;
  na začátku hry zůstává ~20 XP za souboj. Chycení dá polovinu.
- **Vessan (#049)**: Gudwin ve stáří (vývoj na levelu 36), Normální / Psycho, Čistá mysl. Divoký jen v Chrámu Hlubiny.
  Raid „Stará hospoda“ bere statistiky od Vessana.
- **Srovnání uložených sad**: jednorázově (`MovesetMigration`) zmizí útoky, které druh na svém levelu ještě
  neumí, a volná místa se doplní naposledy naučenými.
- **Aréna**: síla ducha (součet levelů) až 480 – pravidla Firestore je potřeba znovu publikovat.
- Ladění: `--es debug_give 003:30,013:22` přidá chycené Makromony (jen debug build).

## Ověření

`BalanceTest`: roadmapy (start, typ, pořadí, do vysokých levelů), každý finální druh na levelu 30/50/80 potřebuje
1,2–6 ran na průměrného soupeře, priorita a rychlost, schopnosti a dva typy, XP. Hrubé vyvážení bylo spočítané
simulací soubojů každý s každým (finální formy vyhrávají 26–85 %, legendy nahoře).

## Tabulka druhů

| # | Makromon | Typ | Schopnost | HP | Útok | Obrana | Rychl. | Součet | Vývoj |
|---|---|---|---|---|---|---|---|---|---|
| 001 | Ignar | Oheň | Plamen | 46 | 60 | 44 | 66 | 216 | → #002 na lv 4 |
| 002 | Ignaroc | Oheň | Plamen | 58 | 72 | 52 | 88 | 270 | → #003 na lv 10 |
| 003 | Ignaroth | Oheň / Drak | Plamen | 76 | 94 | 70 | 108 | 348 |  |
| 004 | Aqulin | Voda | Příliv | 48 | 50 | 62 | 52 | 212 | → #005 na lv 4 |
| 005 | Aqulind | Voda | Příliv | 66 | 64 | 80 | 66 | 276 | → #006 na lv 10 |
| 006 | Aqulinox | Voda / Bojový | Příliv | 90 | 96 | 100 | 72 | 358 |  |
| 007 | Flori | Tráva | Zeleň | 48 | 50 | 52 | 54 | 204 | → #008 na lv 4 |
| 008 | Florind | Tráva | Zeleň | 64 | 66 | 66 | 68 | 264 | → #009 na lv 10 |
| 009 | Florindra | Tráva / Psycho | Zeleň | 92 | 82 | 92 | 76 | 342 |  |
| 010 | Umbex | Duch | Levitace | 100 | 90 | 84 | 56 | 330 |  |
| 011 | Lumex | Duch / Víla | Lovec | 84 | 98 | 68 | 100 | 350 |  |
| 012 | Spirra | Normální | Technik | 48 | 50 | 46 | 56 | 200 |  |
| 013 | Flamirra | Oheň | Žhavé tělo | 70 | 116 | 62 | 96 | 344 |  |
| 014 | Aquirra | Voda | Vodní závoj | 112 | 74 | 88 | 66 | 340 |  |
| 015 | Verdirra | Tráva | Regenerace | 84 | 88 | 102 | 66 | 340 |  |
| 016 | Shadirra | Duch | Lovec | 68 | 98 | 64 | 110 | 340 |  |
| 017 | Charmirra | Víla | Roztomilost | 88 | 84 | 96 | 74 | 342 |  |
| 018 | Glacirra | Led | Mrazivé tělo | 76 | 94 | 96 | 74 | 340 |  |
| 019 | Drakirra | Drak | Šupiny | 86 | 104 | 82 | 92 | 364 |  |
| 020 | Finlet | Voda | Rozběh | 30 | 20 | 30 | 70 | 150 | → #021 na lv 8 |
| 021 | Serpfin | Voda / Drak | Šupiny | 96 | 104 | 78 | 72 | 350 |  |
| 022 | Mycit | Normální | Technik | 46 | 48 | 42 | 62 | 198 | → #023 na lv 7 |
| 023 | Mydrus | Jed / Tráva | Jedovatý trn | 88 | 80 | 88 | 60 | 316 |  |
| 024 | Soulu | Duch | Levitace | 44 | 56 | 38 | 64 | 202 | → #025 na lv 5 |
| 025 | Soulex | Duch | Levitace | 60 | 74 | 52 | 86 | 272 | → #026 na lv 10 |
| 026 | Soulord | Duch / Psycho | Levitace | 80 | 102 | 68 | 106 | 356 |  |
| 027 | Phantil | Voda / Duch | Tuk | 62 | 46 | 48 | 50 | 206 | → #028 na lv 6 |
| 028 | Phantius | Voda / Duch | Tuk | 84 | 62 | 66 | 62 | 274 | → #029 na lv 12 |
| 029 | Phantiax | Voda / Duch | Tuk | 112 | 84 | 90 | 64 | 350 |  |
| 030 | Gudwin | Normální / Bojový | Tuk | 118 | 96 | 82 | 44 | 340 | → #049 na lv 36 |
| 031 | Axlu | Voda / Víla | Regenerace | 110 | 76 | 84 | 70 | 340 |  |
| 032 | Mysnic | Země | Pevnost | 50 | 46 | 72 | 40 | 208 | → #033 na lv 10 |
| 033 | Mysnor | Země | Pevnost | 82 | 86 | 118 | 48 | 334 |  |
| 036 | Tynafi | Oheň | Roztomilost | 58 | 62 | 50 | 60 | 230 | → #037 na lv 8 |
| 037 | Tynafior | Oheň / Bojový | Plamen | 86 | 104 | 78 | 72 | 340 |  |
| 038 | Johnsova | Elektro / Létavý | Nespavost | 50 | 54 | 44 | 68 | 216 | → #039 na lv 10 |
| 039 | Grifben | Elektro / Létavý | Statika | 82 | 92 | 68 | 102 | 344 |  |
| 040 | Lumivix | Víla | Rozběh | 76 | 86 | 66 | 102 | 330 |  |
| 041 | Psychirra | Psycho | Přizpůsobivost | 70 | 104 | 66 | 100 | 340 |  |
| 042 | Hunfrey | Normální / Psycho | Lovec | 80 | 90 | 72 | 94 | 336 |  |
| 043 | Kendl | Duch / Oheň | Žhavé tělo | 70 | 86 | 96 | 50 | 302 |  |
| 044 | Gemak | Země | Pevnost | 52 | 50 | 74 | 34 | 210 | → #045 na lv 10 |
| 045 | Krystalos | Země | Filtr | 86 | 98 | 118 | 38 | 340 |  |
| 047 | Magmor | Oheň / Země | Žhavé tělo | 86 | 98 | 96 | 48 | 328 |  |
| 049 | Vessan | Normální / Psycho | Čistá mysl | 120 | 92 | 90 | 48 | 350 |  |

- **Ignar**: 1 EMBER, 1 SCRATCH, 1 GROWL, 6 SMOKESCREEN, 9 FLAME WHEEL, 13 FIRE FANG, 17 SLASH, 22 LAVA PLUME, 28 FLAMETHROWER, 34 DRAGONBREATH, 40 HEAT WAVE, 47 FIRE BLAST, 55 FLARE BLITZ
- **Ignaroc**: 1 EMBER, 1 SCRATCH, 1 SMOKESCREEN, 7 FLAME WHEEL, 10 FIRE FANG, 14 SLASH, 18 DRAGONBREATH, 22 LAVA PLUME, 27 FLAMETHROWER, 32 DRAGON CLAW, 38 HEAT WAVE, 45 FIRE BLAST, 52 SWORDS DANCE, 60 FLARE BLITZ
- **Ignaroth**: 1 EMBER, 1 FIRE FANG, 1 DRAGONBREATH, 12 SLASH, 16 LAVA PLUME, 20 DRAGON CLAW, 25 FLAMETHROWER, 30 SWORDS DANCE, 35 HEAT WAVE, 40 DRAGON PULSE, 46 FIRE BLAST, 52 FLARE BLITZ, 58 DRAGON DANCE, 64 OUTRAGE, 72 ERUPTION, 78 DRACO METEOR
- **Aqulin**: 1 WATER GUN, 1 TACKLE, 5 TAIL WHIP, 8 AQUA JET, 11 BITE, 15 BUBBLE BEAM, 19 WATER PULSE, 24 AQUA RING, 29 WATERFALL, 35 AQUA TAIL, 42 SURF, 50 HYDRO PUMP
- **Aqulind**: 1 WATER GUN, 1 BITE, 1 AQUA JET, 7 BUBBLE BEAM, 11 WATER PULSE, 15 ROCK SMASH, 20 AQUA RING, 25 WATERFALL, 30 CRUNCH, 36 AQUA TAIL, 43 SURF, 50 HYDRO PUMP
- **Aqulinox**: 1 WATER PULSE, 1 ROCK SMASH, 1 AQUA JET, 12 BITE, 16 BRICK BREAK, 20 WATERFALL, 25 AQUA RING, 30 BULK UP, 35 AQUA TAIL, 40 DRAIN PUNCH, 46 SURF, 52 CRUNCH, 58 HYDRO PUMP, 64 CLOSE COMBAT, 72 HYDRO CANNON
- **Flori**: 1 VINE WHIP, 1 TACKLE, 1 GROWL, 6 MEGA DRAIN, 9 RAZOR LEAF, 13 SLEEP POWDER, 17 MAGICAL LEAF, 22 SEED BOMB, 28 SYNTHESIS, 34 GIGA DRAIN, 42 LEAF BLADE, 50 SOLAR BEAM
- **Florind**: 1 VINE WHIP, 1 RAZOR LEAF, 1 MEGA DRAIN, 7 SLEEP POWDER, 11 MAGICAL LEAF, 15 HEADBUTT, 19 SEED BOMB, 24 SYNTHESIS, 29 GIGA DRAIN, 35 ZEN HEADBUTT, 42 LEAF BLADE, 50 ENERGY BALL, 58 SOLAR BEAM
- **Florindra**: 1 RAZOR LEAF, 1 MEGA DRAIN, 1 CONFUSION, 12 SLEEP POWDER, 16 SEED BOMB, 20 PSYBEAM, 25 GIGA DRAIN, 30 SYNTHESIS, 35 LEAF BLADE, 40 PSYCHIC, 46 ENERGY BALL, 52 GROWTH, 58 PETAL DANCE, 65 SOLAR BEAM, 72 WOOD HAMMER, 78 MIND SPIRAL
- **Umbex**: 1 LICK, 1 SPITE, 1 NIGHT SHADE, 8 ASTONISH, 12 CONFUSE RAY, 16 HEX, 21 SHADOW BALL, 26 PAIN SPLIT, 32 DARK PULSE, 38 MEMENTO, 44 PHANTOM FORCE, 52 SOUL DRAIN, 60 POLTERGEIST
- **Lumex**: 1 HEX, 1 DISARMING VOICE, 1 CHARM, 8 FAIRY WIND, 12 SHADOW SNEAK, 16 DRAINING KISS, 21 SHADOW BALL, 26 DAZZL.GLEAM, 32 DARK PULSE, 38 MOONLIGHT, 44 PLAY ROUGH, 52 MOONBLAST, 60 POLTERGEIST
- **Spirra**: 1 TACKLE, 1 GROWL, 5 QUICK ATTACK, 9 TAIL WHIP, 13 BITE, 17 SPIRAL SPIN, 22 HEADBUTT, 28 SLASH, 34 SWORDS DANCE, 40 BODY SLAM, 48 DOUBLE-EDGE, 56 EXTREME SPEED
- **Flamirra**: 1 EMBER, 1 TACKLE, 1 QUICK ATTACK, 13 BITE, 15 FIRE FANG, 18 FLAME WHEEL, 21 LAVA PLUME, 26 SLASH, 30 CRUNCH, 34 FLAMETHROWER, 38 SWORDS DANCE, 41 DIG, 44 HEAT WAVE, 52 FIRE BLAST, 60 FLARE BLITZ
- **Aquirra**: 1 WATER GUN, 1 TACKLE, 1 AQUA JET, 13 BUBBLE BEAM, 15 WATER PULSE, 18 AQUA RING, 21 BITE, 26 WATERFALL, 32 SURF, 38 ICE BEAM, 44 AQUA TAIL, 52 HYDRO PUMP, 60 HYDRO CANNON
- **Verdirra**: 1 VINE WHIP, 1 TACKLE, 1 MEGA DRAIN, 13 RAZOR LEAF, 15 MAGICAL LEAF, 18 SYNTHESIS, 21 SEED BOMB, 26 GIGA DRAIN, 32 LEAF BLADE, 38 SWORDS DANCE, 44 ENERGY BALL, 52 SOLAR BEAM, 60 WOOD HAMMER
- **Shadirra**: 1 LICK, 1 TACKLE, 1 SHADOW SNEAK, 13 ASTONISH, 15 HEX, 18 WILL-O-WISP, 21 SHADOW CLAW, 26 SHADOW BALL, 32 DARK PULSE, 38 AGILITY, 44 PHANTOM FORCE, 52 SOUL DRAIN, 60 POLTERGEIST
- **Charmirra**: 1 FAIRY WIND, 1 TACKLE, 1 CHARM, 13 DISARMING VOICE, 15 DRAINING KISS, 18 SWEET KISS, 21 MAGICAL LEAF, 26 DAZZL.GLEAM, 32 MOONLIGHT, 38 PLAY ROUGH, 44 PSYCHIC, 52 MOONBLAST, 60 CRYSTAL WINGS
- **Glacirra**: 1 POWDER SNOW, 1 TACKLE, 1 ICE SHARD, 13 BITE, 15 ICY WIND, 18 ICE FANG, 21 AURORA BEAM, 26 FREEZE-DRY, 32 ICICLE CRASH, 38 ICE BEAM, 44 BODY SLAM, 52 BLIZZARD, 60 DOUBLE-EDGE
- **Drakirra**: 1 TWISTER, 1 DRAGONBREATH, 1 QUICK ATTACK, 13 BITE, 15 DRAGON CLAW, 20 SLASH, 26 DRAGON DANCE, 32 DRAGON PULSE, 38 CRUNCH, 44 DRAGON RUSH, 50 FLAMETHROWER, 56 OUTRAGE, 64 EXTREME SPEED, 72 DRACO METEOR
- **Finlet**: 1 WATER GUN, 1 TACKLE, 4 AQUA JET, 7 SAND ATTACK, 12 BUBBLE BEAM, 18 WATER PULSE, 25 WATERFALL
- **Serpfin**: 1 WATER PULSE, 1 BITE, 1 TWISTER, 12 AQUA TAIL, 16 DRAGONBREATH, 20 WATERFALL, 25 CRUNCH, 30 DRAGON DANCE, 35 SURF, 40 DRAGON PULSE, 46 AQUA RING, 52 HYDRO PUMP, 58 DRAGON RUSH, 64 OUTRAGE, 72 HYDRO CANNON
- **Mycit**: 1 TACKLE, 1 CRYSTAL SHARD, 4 GROWL, 6 POISON STING, 10 QUICK ATTACK, 14 BITE, 19 ACID, 25 FURY ATTACK, 32 HYPER FANG
- **Mydrus**: 1 POISON STING, 1 VINE WHIP, 1 ACID, 10 STUN SPORE, 14 MEGA DRAIN, 18 SLUDGE, 22 TOXIC, 27 GIGA DRAIN, 32 POISON JAB, 38 SYNTHESIS, 44 SLUDGE BOMB, 50 ENERGY BALL, 56 TOXIC AURA, 62 GUNK SHOT, 70 BELCH
- **Soulu**: 1 LICK, 1 ASTONISH, 4 NIGHT SHADE, 8 HYPNOSIS, 12 CONFUSE RAY, 16 HEX, 22 SHADOW BALL, 30 DARK PULSE
- **Soulex**: 1 LICK, 1 NIGHT SHADE, 1 SHADOW SNEAK, 7 HYPNOSIS, 10 SHADOW PUNCH, 14 HEX, 18 CONFUSE RAY, 23 SHADOW CLAW, 28 SHADOW BALL, 34 DARK PULSE, 42 PHANTOM FORCE
- **Soulord**: 1 SHADOW PUNCH, 1 CONFUSION, 1 SHADOW SNEAK, 12 HYPNOSIS, 16 HEX, 20 PSYBEAM, 25 SHADOW BALL, 30 MEDITATE, 35 PSYCHIC, 40 DARK PULSE, 46 PHANTOM FORCE, 52 AGILITY, 58 SOUL DRAIN, 65 MIND SPIRAL, 72 POLTERGEIST
- **Phantil**: 1 WATER GUN, 1 TACKLE, 4 LICK, 7 BUBBLE BEAM, 11 ASTONISH, 15 WATER PULSE, 20 HEX, 26 SHADOW BALL, 33 SURF
- **Phantius**: 1 WATER GUN, 1 LICK, 1 BUBBLE BEAM, 8 WATER PULSE, 12 HEX, 16 AQUA RING, 21 SHADOW BALL, 26 WATERFALL, 32 SURF, 38 SPECTRAL TIDE, 45 HYDRO PUMP
- **Phantiax**: 1 WATER PULSE, 1 HEX, 1 SHADOW BALL, 14 AQUA RING, 18 ICY WIND, 22 WATERFALL, 27 SPECTRAL TIDE, 32 SURF, 38 DARK PULSE, 44 DRAGON PULSE, 50 SOUL DRAIN, 56 HYDRO PUMP, 62 BLIZZARD, 70 ORIGIN PULSE, 78 POLTERGEIST
- **Gudwin**: 1 TACKLE, 1 LULLABY, 1 ROCK SMASH, 6 WISE WORDS, 10 HEADBUTT, 15 POWER-UP PUNCH, 20 BODY SLAM, 25 SNORE, 30 SLACK OFF, 35 BRICK BREAK, 40 HEAVY SLAM, 46 BULK UP, 52 DRAIN PUNCH, 58 GIGA IMPACT, 66 CLOSE COMBAT
- **Axlu**: 1 WATER GUN, 1 CHARM, 1 FAIRY WIND, 8 REGENERATE, 12 BUBBLE BEAM, 16 DRAINING KISS, 21 WATER PULSE, 26 DAZZL.GLEAM, 32 SURF, 38 MOONLIGHT, 44 MOONBLAST, 52 HYDRO PUMP, 60 ORIGIN PULSE
- **Mysnic**: 1 STONE TOSS, 1 HARDEN, 4 SAND ATTACK, 7 MUD-SLAP, 11 SHELL SLAM, 15 BOULDER GUARD, 20 MUD SHOT, 26 ROCK SLIDE, 32 DIG, 40 STONE FORTRESS
- **Mysnor**: 1 SHELL SLAM, 1 HARDEN, 1 MUD-SLAP, 12 BOULDER GUARD, 16 BULLDOZE, 20 ROCK SLIDE, 25 HEADBUTT, 30 DIG, 36 STONE FORTRESS, 42 EARTH POWER, 48 STONE EDGE, 55 HEAVY SLAM, 62 EARTHQUAKE
- **Tynafi**: 1 EMBER, 1 TACKLE, 1 CHARM, 5 BITE, 9 FIRE FANG, 13 FURY ATTACK, 18 FLAME WHEEL, 24 PLAY ROUGH, 30 FLAMETHROWER
- **Tynafior**: 1 FIRE FANG, 1 ROCK SMASH, 1 BITE, 10 FLAME WHEEL, 14 LOW KICK, 18 CRUNCH, 22 LAVA PLUME, 27 BRICK BREAK, 32 BULK UP, 37 FLAMETHROWER, 42 SKY UPPERCUT, 48 WILDFIRE MANE, 54 FIRE BLAST, 60 CLOSE COMBAT, 68 FLARE BLITZ
- **Johnsova**: 1 THUNDER SHOCK, 1 PECK, 4 GUST, 7 QUICK ATTACK, 9 THUNDER WAVE, 12 WING ATTACK, 16 SPARK, 21 AERIAL ACE, 27 SHOCK WAVE, 34 AIR SLASH, 42 THUNDERBOLT
- **Grifben**: 1 SPARK, 1 WING ATTACK, 1 THUNDER WAVE, 12 SLASH, 16 AERIAL ACE, 20 STATIC FEATHERS, 25 DISCHARGE, 30 AIR SLASH, 35 DRILL PECK, 40 THUNDERBOLT, 46 TAILWIND, 52 STORM DIVE, 58 THUNDER, 65 BRAVE BIRD, 72 THUNDERSTORM
- **Lumivix**: 1 FAIRY WIND, 1 BABY-DOLL, 1 QUICK ATTACK, 6 DISARMING VOICE, 10 MAGICAL LEAF, 14 CRYSTAL SHARD, 18 DRAINING KISS, 23 DAZZL.GLEAM, 28 SWEET KISS, 34 PLAY ROUGH, 40 MOONLIGHT, 46 MOONBLAST, 54 CRYSTAL WINGS
- **Psychirra**: 1 CONFUSION, 1 TACKLE, 1 QUICK ATTACK, 13 PSYBEAM, 15 HYPNOSIS, 18 CONFUSE RAY, 21 ZEN HEADBUTT, 26 AGILITY, 32 PSYCHIC, 38 SHADOW BALL, 44 DAZZL.GLEAM, 52 MIND SPIRAL, 60 MEDITATE
- **Hunfrey**: 1 TACKLE, 1 MAGIC CARD, 1 SAND ATTACK, 5 LEER, 8 QUICK ATTACK, 12 CONFUSION, 16 SLASH, 20 STRATEGIC PLAY, 25 PSYBEAM, 30 PLAY ROUGH, 36 ZEN HEADBUTT, 42 PSYCHIC, 48 HYPNOSIS, 55 HYPER VOICE, 62 MASTER PLAN
- **Kendl**: 1 NIGHT SHADE, 1 EMBER, 1 SMOKESCREEN, 5 CONFUSE RAY, 9 WILL-O-WISP, 13 HEX, 17 FLAME WHEEL, 22 WAX SHELL, 27 SHADOW BALL, 33 LAVA PLUME, 40 FLAMETHROWER, 48 BLUE INFERNO, 56 POLTERGEIST
- **Gemak**: 1 CRYSTAL SHARD, 1 HARDEN, 1 TACKLE, 4 MUD-SLAP, 7 BITE, 10 CRYSTAL ROLL, 14 DIG, 19 ROCK SLIDE, 25 CRUNCH, 32 CRYSTAL BASH
- **Krystalos**: 1 CRYSTAL ROLL, 1 HARDEN, 1 BITE, 12 DIG, 16 ROCK SLIDE, 20 BOULDER GUARD, 25 CRUNCH, 30 CRYSTAL BASH, 36 BULLDOZE, 42 EARTH POWER, 48 STONE EDGE, 55 EARTHQUAKE, 62 STONE FORTRESS, 70 GEM STORM
- **Magmor**: 1 EMBER, 1 MUD-SLAP, 1 SMOKESCREEN, 6 FIRE FANG, 10 BULLDOZE, 14 FLAME WHEEL, 18 DIG, 23 LAVA PLUME, 28 ROCK SLIDE, 34 EARTH POWER, 40 FLAMETHROWER, 46 EARTHQUAKE, 52 HEAT WAVE, 60 FIRE BLAST, 70 ERUPTION
- **Vessan**: 1 HEADBUTT, 1 CONFUSION, 1 WISE WORDS, 36 ZEN HEADBUTT, 38 BODY SLAM, 40 LULLABY, 42 MEDITATE, 46 PSYCHIC, 50 SLACK OFF, 55 HEAVY SLAM, 60 STRATEGIC PLAY, 66 DRAIN PUNCH, 72 GIGA IMPACT, 78 MIND SPIRAL
