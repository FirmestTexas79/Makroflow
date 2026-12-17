# 0197 – Oznámení jako dřevěné karty v celé aplikaci, rekord jen za novou váhu

## Kontext (17. 12.)
Samuel napsal, že skoro všechna oznámení dole na obrazovce jsou výchozí systémový toast. Celkem šlo o:
- 94× `Toast.makeText`;
- 8× Snackbar (po přidání a smazání jídla nebo série s tlačítkem ZPĚT);
- 181× `showMapToast` v Makrosvětě – systémový toast s vlastním „gameboy“ vzhledem.

Jako vzor uvedl dřevěnou kartu s XP Makromona z ADR 0080. Na otázku k vzhledu vybral **dřevěnou kartu všude**,
i ve fitness části.

K tréninku chtěl vyskakovací animaci za nový rekord. Rekord ale jen tehdy, když zvedne **novou nejvyšší váhu** –
ne za lepší předpověď 1RM. Dosud byl rekord podle odhadu 1RM (ADR 0140), takže „rekord“ vyskočil i za víc
opakování nebo lepší rezervu. Vybral, že stejná definice platí i pro trofeje v Domově.

## Rozhodnutí
### Oznámení (`pokemon/skills/ui/GameToast.kt`)
- **Vlastní okno:** `GameToast` ukazuje kartu v samostatném okně (`TYPE_APPLICATION`, token aktivity, bez fokusu).
  Je proto vidět i nad bottom sheety a dialogy; dřív se karta přidávala do obsahu aktivity a byla by pod nimi.
- **Jakýkoli Context:** jde volat i s aplikačním Contextem. `GameToast.init(application)` sleduje aktivitu vpředu
  a volá ho LoginActivity i MainActivity.
- **Bez aktivity** (aplikace na pozadí) zůstane obyčejný Toast.
- **`GameToast.say(ctx, text, kind?, action?, bottom)`** nahrazuje všechny `Toast.makeText(…).show()`:
  - první řádek textu je nadpis, další podtitulek;
  - emoji na začátku („✅ Kód uplatněn!“) se přesune do dlaždice s ikonou;
  - bez `kind` se druh odhadne z textu (`ToastText.guess`):
    - chyba ⚠️ – oranžový nadpis;
    - hotovo ✅;
    - odemčeno 🏆 – zlatý nadpis;
    - jinak info 💬.
- **Nové druhy karet:** OK, ERROR a RECORD.
- **Snackbary se ZPĚT** jsou teď karta s tlačítkem ZPĚT: dole u palce, zůstává 4,5 s, dá se na ni klepnout.
- **Texty na mapě** (`showMapToast`) jsou karta dole. Nahoře je HUD a uprostřed postava.
  `layout_custom_toast.xml` a `bg_gameboy_toast.xml` jsou smazané.
- **Časování:** krátké zprávy zůstávají ~2 s, dlouhé texty z mapy až 7 s. Ve frontě čekají nejvýš 3 karty, aby
  rychlé klepání nenasypalo frontu na půl minuty.
- **XP z aplikace** (`MakromonXpController`) má stejnou kartu jako XP po souboji: „+N XP“, jméno, ukazatel levelu,
  při levelu karta „LEVEL N!“ s novým útokem. Dřív byl text „🎉 X získal N XP!“ v toastu.

### Rekord = nová nejvyšší váha (`Progression`)
- `recordWeight(set)` = váha pracovní série, null u rozehřívací série a vlastní váhy.
- `bestRecord` vrací nejtěžší sérii; při stejné váze tu s víc opakováními.
- `isRecord(váha, dosavadní)` = váha ≥ dosavadní + **0,2 kg** (`RECORD_STEP`). Převod z liber 72,5 ↔ 72,57 rekord
  nedělá, první zápis cviku taky ne.
- Platí jednotně pro:
  - text v okně zápisu („Nejvyšší váha, co jsi zvedl – rekord 🏆“; odhad 1RM zůstává jen jako informace);
  - oslavu po uložení;
  - „Nové rekordy“ v souhrnu tréninku („★ Bench · 80 kg × 5“);
  - „Rekord“ v Atlasu (dřív „Rekord (1RM)“);
  - trofeje v Domově: `RecordEvent.weight` místo `estimate`, detail ukazuje „Dřív nejvýš X kg“.

### Oslava rekordu (`pokemon/skills/ui/RecordPopup.kt`)
- Po uložení série s novou nejvyšší váhou vyskočí přes celou obrazovku, ve vlastním okně nad zápisem série:
  - ztmavení, zlaté pixelové paprsky (točí se), konfety;
  - zlatá trofej ve tvaru podle partie cviku, stejná jako na polici; spadne shora a dopruží;
  - dřevěná cedule s textem:
    - „NOVÝ REKORD!“
    - název cviku
    - „80 kg × 5“
    - „+2,5 kg proti minulému rekordu (77,5 kg)“
    - „Trofej na tebe čeká doma v Makrosvětě.“
- Fanfára výhry (respektuje nastavení zvuků) a vibrace. Zavře se klepnutím nebo sama po 5 s.

## Důsledky
- V kódu nezůstal žádný `Toast.makeText` ani Snackbar kromě zálohy v `GameToast`.
- Rekordy podle váhy jsou vzácnější a srozumitelnější. Trofeje se přepočítají z deníku podle nové definice.
  Starší rekordy jen za opakování z police zmizí. Oslavené klíče v `home_trophies_seen` zůstanou, takže se staré
  rekordy znovu neoslavují.
- Testy: `ToastTextTest` (ikona a druh) a upravené `ProgressionTest` (rekord podle váhy, víc opakování rekord není,
  převod z liber).
