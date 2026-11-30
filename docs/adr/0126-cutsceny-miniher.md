# 0126 – Úvodní cutscény miniher: Výheň a Alchymie

**Stav:** přijato · 2026-11-30

## Kontext
Výheň (0118) i Alchymie (0125) začínaly jen textovým uvedením u NPC. Hráč by měl minihru nejdřív uvidět.

## Rozhodnutí
Dvě cutscény na `CutsceneView` (0096) – kamera nad pixelovými mapami, herci přes kód, titulky v dolním pruhu,
„Přeskočit“. Stejné tempo, tři záběry po ~7 s, celkem ~26 s.
- **Výheň** (`ForgeIntroCutsceneView`): Hory – kovárna, kouř z komína, žár v okně a dveřích → Stará kovárna – od dveří
  k peci, jiskry z ústí, Magmor u kovadliny → dílna z minihry (pozadí + pec ve stejném měřítku) – čtyři šlápnutí na měch,
  oheň se rozhoří, jiskry a uhlíky, otřesy; nad pecí se vynoří tři relikvie, nejdřív jako stíny, pak se rozzáří v paprscích.
- **Alchymie** (`AlchemyIntroCutsceneView`): Mlžné jezero – mlha houstne, za ní světla → Bludná bažina – od mol(čk)u
  k věži, bludičky, dým z komína, okna, ve dveřích Charmirra → laboratoř – kotel bublá, lahvičky létají na police,
  dvě stejné se slijí v záblesku; nad kotlem v paprscích vystoupá Elixír života.
- Přehrají se jednou při prvním setkání (`cutscene_forge_intro_seen`, `cutscene_alchemy_intro_seen` v GamePrefs),
  pak následuje původní uvedení u Magmora / Charmirry. Obě jsou ve vývojářských nástrojích (Cutscény).
