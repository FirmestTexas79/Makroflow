# 0130 – Vlastní přechodová scéna pro každou lokaci

## Kontext
Pixelové přechody (0042) měly jen čtyři scény z regionu 1 (brána, tráva, listí, mlha) a ostatní lokace je
sdílely – Ozvěna bránu, sad listí, pláň, kaňon, jezero, hrobka i bažina mlhu. Interiéry, Hlubina a Věž Řádu Váhy
přecházely obyčejným ztmavením.

## Rozhodnutí
- Každá lokace má vlastní scénu (`transition/`): společný základ `PhasedScene` (zavření do `inEnd`, výměna mapy,
  otevírání od `outStart`), scény po regionech v `Region2Transitions.kt`, `InteriorTransitions.kt`, `Region3Transitions.kt`.
- Region 1: Nebeský průsmyk – oblaka ve stoupavém proudu s modlitebními praporky; Zapomenutý háj – úponky a mech
  od krajů, pak kruh lemovaný listím se zlatými spórami.
- Region 2: Ozvěna – zvon a kamenné kruhy ozvěny; Popelavá pláň – popelová vichřice s řeřavými jiskrami, popel sedne;
  Ztichlý sad – vánice jabloňových květů s kvetoucí větví; Ozvěnový kaňon – pískovcové stěny se zubatými vrstvami
  a stínem gryfa; Mlžné jezero – stoupající hladina s leknínem, rybami a mlhou; Písečná hrobka – proudy písku
  a duna, která se propadne trychtýřem; Bludná bažina – kalná voda s okřehkem, orobincem a bludičkami, otevírá se
  praskajícími bublinami.
- Interiéry: Stará kovárna – rozlitý roztavený kov, který chladne do krusty a drolí se; Aréna – rozvinuté praporce
  s hvězdou a zkříženými meči; věž Charmirry – růžovo-tyrkysový lektvarový dým rozvinutý po spirále; Věž Řádu Váhy
  (všechna patra) – mosazná měřítka s ryskami a čísly, uprostřed váhy.
- Hlubina: Stanice 8 – pancéřová vrata s výstražnými pruhy a majákem; Pozorovatelna – tma a kužel světlometu;
  Signální útes – zapnutí staré obrazovky, šum a vlna signálu; Kořenový most – proplétající se kořeny;
  Tábor na svahu – plachta stanu; Svah bezejmenných – padající jmenovky v dešti; Chrám Lumenců – vitráž, která
  se rozbije; Les pod korunou – noc s papírovými lucernami; Práh – inkoustová tma a štěrbina světla;
  Kmen – řez letokruhy, který se rozštípne; Střed kořenů – tepající žíly a světelná vlna.
- Aktivita se ptá `LocationTransitions.hasScene` místo ručního seznamu. Test hlídá u všech scén a tří poměrů
  obrazovky: na začátku vidět mapu, v `coveredAt` i `openAt` celé zakryto, na konci celé volné, scény navzájem různé.
