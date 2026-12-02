# 0123 – Archeologie a Písečná hrobka

**Stav:** přijato · **Datum:** 2026-11-29

## Kontext
Třetí povolání regionu 2 (po Sadařství a Rybaření) a hlavní obsah zóny 2. Částečně AFK, částečně aktivní.
Zadání: AFK kopání vynáší měnu a suroviny, na každém TIKu se hází kostkou na nález; nález se pak vykope aktivně
(lopatka → štětec → vyzvednutí), má kvalitu a dává bonusy povolání, jiným povoláním i celé hře. Vlastní velká
lokace s kamerou, prospektorování dalších nalezišť („teplo / zima“), archeolog NPC, skládání kostry Prastarého.

## Rozhodnutí
### Lokace
- **Písečná hrobka** (`SAND_TOMB`, `cave/SandTomb.kt`, `tools/mapgen/gen_tomb.py`, díly `tools/mapgen/tomb/`):
  320 × 640, kamera (160 art px na šířku). Vstup štěrbinou dole v Ozvěnovém kaňonu (`EchoCanyon.TOMB_NODE`).
  Oranžový písek s čeřinami a šupinatými skvrnami, rudé terasy se sloupovým čelem, obří žebra a lebka Prastarého,
  povalená stéla s modrými glyfy, schody a sloupy chrámu, kostnice, rokle, zapečetěné dveře s pečetí 019.
- **Tábor archeoložky Sarii** (Makromon Mysnor): stan, stůl s nálezy (= Sbírka), tabule s mapou, bedny.
- Živý písek: `TombFxView` (zrnka ve větru, prachový vír, prach ve světle pod štěrbinou).

### Měna, suroviny, nástroje
- **Střepy** (měna) + Drobná kost, Prastarý obratel, Jantar, **Stará mince** (u Sarie za 5 🪙). Suroviny jdou do dílny.
- **Lopatka** (slot TROWEL, AFK efektivita) a **štětec** (slot BRUSH, aktivní část: širší pásmo tempa, rychlejší
  čištění), oboje stará + měď/stříbro/zlato. **Archeologův set** (klobouk, košile, kalhoty, boty) + bonus sady.
  Starou lopatku a štětec dá Saria při prvním rozhovoru.

### Naleziště a nálezy
- 8 nalezišť = `GatherSpot` DIG_* (kódy 17–24), čím hlouběji, tím vyšší požadovaná efektivita, víc kostí a jantaru.
- Každý hotový kus AFK kopání je **TIK**: suroviny podle `catchTable` + hod na nález (5 % × bonusy). Vzácnost
  60/25/10/4/1 (Běžný → Legendární), štěstí zvedá vzácnější. Nálezy čekají ve slotech (3, strom +2, Žebra +1, bedny u Sarie +3 za 150/400/900 Střepů, max 9);
  když je plno, kope se dál, ale nálezy nepadají. Během pobytu v hrobce běží TIKy průběžně (`digTicker`).
- **40 nálezů** (`Artifact`), na každém nalezišti jeden od každé vzácnosti, 6 kategorií: zkameněliny, kosti, mince
  a pečeti, destičky a svitky, pohřební výbava, **kostra Prastarého** (7 legendárních kusů, naleziště 2–8).
  Ikony 24 × 24 v objemovém stylu (`tools/skillart/dig_finds.py` → `DigArt.kt`).
- **Kvalita** podle neporušenosti: ≥ 85 dokonalý (bonus ×1,5), ≥ 50 dobrý (×1), jinak poškozený (×0,5).
  Lepší kus nahradí horší, stejný/horší duplikát se rozloží na Střepy. Poškozený Saria slepí na „dobrý“ za Střepy.
- **Bonusy** (`ArtBonus`) se počítají v `SkillState` (pole `finds`): XP / efektivita / dvojitý kus / AFK hodiny
  konkrétních povolání, XP všech dovedností, efektivita a AFK všech sběrných povolání, kořist z Makromonů, šance
  chycení, šance na nález, štěstí, tolerance štětce, místo pro nález. **Sady** (`ArtifactSet`) dávají bonus navíc.

### Aktivní vykopávka (`ExcavationActivity`, `ExcavationView`, logika `Excavation`)
- Scéna „Sonda za soumraku“ (`tools/mapgen/gen_excavation.py`): soumrak, siluety skal a Prastarého, sonda ve 3/4
  se stratigrafií zadní stěny, prkna, žebřík, lampa, pracoviště s rohoží, měřítkem, sítem.
- Hlína jako kvádry (4 px na vrstvu) se 4 materiály a řezem vrstvami; nástroje se vybírají klepnutím na rohož.
- **Lopatka**: sebere vrstvu; nad nálezem prosvitnou tečky – poslední vrstvu lopatkou = prasklina (−15).
- **Štětec**: tah prstem, pásmo tempa podle vzácnosti a štětce; rychle = škrábance, pomalu = obrušování;
  vítr občas zanese vyčištěná políčka.
- **Vyzvednutí**: drž prst na nálezu, tahem do strany vyvažuj kymácení; mimo pásmo poškození.
- Odhalení: záře a paprsky v barvě vzácnosti, kvalita hvězdami, bonus, výsledek pro Sbírku, XP, případná stopa.

### Prospektorování
- Po 3 vykopaných nálezech na nalezišti se v hlíně najde stopa k dalšímu. Na mapě se ukáže přerušovaný kruh
  s otazníkem; hledání stojí Střepy a hraje se „teplo / zima“ (`ProspectView`, 6 pokusů + strom).

### Strom (73 bodů)
Ostrá lopatka, Obsidiánová hrana, Bohatá vrstva, Dlouhá výprava, Čich na nález, Šťastná vrstva, Prospektor,
Jemná ruka, Trpělivost (+sloty), Oko pod písek (obrys nálezu), Mistr archeolog + řada XP.

### Otevřené
- Vzkříšení Prastarého po složení celé kostry – mechanika je připravená (sada COLOSSUS, lebka v hrobce), chybí
  obrázek nového Makromona (č. 046) ve stylu ostatních.
