package cz.uhk.macroflow.pokemon.story

import cz.uhk.macroflow.pokemon.story.Finale.End

/**
 * Epilog ve světě (docs/adr/0132): po dohraném konci (Finale.End) postavy reagují a svět se změní.
 *  I   KOPÍ – svět je v bezpečí a zapomněl tě: všichni tě zdraví jako cizince, na tabuli Věže svítí 214.
 *  II  DEN KVETENÍ – světlo vyteklo nahoru: Věž stojí ve vodě, Ozvěnou teče řeka, hodiny se rozběhly, kvete.
 *  III POSLEDNÍ PŘÁNÍ – Makromoni si vzpomněli, že byli Lumenci: mají zpátky jména, adresy, písně a rodiny.
 *  IV  PROBUZENÍ – kruh je přerušený: Řád nemá koho volat, hodiny ukazují skutečný čas, všichni se jen vyspali.
 * Postava při prvním setkání po konci řekne [first]; potom se střídají [first] a [later] po dnech.
 */
object Epilogue {
    class Lines(val first: String, val later: String)

    private fun l(first: String, later: String) = Lines(first, later)

    /** Klíč postavy → repliky po jednotlivých koncích. Postavy z Ozvěny mají klíč podle uzlu (OzvenaCity). */
    private val NPC: Map<String, Map<End, Lines>> = mapOf(
        "gudwin" to mapOf(
            End.SPEAR to l("🧙 Gudwin: „Vítej v Městě, poutníku! Jsi tu nový, že? Já jsem Gudwin. A ty se jmenuješ…?“\n\n" +
                "Chvíli čeká. Pak se usměje, jako by se omlouval. „Nevadí. Jména přijdou. Vždycky přijdou.“",
                "🧙 Gudwin: „Zvláštní. Mám pocit, že jsem tě už někdy vítal. Asi stárnu.“"),
            End.BLOOM to l("🧙 Gudwin stojí po kotníky v potůčku, který včera ještě nebyl. „Slyšíš to? Kašna na náměstí přetéká. " +
                "Voda teče z Hlubiny až sem nahoru. Prý to Řád zakázal. Voda o tom zřejmě neví.“",
                "🧙 Gudwin: „Na louce vykvetly květiny, které tu nikdo nikdy neviděl. Spirra z nich má radost. Já taky.“"),
            End.WISH to l("🧙 Gudwin dlouho mlčí. Pak si sundá klobouk.\n\n„Byl jsem průvodce. Když se Lumenci báli jít dolů, vodil jsem je " +
                "za ruku. Celou dobu jsem to věděl, jen jsem nevěděl, že to vím. Proto jsem pořád vítal poutníky.“",
                "🧙 Gudwin: „Lumenci se nebojí. Poprvé za… nevím kolik okruhů. Díky, že jsi tu větu dořekl.“"),
            End.SECRET to l("🧙 Gudwin: „Vyspal ses.“ Neptá se, ví to. „Tolikrát jsem ti to říkal. V každém kruhu jinak. " +
                "A ty jsi pokaždé šel ke kopí.“\n\nObjme tě. „Vítej doma. Tentokrát doopravdy.“",
                "🧙 Gudwin: „Žádné číslo, žádná tabule. Jen ty, Spirra a postel. Takhle to mělo být od začátku.“")
        ),
        "pekarna" to mapOf(
            End.SPEAR to l("🥖 Pekař Brann: „Dobré ráno, dobré ráno! Čerstvý chléb, jako každé ráno! Vy jste tu poprvé? Tak to máte první rohlík zadarmo.“",
                "🥖 Pekař Brann: „Dobré ráno! Někoho mi připomínáte. Nevím koho.“"),
            End.BLOOM to l("🥖 Brann stojí před pekárnou a kouká na řeku, která teče přes náměstí. „Dnešní ráno je jiné než včerejší,“ řekne pomalu. " +
                "„Já to vím jistě. Včera jsem pekl chleba. Dneska jsem upekl koláč. Poprvé.“",
                "🥖 Pekař Brann: „Zkoušel jsem nový recept. Spálil jsem ho. Je to nejlepší den mého života.“"),
            End.WISH to l("🥖 Brann drží chleba a pláče. „Pekl jsem ho pro svoje děti. Tři. Nejmladší se jmenovala Bětka. " +
                "Každé ráno jsem jim pekl tentýž chleba, protože si to moje ruce pamatovaly, i když já ne.“",
                "🥖 Pekař Brann: „Dneska peču pro všechny. Lumenci si přijdou pro chleba, jako kdysi. Tak ať je ho dost.“"),
            End.SECRET to l("🥖 Pekař Brann zívne. „Představ si, zaspal jsem. Poprvé, co si pamatuju. A víš co? Chleba je stejně dobrý.“",
                "🥖 Pekař Brann: „Dobré… dopoledne! Vstávám teď až v osm. Svět se nezbořil.“")
        ),
        "venka" to mapOf(
            End.SPEAR to l("🦉 Vessa listuje Pamětní knihou. „Tohle je tvoje písmo? Zvláštní. Je tu zapsaná spousta jmen, ale tvoje mezi nimi není.“",
                "🦉 Vessa: „Chceš se zapsat do knihy? … Zase ses rozmyslel. Někteří lidé nechtějí, abychom si je pamatovali.“"),
            End.BLOOM to l("🦉 Vessa suší stránky knihy na šňůře. „Voda je dostala, ale jména zůstala. Inkoust Lumenců se nerozpíjí. Prý.“",
                "🦉 Vessa: „Zapisuju nová jména. Za poslední dny přibylo víc jmen než za celé roky předtím. Lidi se rodí, nebo si vzpomínají?“"),
            End.WISH to l("🦉 Vessa ti podá Pamětní knihu. Je plná. Na každé stránce jméno a pod ním vlastní rukou připsané: „Pamatuju si.“\n\n" +
                "„Nemusím už psát za ně,“ řekne. „Píšou sami.“",
                "🦉 Vessa: „Ve dveřích bez jmen jsou teď jména. Lio je roznáší celý den.“"),
            End.SECRET to l("🦉 Vessa zavře Pamětní knihu. „Poslední stránka je prázdná. Myslím, že tam už nikdo nemusí přibýt.“",
                "🦉 Vessa: „Spal jsi dobře? Vypadáš jako někdo, kdo spal dobře.“")
        ),
        "oswin" to mapOf(
            End.SPEAR to l("🕰️ Hodinář Oswin: „Šest dvanáct. Pořád šest dvanáct. Ale dneska mám pocit, že se něco stalo… na druhé straně ciferníku.“",
                "🕰️ Hodinář Oswin: „Někdo drží čas v rovnováze. Neptej se mě kdo. Hodiny to vědí a mlčí.“"),
            End.BLOOM to l("🕰️ Oswin drží hodinky u ucha a usmívá se. „Tikají. Všechny najednou. Ráno se rozběhly a já se bál, co naměří. " +
                "Naměřily dopoledne. Jen obyčejné dopoledne.“",
                "🕰️ Hodinář Oswin: „Čas plyne. Mám radost jako malý kluk. Nic jiného to nedělá, jen plyne.“"),
            End.WISH to l("🕰️ Oswin: „Teď už vím, co se stalo v šest dvanáct. To byla chvíle, kdy jsme si to přáli. Ať nás nikdo nenajde.“ " +
                "Natáhne hodiny. „A teď si přejeme něco jiného.“",
                "🕰️ Hodinář Oswin: „Ručičky běží. A já si pamatuju, kdo mě to řemeslo naučil. Můj táta.“"),
            End.SECRET to l("🕰️ Hodinář Oswin ukáže na stěnu plnou hodin: všechny ukazují přesně tolik, kolik je teď. „Natáhl jsem je. " +
                "Ukazují tvůj čas. Ten jediný, který je opravdu.“",
                "🕰️ Hodinář Oswin: „Žádné šest dvanáct. Jen teď. Teď je dobrý čas.“")
        ),
        "lio" to mapOf(
            End.SPEAR to l("✉️ Pošťák Lio: „Dopis bez adresy. Na obálce jen číslo – 214. Nevíte, kdo to je? Já taky ne.“",
                "✉️ Pošťák Lio: „Dopisy bez adresy nosím pořád. Zvykl jsem si. Jsou nejlehčí.“"),
            End.BLOOM to l("✉️ Lio vylovil z řeky brašnu. „Dopisy plavou po hladině jako lekníny. Pár jich doplavalo samo až ke dveřím. Možná to takhle mělo být vždycky.“",
                "✉️ Pošťák Lio: „Dneska jsem doručil dopis po vodě. Na loďce z papíru. Došel.“"),
            End.WISH to l("✉️ Lio drží hromádku obálek a třesou se mu křídla. „Mají adresy! Všechny. Ulice, čísla domů, jména. " +
                "Celé ty roky jsem nosil dopisy lidem, kteří si zapomněli, kde bydlí.“",
                "✉️ Pošťák Lio: „Konečně vím, ke kterým dveřím co patří. Mám tolik práce, že nestíhám mávat.“"),
            End.SECRET to l("✉️ Pošťák Lio: „Tenhle je pro tebe. Bez adresy, bez čísla.“ Obálka je prázdná. „Prázdný dopis je dobrá zpráva,“ řekne. " +
                "„Nikdo po tobě nic nechce.“",
                "✉️ Pošťák Lio: „Dneska nic. A to je dobře.“")
        ),
        "sabeth" to mapOf(
            End.SPEAR to l("🎶 Sabeth zpívá melodii, kterou nikdo nezná. „Dneska zní smutněji. Jako by se v ní někdo ztratil.“",
                "🎶 Sabeth: „Ta písnička má o jednoho posluchače míň. Nebo víc? Nevím.“"),
            End.BLOOM to l("🎶 Sabeth zpívá u řeky a voda jí odpovídá šuměním. „Slyšíš? Konečně má ta písnička doprovod.“",
                "🎶 Sabeth: „Zpívám jarní. Nevěděla jsem, že nějakou jarní umím.“"),
            End.WISH to l("🎶 Sabeth zpívá – a tentokrát se slovy:\n\n„Lumen, lumen, svíčko v okně, kdo tě zhasne, ten tě nenajde…“\n\n" +
                "Zarazí se. „Ukolébavka. Zpívala jsem ji synovi.“",
                "🎶 Sabeth: „Slova jsem si nevymyslela. Byla tu dřív než já. Teď už vím proč.“"),
            End.SECRET to l("🎶 Sabeth si broukne a pak zívne uprostřed tónu. „Promiň. Asi je čas jít spát. Dobrou noc, ať je kolik je hodin.“",
                "🎶 Sabeth: „Nejhezčí písnička je ta, u které se usíná.“")
        ),
        "lida" to mapOf(
            End.SPEAR to l("🍎 Babička Nelle: „Jablíčko, mladíku? Ještě jsem vás tu neviděla. Vezměte si dvě, vypadáte unaveně.“",
                "🍎 Babička Nelle: „Popel padá pomaleji. Někdo ho asi drží.“"),
            End.BLOOM to l("🍎 Babička Nelle: „Jabloně v sadu kvetou podruhé za rok! Fenn tam tancuje. Dlouho jsem ho neviděla tancovat.“",
                "🍎 Babička Nelle: „Popel? Konečně je to opravdu jen pyl.“"),
            End.WISH to l("🍎 Babička Nelle: „Vnučku… ne, promiň. Vypadáš jako můj vnuk. Měl taky takové oči. Jmenoval se Tadeáš.“ " +
                "Pohladí tě po ruce. „Teď už si ho pamatuju.“",
                "🍎 Babička Nelle: „Vzpomínám si na zahradu za domem. Byla tam stejná jablka jako ve Ztichlém sadu. Možná to byla ta samá.“"),
            End.SECRET to l("🍎 Babička Nelle: „Ty jsi ten, co se vyspal? Celé město o tom mluví. To je teda zpráva.“",
                "🍎 Babička Nelle: „Jablko na dobrou noc. Na tohle se nezapomíná.“")
        ),
        "jarda" to mapOf(
            End.SPEAR to l("🧹 Metař Jarro: „Metu každé ráno. Dneska bylo méně popela. Nevím proč. Neptám se.“",
                "🧹 Metař Jarro: „Ten, kdo drží kopí, prý nemůže spát. Chudák.“"),
            End.BLOOM to l("🧹 Metař Jarro opírá koště o zeď. „Řeka odnesla všechen popel. Nemám co mést. Asi si najdu koníčka.“",
                "🧹 Metař Jarro: „Zkusil jsem zalévat. Je to jako mést, jen to roste.“"),
            End.WISH to l("🧹 Metař Jarro: „Nebyl jsem metař. Byl jsem učitel. Učil jsem děti psát.“ Zvedne koště jako pero. „Ty prázdné domy byly naše domy.“",
                "🧹 Metař Jarro: „Metu dál. Ale teď vím, čí jsou ty ulice.“"),
            End.SECRET to l("🧹 Metař Jarro: „Dneska jsem nemetl vůbec. Spal jsem. A víš co? Ulice to přežila.“",
                "🧹 Metař Jarro: „Odpočinek je taky práce. Někdo to říkal. Asi Hunfrey.“")
        ),
        "korinek" to mapOf(
            End.SPEAR to l("📰 Starý Tobben: „Ozvěnský posel: Svět v bezpečí! Kdo ho zachránil? Redakce neuvádí. Zvláštní, že?“",
                "📰 Starý Tobben: „V novinách je díra po jménu. Přesně tvaru jména. Prázdná.“"),
            End.BLOOM to l("📰 Starý Tobben: „Mimořádné vydání! Věž Řádu Váhy po okna ve vodě, Sept s deštníkem na střeše. Fotka je rozmazaná. Smál se fotograf.“",
                "📰 Starý Tobben: „Počasí: jaro. Ztráty: žádné. Tentokrát to sedí.“"),
            End.WISH to l("📰 Starý Tobben: „Tohle nejsou noviny z dneška. Je to výtisk z doby předtím. Z doby, kdy jsme měli tváře.“ " +
                "Ukáže na fotografii v novinách. „Tohle jsem já. A tohle moje žena.“",
                "📰 Starý Tobben: „Čtu staré zprávy jako dopisy od sebe samého.“"),
            End.SECRET to l("📰 Starý Tobben: „Ozvěnský posel: Řád Váhy uzavírá spis 213. Odůvodnění: subjekt šel spát.“ Odfrkne si smíchy. „Nejlepší titulek, co jsem kdy četl.“",
                "📰 Starý Tobben: „Dneska bez novin. Redakce spí.“")
        ),
        "corra" to mapOf(
            End.SPEAR to l("🧺 Pradlena Corra: „Prádlo voní míň popelem. Kdo to zařídil, ať mi dá vědět, upeču mu koláč.“",
                "🧺 Pradlena Corra: „Malé košilky pořád peru. Někdo si pro ně jednou přijde.“"),
            End.BLOOM to l("🧺 Corra pere v řece místo v kašně. „Voda z Hlubiny je teplá. Prádlo z ní voní jako louka.“",
                "🧺 Pradlena Corra: „Prádlo schne za hodinu. Je jaro.“"),
            End.WISH to l("🧺 Corra skládá malé košilky. „Ty byly pro moje děti. Dvojčata.“ Chvíli mlčí. „Pamatuju si jejich smích. To stačí.“",
                "🧺 Pradlena Corra: „Košilky dám dětem z města. Ať je nosí někdo, kdo se směje.“"),
            End.SECRET to l("🧺 Pradlena Corra: „Dneska nepere nikdo. Celé město si přispalo. Nechápu to, ale líbí se mi to.“",
                "🧺 Pradlena Corra: „Čisté povlečení a dlouhý spánek. Na tom se dá postavit svět.“")
        ),
        "pell" to mapOf(
            End.SPEAR to l("🐟 Pell: „Hraješ s námi? Jak se jmenuješ? … Tak tě budeme říkat Pan Nikdo!“",
                "🐟 Pell: „Pan Nikdo vyhrál schovávanou. Nikdo ho nenašel.“"),
            End.BLOOM to l("🐟 Pell skáče do řeky přímo z kašny. „Kašna má konečně kam téct! Plaveme až k pekárně!“",
                "🐟 Pell: „V řece jsou ryby, co tu nikdy nebyly. Chytáme je a pouštíme.“"),
            End.WISH to l("🐟 Pell: „Vzpomněl jsem si na mámu! Jmenuje se Ilka a peče perníky.“ Rozběhne se. „Jdu ji najít!“",
                "🐟 Pell: „Máma je doma. Bydlí u kašny. Celou dobu tam bydlela.“"),
            End.SECRET to l("🐟 Pell zívá. „Pip už spí. Já taky půjdu. Dneska se nehraje, dneska se spí.“",
                "🐟 Pell: „Zítra si hrajeme. Zítra je skutečně zítra.“")
        )
    ) + mapOf(
        "pip" to mapOf(
            End.SPEAR to l("🐟 Pip: „Ty jsi tu nový? Já jsem Pip! Tohle je Pell. Je mladší. O minutu.“", "🐟 Pip: „Myslím, že jsem tě znal. Ve snu.“"),
            End.BLOOM to l("🐟 Pip: „Kašna přetekla a z ní vyteklo jaro. Viděl jsem to na vlastní oči!“", "🐟 Pip: „Pustili jsme lodičku po řece. Dojela až do sadu.“"),
            End.WISH to l("🐟 Pip: „Máma říkala, že jsme si vždycky přáli zůstat spolu. Tak jsme zůstali.“", "🐟 Pip: „Já si pamatuju tátu! Pískal na stéblo.“"),
            End.SECRET to l("🐟 Pip spí opřený o kašnu. Usmívá se.", "🐟 Pip si mumlá ze spaní: „…ještě pět minut…“")
        ),
        "sept" to mapOf(
            End.SPEAR to l("📋 Sept: „Vítejte ve Věži Řádu Váhy. Číslo? … Omlouvám se. Jak že se jmenujete? Mám tu složku, ale je… prázdná.“",
                "📋 Sept: „Na tabuli svítí 214. Já vím, že tam bývalo jiné číslo. Nemůžu si vzpomenout jaké.“"),
            End.BLOOM to l("📋 Sept stojí ve dveřích s deštníkem a voda mu sahá po pás. „Kalibrace odložena z důvodu… jara.“ Dlouho mlčí. " +
                "„Tohle formulář nemá.“",
                "📋 Sept: „Spisy plavou po chodbách. Některé jsem už nechal plavat. Je to zvláštně osvobozující.“"),
            End.WISH to l("📋 Sept drží formulář a ruce se mu třesou. „Subjekt 41: Asko, strážce lucerny. Subjekt 7: Nelle, babička. Subjekt 3:…“ " +
                "Odloží pero. „Celou dobu jsme je evidovali čísly. Měli jména.“",
                "📋 Sept: „Přepisuju kartotéku. Čísla škrtám, jména píšu. Bude to trvat roky. Rád.“"),
            End.SECRET to l("📋 Sept zavře složku 213. Na obálku napíše UZAVŘENO a pod to rukou: „Subjekt šel spát.“\n\n" +
                "„Nikdo další není na řadě,“ řekne. A poprvé to zní jako úleva.",
                "📋 Sept: „Automat už nevydává lístky. Zkoušel jsem ho opravit. Pak jsem si šel lehnout.“")
        ),
        "kesh" to mapOf(
            End.SPEAR to l("🏮 Kesh zapaluje lucerny. „Někdo dole drží kopí. Svítím mu. Nevím komu, ale svítím.“",
                "🏮 Kesh: „Lucerny hoří klidněji. Jako by se nebály.“"),
            End.BLOOM to l("🏮 Kesh stojí na útesu a lucerny mu zhasínají jedna po druhé – už nejsou potřeba. Kořeny pod útesem svítí samy, zelenozlatě.",
                "🏮 Kesh: „Nechávám je zhasnuté. Dole je světla dost.“"),
            End.WISH to l("🏮 Kesh ti podá lucernu. „Asko. Jmenuju se Asko. Byl jsem strážce lucerny výpravy sedm. Svítil jsem těm, co šli dolů – " +
                "a zapomněl jsem, proč svítím.“\n\n„Teď už vím. Abychom se vrátili.“",
                "🏮 Asko: „Říkej mi Asko. Kesh bylo jméno z formuláře.“"),
            End.SECRET to l("🏮 Kesh: „Cesta zpátky svítí celá. Všechny lucerny. Šel jsi po ní domů, viděl jsem tě.“ Usměje se. „Dobře ses vyspal?“",
                "🏮 Kesh: „Svítím pro ty, co se vracejí. Teď už jich je víc než těch, co odcházejí.“")
        ),
        "charmirra" to mapOf(
            End.SPEAR to l("⚗️ Charmirra: „Elixír života… vařila jsem ho pro někoho. Recept si pamatuju, jen ne pro koho.“",
                "⚗️ Charmirra: „Kotel bublá klidněji. Asi něco ví.“"),
            End.BLOOM to l("⚗️ Charmirra: „Bažina se vyčistila! Bludičky jsou pryč, rostou tu lekníny. Věž se přestala naklánět. Teď je rovná a já nevím, jak v ní chodit.“",
                "⚗️ Charmirra: „Lektvar proti mlze konečně funguje. Protože není mlha.“"),
            End.WISH to l("⚗️ Charmirra: „Bludičky… to byla světla Lumenců, co nenašla cestu domů. Dneska v noci všechna odletěla. Nahoru.“ " +
                "Dívá se do kotle. „Moje jméno je Mirra. Bylinkářka.“",
                "⚗️ Mirra: „Charmirra mi říkej dál. Zvykla jsem si. Ale Mirra jsem byla dřív.“"),
            End.SECRET to l("⚗️ Charmirra: „Nejsilnější lektvar, co znám? Spánek. Neumím ho uvařit. Ty sis ho našel sám.“",
                "⚗️ Charmirra: „Kotel vaří i v noci. Já už ne.“")
        ),
        "magmor" to mapOf(
            End.SPEAR to l("🔨 Magmor: „Ukoval jsem kopí… ne, nekoval. Ale mám pocit, že někdo drží něco, co by moje výheň nikdy neunesla.“",
                "🔨 Magmor: „Žhavé uhlíky praskají. Někomu dole je zima.“"),
            End.BLOOM to l("🔨 Magmor: „Láva v Dolech vychladla a místo ní tečou prameny. Výheň hoří dál – teď s vůní dřeva místo popela.“",
                "🔨 Magmor: „Kovárna je plná ptáků. Hnízdí v komíně. Nechám je.“"),
            End.WISH to l("🔨 Magmor: „Byl jsem kovář i předtím. Kovali jsme Lumencům lucerny.“ Pohladí kovadlinu. „Tahle je moje. Byla vždycky moje.“",
                "🔨 Magmor: „Lucerny ukovám zase. Pro ty, co se vracejí.“"),
            End.SECRET to l("🔨 Magmor: „Výheň jsem nechal vyhasnout. Na jednu noc. Spal jsem jako kámen. Výheň mi odpustila.“",
                "🔨 Magmor: „Kovat se dá i zítra.“")
        ),
        "fenn" to mapOf(
            End.SPEAR to l("🌳 Zahradník Fenn: „Jabloně kvetou na počest někoho, kdo se obětoval. Nevím koho. Zasadil jsem mu strom.“",
                "🌳 Fenn: „Ten strom bez jmenovky roste nejrychleji.“"),
            End.BLOOM to l("🌳 Fenn tancuje mezi kvetoucími jabloněmi a hází okvětní lístky do vzduchu. „Druhé jaro v jednom roce! Studna přetekla a sad zpívá!“",
                "🌳 Fenn: „Zlatých jablek je letos plný koš. Vezmi si.“"),
            End.WISH to l("🌳 Fenn: „Zahradníci, co tu byli přede mnou… jejich jména ze studny – už je znám. Všechna. Byli to moji bratři.“",
                "🌳 Fenn: „Sad patří všem, co tu kdy sázeli. Každý strom má jméno.“"),
            End.SECRET to l("🌳 Fenn leží pod jabloní a spí. Na hrudi mu leží jablko. Netrháš ho.",
                "🌳 Fenn ze spaní: „…nech je dozrát…“")
        ),
        "saria" to mapOf(
            End.SPEAR to l("🏺 Saria: „Kostra Prastarého je pořád celá. Svět je v bezpečí a hrobka tichá. Někdo za to zaplatil. Zapisuju si to: neznámý dárce.“",
                "🏺 Saria: „Kopu dál. Někdy najdu věc, která patřila někomu, koho si nikdo nepamatuje.“"),
            End.BLOOM to l("🏺 Saria: „Do hrobky natekla voda a vyplavila nové nálezy! Mušle, korálky, dětské hračky. Lumenci tu žili. Ne jen umírali.“",
                "🏺 Saria: „Písek se mění v bahno. Archeologie v bahně je hrozná. Miluju to.“"),
            End.WISH to l("🏺 Saria si sedne vedle obří lebky. „Teď už vím, proč mě sem něco táhlo. Moje babička byla Lumenka. Kopu po vlastní rodině.“",
                "🏺 Saria: „Každý nález teď vracím tomu, komu patřil. Mám dlouhý seznam.“"),
            End.SECRET to l("🏺 Saria: „Dneska nekopu. Spala jsem dvanáct hodin. Prastarý taky – ale ten spí pořád.“",
                "🏺 Saria: „Hrobka počká. Hrobky jsou trpělivé.“")
        ),
        "merrin" to mapOf(
            End.SPEAR to l("🛶 Merrin: „Mlha je hustší. Někdo dole drží věci pohromadě a mlha je tady nahoře, aby to nikdo neviděl.“",
                "🛶 Merrin: „Do bažiny? Veslo je připravené.“"),
            End.BLOOM to l("🛶 Merrin: „Mlha zmizela. Poprvé vidím druhý břeh! Je tam… obyčejný les. A je krásný.“",
                "🛶 Merrin: „Vozím teď lidi na výlety. Za vyhlídku.“"),
            End.WISH to l("🛶 Merrin: „Tohle jezero bylo kdysi náměstí. Lumenci se tu scházeli. Vzpomínám si na lucerny na hladině.“",
                "🛶 Merrin: „Večer pouštím lucerny po vodě. Na památku.“"),
            End.SECRET to l("🛶 Merrin spí v loďce s veslem v náručí. Loďka se pomalu točí na místě.",
                "🛶 Merrin zívne: „Do bažiny? Pomalu. Nikam nespěcháme.“")
        )
    )

