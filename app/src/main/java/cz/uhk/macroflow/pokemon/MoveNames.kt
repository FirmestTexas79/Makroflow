package cz.uhk.macroflow.pokemon

/**
 * České názvy útoků (docs/adr/0190). Klíč v [Moves] (anglické jméno) se dál ukládá do sady chyceného
 * Makromona a nemění se – hráč ale vidí jen tenhle název. Nejvýš [MAX] znaků, aby se vešel do řádku menu souboje.
 */
object MoveNames {
    const val MAX = 13

    private val CZ: Map<String, String> = mapOf(
        // NORMAL
        "TACKLE" to "Výpad", "SCRATCH" to "Škrábnutí", "QUICK ATTACK" to "Rychlý výpad", "FURY ATTACK" to "Zběsilý útok",
        "SPIRAL SPIN" to "Spirálový vír", "BITE" to "Kousnutí", "HEADBUTT" to "Hlavička", "SLASH" to "Sek",
        "CRUNCH" to "Rozdrcení", "HYPER FANG" to "Ostrý tesák", "SLAM" to "Plácnutí", "BODY SLAM" to "Pád tělem",
        "TAKE DOWN" to "Náraz", "HYPER VOICE" to "Hromový řev", "SNORE" to "Chrápání", "HEAVY SLAM" to "Těžký dopad",
        "EXTREME SPEED" to "Blesková rána", "DOUBLE-EDGE" to "Vše nebo nic", "GIGA IMPACT" to "Drtivý úder",
        "GROWL" to "Zavrčení", "TAIL WHIP" to "Vrtění ocasem", "LEER" to "Zlý pohled", "HARDEN" to "Zatuhnutí",
        "SMOKESCREEN" to "Dýmová clona", "LULLABY" to "Ukolébavka", "WISE WORDS" to "Moudrá slova",
        "SWORDS DANCE" to "Bojový tanec", "SLACK OFF" to "Flákání",
        // FIRE
        "WAX SHELL" to "Voskový štít", "EMBER" to "Jiskra", "FLAME WHEEL" to "Ohnivé kolo", "FIRE FANG" to "Žhavý tesák",
        "LAVA PLUME" to "Lávová vlna", "FLAMETHROWER" to "Plamenomet", "HEAT WAVE" to "Vlna žáru",
        "WILDFIRE MANE" to "Ohnivá hříva", "FIRE BLAST" to "Ohnivý výbuch", "FLARE BLITZ" to "Ohnivý nálet",
        "ERUPTION" to "Erupce", "WILL-O-WISP" to "Bludička",
        // WATER
        "REGENERATE" to "Regenerace", "WATER GUN" to "Vodotrysk", "AQUA JET" to "Vodní šíp", "WATER PULSE" to "Vodní puls",
        "BUBBLE BEAM" to "Bublinomet", "WATERFALL" to "Vodopád", "AQUA TAIL" to "Vodní ocas", "SURF" to "Příboj",
        "HYDRO PUMP" to "Vodní dělo", "ORIGIN PULSE" to "Pravlna", "HYDRO CANNON" to "Záplava", "AQUA RING" to "Vodní kruh",
        // GRASS
        "VINE WHIP" to "Šlahoun", "MEGA DRAIN" to "Vysátí", "RAZOR LEAF" to "Břitký list", "MAGICAL LEAF" to "Kouzelný list",
        "GIGA DRAIN" to "Hluboké sání", "SEED BOMB" to "Semenná bomba", "LEAF BLADE" to "Listová čepel",
        "ENERGY BALL" to "Zelená koule", "PETAL DANCE" to "Tanec okvětí", "SOLAR BEAM" to "Slunopal",
        "WOOD HAMMER" to "Kmenový úder", "SLEEP POWDER" to "Uspávací pyl", "STUN SPORE" to "Ochromný pyl",
        "SYNTHESIS" to "Fotosyntéza", "GROWTH" to "Růst",
        // ELECTRIC
        "THUNDER SHOCK" to "Elektrošok", "SPARK" to "Jiskření", "SHOCK WAVE" to "Šoková vlna", "DISCHARGE" to "Výboj",
        "THUNDERBOLT" to "Blesk", "THUNDER" to "Hrom", "THUNDERSTORM" to "Bouře", "THUNDER WAVE" to "Paralyzér",
        "STATIC FEATHERS" to "Statické peří",
        // ICE
        "POWDER SNOW" to "Prašan", "ICE SHARD" to "Ledový střep", "ICY WIND" to "Mrazivý vítr", "ICE FANG" to "Ledový tesák",
        "AURORA BEAM" to "Polární záře", "FREEZE-DRY" to "Vymrazení", "ICICLE CRASH" to "Rampouchy",
        "ICE BEAM" to "Ledový proud", "BLIZZARD" to "Vánice",
        // FIGHTING
        "ROCK SMASH" to "Rozbití skály", "MACH PUNCH" to "Rychlá rána", "POWER-UP PUNCH" to "Nabíjecí rána",
        "LOW KICK" to "Podkopnutí", "BRICK BREAK" to "Karate sek", "DRAIN PUNCH" to "Sací rána", "SKY UPPERCUT" to "Hák do nebe",
        "CROSS CHOP" to "Křížový sek", "CLOSE COMBAT" to "Boj zblízka", "FOCUS BLAST" to "Rána vůle", "BULK UP" to "Objemovka",
        "DEADLIFT" to "Mrtvý tah", "PROTEIN SHAKE" to "Proteinák",
        // POISON
        "POISON STING" to "Žihadlo", "ACID" to "Kyselina", "ACID SPRAY" to "Kyselý sprej", "POISON FANG" to "Jedový tesák",
        "SLUDGE" to "Sliz", "TOXIC AURA" to "Toxická aura", "POISON JAB" to "Jedový bodec", "SLUDGE BOMB" to "Slizová bomba",
        "BELCH" to "Říhnutí", "GUNK SHOT" to "Hnusomet", "TOXIC" to "Toxin", "POISON GAS" to "Jedový plyn",
        // GROUND
        "SAND ATTACK" to "Písek do očí", "MUD-SLAP" to "Bahenní facka", "STONE TOSS" to "Hod kamenem", "CRYSTAL SHARD" to "Úlomek",
        "MUD SHOT" to "Bahnomet", "BULLDOZE" to "Dupot", "SHELL SLAM" to "Úder krunýřem", "CRYSTAL ROLL" to "Kutálení",
        "ROCK SLIDE" to "Sesuv skal", "DIG" to "Podkop", "CRYSTAL BASH" to "Ráz krystalu", "EARTH POWER" to "Síla země",
        "EARTHQUAKE" to "Zemětřesení", "STONE EDGE" to "Skalní ostří", "GEM STORM" to "Smršť klenotů",
        "BOULDER GUARD" to "Skalní štít", "STONE FORTRESS" to "Pevnost",
        // FLYING
        "PECK" to "Klovnutí", "GUST" to "Poryv", "WING ATTACK" to "Úder křídlem", "AERIAL ACE" to "Střemhlav",
        "AIR SLASH" to "Vzdušný sek", "DRILL PECK" to "Vrtací zobák", "STORM DIVE" to "Pád z bouře", "HURRICANE" to "Hurikán",
        "BRAVE BIRD" to "Odvážný pták", "ROOST" to "Hřadování", "TAILWIND" to "Vítr v zádech",
        // PSYCHIC
        "CONFUSION" to "Zmatení", "PSYBEAM" to "Psychopaprsek", "ZEN HEADBUTT" to "Zen hlavička", "PSYCHIC" to "Telekineze",
        "MIND SPIRAL" to "Spirála mysli", "MASTER PLAN" to "Velký plán", "HYPNOSIS" to "Hypnóza", "AGILITY" to "Hbitost",
        "MEDITATE" to "Meditace", "STRATEGIC PLAY" to "Taktika", "REST" to "Odpočinek",
        // GHOST
        "LICK" to "Olíznutí", "ASTONISH" to "Úlek", "SHADOW SNEAK" to "Plížící stín", "NIGHT SHADE" to "Noční stín",
        "HEX" to "Kletba", "SHADOW PUNCH" to "Stínová rána", "SHADOW CLAW" to "Stínový dráp", "SHADOW BALL" to "Stínová koule",
        "DARK PULSE" to "Temný puls", "SOUL DRAIN" to "Vysátí duše", "PHANTOM FORCE" to "Přízrak",
        "SPECTRAL TIDE" to "Příliv duchů", "BLUE INFERNO" to "Modré peklo", "POLTERGEIST" to "Poltergeist",
        "CONFUSE RAY" to "Bludné světlo", "SPITE" to "Zášť", "PAIN SPLIT" to "Dělba bolesti", "MEMENTO" to "Poslední vůle",
        // DRAGON
        "TWISTER" to "Smršť", "DRAGONBREATH" to "Dračí dech", "DRAGON CLAW" to "Dračí dráp", "DRAGON PULSE" to "Dračí puls",
        "DRAGON RUSH" to "Dračí nápor", "OUTRAGE" to "Zuřivost", "DRACO METEOR" to "Dračí meteor", "DRAGON DANCE" to "Dračí tanec",
        // FAIRY
        "FAIRY WIND" to "Vílí vánek", "DISARMING VOICE" to "Sladký hlas", "MAGIC CARD" to "Kouzlo karty",
        "DRAINING KISS" to "Polibek síly", "DAZZL.GLEAM" to "Oslnivá záře", "PLAY ROUGH" to "Divoká hra",
        "MOONBLAST" to "Měsíční ráz", "CRYSTAL WINGS" to "Třpytokřídla", "CHARM" to "Šarm", "BABY-DOLL" to "Psí oči",
        "SWEET KISS" to "Pusinka", "MOONLIGHT" to "Měsíční svit",
        // BUG
        "STRING SHOT" to "Pavučina",
        // útoky bossů Vzpomínek (raid/Raid.kt)
        "BARREL CRASH" to "Sudová lavina", "SEALING SPEAR" to "Pečetní kopí"
    )

    /** Český název útoku; neznámý klíč (starší uložená data) se ukáže tak, jak je. */
    fun cz(key: String): String = CZ[key] ?: key

    /** Všechny klíče s překladem (pro testy). */
    val keys: Set<String> get() = CZ.keys
}
