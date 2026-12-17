# 0199 – Sjednocení vzhledu: hlavičky, dialogy, Makrodex a Obchod ze dřeva, odezva na stisk

## Kontext (17. 12.)
Samuel schválil celý blok A z plánu: audit vzhledu, pravidla stylu fitness části, dřevo pro zbývající obrazovky
Makrosvěta a drobné animace.

Audit: všechny hlavní obrazovky jsem nafotil v emulátoru (nový přepínač `--es debug_screen …`). Fitness část už
z velké části drží jednu paletu (krémové pozadí, tmavě zelené karty, oranžové akcenty). Nesourodé bylo:
- hlavičky stránek – štítek někde olivový, někde oranžový nebo rezavý, u Profilu bez pilulky; nadpisy 32–44 sp,
  „HISTORIE“ velkými písmeny, „Tréninkový Rozvrh“ s velkým R;
- dialogy – část byla systémová bílá (PDF report, smazání účtu);
- Úspěchy – anglické názvy (Protein Starter…), zamčené medaile skoro nečitelné;
- **Makrodex a Obchod v Makrosvětě** měly krémový fitness vzhled uprostřed dřevěného světa (deník, Kapsa, mapa).

## Rozhodnutí
### Pravidla vzhledu fitness části
- **Hlavička stránky** = styl `PageBadge` + `PageTitle` (`res/values/styles.xml`):
  - štítek: pilulka, 11 sp, `sans-serif-black`, krémový text;
  - **barva štítku podle části aplikace:** trénink rezavá (`PageBadge.Training`), jídlo oranžová (`PageBadge.Food`),
    ostatní olivová (`PageBadge`) – stejná logika jako vzhled oznámení v ADR 0198;
  - nadpis 40 sp, `sans-serif-black`, tmavě zelený, první písmeno velké, zbytek malý.
  - Použito v Plánu, Snackách, Historii, Profilu, Nastavení, Úspěších a ladicích Nastaveních.
- **Dialogy:** `materialAlertDialogTheme` = `ThemeOverlay.Makroflow.Dialog` – krémová karta se zaoblením 24 dp,
  tučný tmavě zelený nadpis, hlavní tlačítko tmavě zelená pilulka, vedlejší olivový text. Platí pro všechny
  `MaterialAlertDialogBuilder`; PDF report a smazání účtu na něj převedené. Nové dialogy jen přes
  `MaterialAlertDialogBuilder`.
- **Úspěchy:** české názvy (Bílkovinový začátečník … Bílkovinová legenda), „Zaloguj“ → „Zapiš“, zamčené medaile
  a texty kontrastnější.

### Makrosvět
- **Makrodex** (boční menu i budova ve Městě) je dřevěná obrazovka se stejným obsahem jako Makrodex v deníku.
  Načítání dat přesunuto z `QuestJournalFragment` do `CollectionHost.renderDex()`, deník i obrazovka ho sdílí
  (jako Kapsa a Batoh v ADR 0196). Stará Material verze (`fragment_pokedex.xml`, RecyclerView) smazána.
- **Obchod** je dřevěný: cedule „Obchod“ se zůstatkem mincí, záložky Bally / Návnady / Semínka jako v Makrodexu,
  světlé dřevěné dlaždice s pixelovou ikonou a tlačítkem „Koupit · cena“. Na co nemáš, má tlumené tlačítko;
  po klepnutí se dlaždice zatřese a výstražné oznámení řekne, kolik mincí chybí. Po nákupu dlaždice pružně
  poskočí. Systémový dialog „Málo coinů“ zmizel.

### Animace
- **Odezva na stisk:** `common/PressFeedback.kt` přidá klikacím kartám a tlačítkům `StateListAnimator`
  (zmáčknutí na 97 %, pružný návrat). MainActivity ho připojí ke každému pohledu fragmentu i bottom sheetu
  (`FragmentLifecycleCallbacks`, znovu po 0,9 s pro obsah načtený z databáze). Vynechané: přepínače, pole,
  posuvníky, seznamy a velké plochy přes celou obrazovku.
- **Přechod stránek** v hlavní navigaci: nová stránka krátce vyjede zespodu s prolnutím (`anim/page_enter`),
  stará rychle zmizí (`anim/page_exit`).
- Dopočítávání kalorií na Přehledu dne už existovalo (`countUp`).

### Ladění
`adb shell am start -n cz.uhk.macroflow/.common.MainActivity --es debug_screen plan|snack|history|profile|
appsettings|settings|achievements|pokedex|inventory|trainer|report` otevře rovnou danou obrazovku;
v `MakromonMapActivity` přibylo `--es debug_open pokedex|obchod`.

## Otevřené (rozhodne Samuel)
- V Obchodě jsou dvě návnady se jmény a obrázky ze známé hry (Spooky Plate, Black Belt – obrázky
  z img.pokemondb.net, popisy jmenují Gengara a Machampa). Nesahal jsem na ně, ale před širším testováním by je
  bylo dobré přejmenovat a nakreslit vlastní ikonky.
- Obrazovka kamery u tréninku (černé pozadí, šedé pilulky) zůstala, protože jde o náhled kamery.