    /** Postavy, které ve hře mají epilog (klíče z mapy). */
    val SPEAKERS: Set<String> get() = NPC.keys

    fun lines(end: End, who: String): Lines? = NPC[who]?.get(end)

    /** Replika na den [dayOfYear]: první setkání vždy [Lines.first], dál se střídá s [Lines.later]. */
    fun line(end: End, who: String, firstTime: Boolean, dayOfYear: Int): String? {
        val l = lines(end, who) ?: return null
        return if (firstTime || dayOfYear % 2 == 0) l.first else l.later
    }

    // ── změny míst (prozkoumávání) ──
    private val PLACES: Map<String, Map<End, String>> = mapOf(
        "TOWER_LOBBY/cekarna" to mapOf(
            End.SPEAR to "🪑 Čekárna. Na tabuli svítí červeně SUBJEKT 214. Hodiny nad ní stojí na 6:12. Na židli leží zapomenutý lístek s číslem 213 – " +
                "a nikdo si pro něj nepřijde.",
            End.BLOOM to "🪑 Čekárna je po kotníky ve vodě. Tabule zhasla, po hladině plavou formuláře a mezi židlemi kvete leknín. " +
                "Hodiny nad tabulí tikají.",
            End.WISH to "🪑 Čekárna. Na tabuli místo čísla svítí jména – jedno po druhém, stovky jmen. Na konci řady tvoje.",
            End.SECRET to "🪑 Čekárna je prázdná. Automat vydal poslední lístek: 214. Je prázdný. Tabule je zhasnutá. Nikdo další už není na řadě."
        ),
        "OZVENA/kasna" to mapOf(
            End.SPEAR to "⛲ Kašna. Voda je čistá a popel do ní padá pomaleji. Na okraji někdo vyryl číslo 214 a pak ho zase zkusil vyškrábat.",
            End.BLOOM to "⛲ Kašna přetéká. Z ní teče řeka přes celé náměstí, mezi dlažbou raší tráva a na hladině plují okvětní lístky z Hlubiny.",
            End.WISH to "⛲ Kašna. Na dně se třpytí mince – každá s vyrytým jménem. Lumenci si sem kdysi házeli přání. Teď jsou splněná.",
            End.SECRET to "⛲ Kašna šumí tiše, jako by spala. Na okraji sedí Spirra a dívá se, jak voda odráží ranní nebe."
        ),
        "OZVENA/vyveska" to mapOf(
            End.SPEAR to "📜 Vývěska: „Hledá se: jméno. Majitel neznámý. Nálezce ať se ozve.“",
            End.BLOOM to "📜 Vývěska: „Neplavat v hlavní ulici. – Řád Váhy.“ Někdo pod to připsal: „Proč ne?“",
            End.WISH to "📜 Vývěska je pokrytá vzkazy: „Hledám maminku, jmenuje se Ilka.“ „Našel jsem tě, Ilko.“ „Asko, jsi doma?“ „Jsem.“",
            End.SECRET to "📜 Vývěska: „Řád Váhy oznamuje: kalibrace ukončena. Důvod: všichni se vyspali.“"
        )
    )

    fun place(end: End, biome: String, node: String): String? = PLACES["$biome/$node"]?.get(end)

    /** Krátké úvodní slovo po návratu z konce, když hráč poprvé otevře mapu. */
    fun welcome(end: End): String = when (end) {
        End.SPEAR -> "🌍 Svět je v bezpečí. Nikdo neví proč. Jen Spirra se na tebe dívá, jako by věděla všechno."
        End.BLOOM -> "🌸 Je jaro. Voda teče nahoru a svět kvete. Projdi se – všechno je trochu jinak."
        End.WISH -> "✨ Makromoni si vzpomněli. Zastav se za nimi – mají ti co říct."
        End.SECRET -> "🌙 Vyspal ses. Kruh je přerušený. Svět už po tobě nic nechce – jen ať se ti tu líbí."
    }
}
