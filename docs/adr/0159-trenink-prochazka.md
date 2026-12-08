# 0159 – Tréninková část: procházka a opravy

Stav: přijato (prosinec 2026) · navazuje na 0156 (stejné zásady pro panely)

## Kontext
Samuel (8. 12. 2026): „Projdi celou cvičební část a najdi věci, co je potřeba upravit“ – po vzoru
oprav jídla (0156): panely, které se zavřou tahem, nevýrazný vzhled, nesedící čísla.

## Nálezy a rozhodnutí
1. **Panely s rozdělanou prací se zavíraly tahem dolů** – aktivní trénink (`WorkoutSessionSheet`, celá
   obrazovka, dlouhý scroll – stačilo táhnout nahoře a trénink i odpočet pauzy zmizely), zápis série
   (`LogSetSheet`, dlouhý formulář), úprava šablony (`TemplateEditorSheet`), „Jdu na trénink“
   (`QuickWorkoutSheet`). → Bez madla a bez tahu, zavírá se **křížkem** (u zápisu série a editoru nový).
   Výběrové panely (výběr tréninku, den v plánu, atlas, detail cviku) tah dál mají – nic se v nich neztratí.
2. **Tip „Makra se přizpůsobí každému dni“ lhal**: napevno +300 / +350 / +600 kcal a „vyšší bílkoviny“
   u PULL. Model ale bílkoviny podle typu dne nemění a hodina nohou dá u 78 kg asi +345 kcal, ne +600.
   → Čísla se počítají z modelu (`PlanTip`, váha z profilu): PUSH/PULL a NOHY/CELÉ TĚLO za hodinu,
   +0,5 l vody v tréninkový den, bílkoviny stejné, volno bez bonusu.
3. **Odhad 1RM na setiny** („106,67 kg“) předstíral přesnost (sám je ±10 kg) → zobrazuje se na půl kila.
