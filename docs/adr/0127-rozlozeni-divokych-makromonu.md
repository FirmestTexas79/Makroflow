# 0127 – Rozložení divokých Makromonů po lokacích

## Kontext
Druhy se spawnovaly hlavně podle tří biomů (Louka, Hory, voda) a půlka přes `ALL_WILD` všude. Lokace aktu II
(pláň, kaňon, bažina, sad) přes `wildBiome` losovaly horské nebo luční druhy, Mlžné jezero a bažina celé typy
(TYPED_FLOORS). Podobné lokace tak měly stejné Makromony. Hlubina a bažina navíc neměly uzly setkání v seznamu,
takže klepnutí na „šust“ nic nespustilo.

## Rozhodnutí
- **Každá lokace se setkáními má vlastní sestavu** (`Species.spawns`), `SpawnManager.spawnBiome` ji použije; lokace
  bez sestavy (Nebeský průsmyk, Zapomenutý háj) dál berou z rodiče přes `wildBiome`. `wildBiome` zůstává pro questy.
- **Podobné lokace se nepřekrývají** (hlídá `SpawnLayoutTest`):
  - tráva a stromy – Louka (Spirra, Mycit, Florind, Charmirra, Gudwin; v noci Soulu) · Hvozd (Flori, Verdirra,
    Florindra; v noci Umbex) · Ztichlý sad (Lumivix, Psychirra; v noci Kendl, Soulex, Lumex)
  - voda – jezírka (Finlet, Aqulind, Serpfin, Aqulinox; v noci Phantil) · Mlžné jezero (Aqulin, Aquirra, Phantiax;
    v noci Phantius) · Bludná bažina (Mycit, Kendl mezi bludičkami, Mydrus; v noci Shadirra, Soulord)
  - skály – Hory (Mysnic, Johnsova, Ignaroc, Mysnor, Glacirra, Ignaroth) · Ozvěnový kaňon (Tynafi, Grifben,
    Tynafior) · Popelavá pláň (Ignar, Flamirra, Magmor)
  - podzemí – Mechová jeskyně (Lumivix mezi krystaly, Phantil v jezírku, Umbex – tma je tu pořád) · Starý důl
    (Mysnic, Soulu, Ignaroc u rudého krystalu) · Doly (Gemak, Krystalos, Magmor v hlubině)
- Druh žije nanejvýš ve třech lokacích, nápověda v Makrodexu říká kde. Noční druhy v podzemí a v bažině chodí i ve dne.
- **Mimo rozpis**: strážci krystalů (bez spawnu), Drakirra (souboj u Kořene, dál vzácně kdekoli), Hunfrey (Město),
  **Axlu** – v divočině není, `Spawn(MYTHIC, emptyList())` jen kvůli Makrodexu; získá se oživením (0128).
- Patra Věže a Hlubina zůstávají typová (TYPED_FLOORS), bez druhů bez divokého biomu.
- Uzly setkání se berou i z mapy aktuální lokace (`CaveMap.encounterNodes`) – bažina a Hlubina už souboje spouští.
