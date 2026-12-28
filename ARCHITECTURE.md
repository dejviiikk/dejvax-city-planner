# Architektura 0.4.2 BETA

## Better World Analysis

`Classifier` vytváří materiálové hypotézy. Kooperativní `ContextAnalyzer` používá
neměnné lokální důkazy a následné samostatné průchody pro úzké příjezdy,
opakované parkovací značení a geometrii komponent. `RegionAnalyzer` potlačuje
počet malých objektů bez mazání nasnímaných buněk a ručních oprav.

`SiteConstraints` odvozuje masku oplocení a známých uzavřených parcel v O(plocha).
Ruční `protectedLand` zůstává samostatné; odvozenou masku sdílejí síť, plánovač,
ověření náhledu i metriky kolizí. Vstupem je výhradně snapshot průzkumu.
Nové kategorie se přidávají na konec enumu, aby se neposunuly identifikátory v1–v3.

`RoadNetwork` bere jen dostatečně podložené vozovky, seskupuje konce stejné
komponenty prostorovými buckety a vyžaduje celou známou geometrii parcel.
`RecommendationQuality` provádí konzervativní prostorový předvýběr.
`CityOptimizer` hodnotí přínos pro síť, délku a náklady; nejvýše 24 kandidátům
ověří skutečný prostorový návrh, odstraní kolize, slabé výsledky i překryvy a
zveřejní nejvýše 5 tipů. Jednoduchá mapa zachovává limit 3. Zkratky vyžadují
změřenou délku po stávajícím grafu. Volný pozemek sám nevytváří návrh parkoviště.

Přesné prahy a limity jsou v [pravidlech analýzy](docs/better-world-analysis.md).

## Jednoduchá mapa a pokračování průzkumu

`TabletScreen` je jednoduchá varianta existujícího `PlannerScreen`. Klávesa M
i fyzický tablet otevírají tuto mapu. Ozubené kolo otevírá `TabletSettingsScreen`;
technické nástroje se zpřístupní až explicitním vstupem do pokročilého režimu.
Stejná textura, posun, zoom, model průzkumu a výpočetní řadiče slouží oběma
režimům. Výchozí režim nepřidává nový plánovací engine.

`scanAroundPlayer()` vytvoří hranice 512 × 512 bloků kolem hráče v aktuální
dimenzi, bez označování bodů. Výškový rozsah pokrývá dimenzi. Stávající časový
rozpočet skeneru a pracovní vlákna analýz zůstávají zachované.

`Survey.sampledCells()` počítá pouze skutečně dokončené sloupce podle uloženého
povrchu, včetně sloupců naplněných vzduchem. `visited` je počet zkontrolovaných
sloupců v aktuálním průchodu, včetně přeskočených nenačtených míst. UI zobrazuje
stav úlohy, zkontrolovanou oblast a pokrytí odděleně. Zrušení a načtení průzkumu
obnoví seznam chybějících chunků i pro dosud nenavštívené buňky.

`ScanJob.continueSurvey()` pokračuje nad stejným objektem `Survey`, vynechá
dokončené sloupce a znovu provede kontextovou a regionovou analýzu. Zachovává
identitu, data již nedostupných chunků, ruční opravy, ochrany a dopravní poznámky.
Klient každých 40 ticků kontroluje dostupnost chybějících chunků přes
`ChunkStatus.FULL, false` a při nově dostupných datech zahájí další průchod.
Kontrola se neprovádí za souběžné práce se soubory ani u aktivního či zrušeného
skenu. Dokončení vyvolá stávající automatické analýzy. Nenavazuje se na serverové
regionové soubory, vytváření chunků ani příkazy.

Jednoduchá mapa filtruje nejvýše tři doporučení podle dostupného prostoru;
nezobrazuje drobné rozvojové plochy. Jedno kliknutí vyvolá stávající kontrolu
návrhu a světový náhled. I blokovaný návrh bez trasy má zvýrazněné místo.
Náhled lze z hlavní mapy vypnout.

`Texts` odděluje lokalizační klíče a výchozí katalog od klientských tříd.
Klient používá jazyk Minecraftu; samostatné testy a nástroje mají český výchozí
katalog. Enumy uchovávají klíče a popisky se překládají až při zobrazení/exportu.
Formát uložených průzkumů se nemění.

## Zachované subsystémy

- `scan/ScanBounds`: normalizované, zahrnující hranice, validace rozměrů a výšek.
- `scan/WorldReader`: pouze dostupnost chunku a čtení bloku. Rozhraní nemá operaci zápisu.
- `client/MinecraftWorldReader`: čte `ClientChunkCache.getChunk(..., false)`;
  nikdy nevyžaduje vytvoření chunku. Popisy blokových stavů cachuje podle identity.
- `scan/ScanJob`: stavový automat `SCANNING → ANALYZING → COMPLETE`, s `PAUSED`
  a `CANCELLED`. Čte celý zadaný výškový interval po jednotlivých blocích;
  dostupnost chunku znovu ověřuje i po obnovení rozpracovaného sloupce.
- `scan/Classifier`: lokální pravidla a volitelná kompatibilita podle registry ID.
- `scan/ContextAnalyzer`: postupně upřesňuje klasifikaci podle okolních sloupců.
  Používá kopii původních kategorií, takže výsledek nezávisí na pořadí úprav.
- `scan/RegionAnalyzer`: postupný flood fill přes čtyři sousedy, bez rekurze.
  Ukládá plochu a osově zarovnaný obdélník každého objektu.
- `scan/Survey`: výšky, povrchy, odhady, jistoty, přepisy uživatele a chybějící chunky.
- `storage/SurveyStore`: verzovaný binární formát uvnitř gzip. Čtení ověřuje
  rozměry, ID kategorií, jistoty a souřadnice; nepoužívá Java deserializaci objektů.
- `client/CityPlannerClient`: klávesy, životní cyklus světa, časový rozpočet,
  asynchronní IO. Opožděný výsledek načítání nemůže nahradit mapu jiného světa.
- `client/*Screen`: nativní obrazovky Minecraftu 26.3 a textura mapy.
  GPU prostředky se uvolní při opuštění obrazovky.

Čtení světa probíhá výhradně na klientském vlákně. Vlákno pro soubory pracuje
s kopií průzkumu; nepřistupuje k živému světu ani k renderovacím objektům.
Odpojení nebo změna dimenze zruší a odstraní rozpracovaný průzkum z paměti.

Záměrně zde není síťový protokol, generování chunků, vlastní serverová komponenta,
automatické stavění ani zápis do regionových souborů. Budoucí čtení existujících
nenačtených chunků by vyžadovalo samostatně navrženou serverovou / offline vrstvu.

## Plánování

- `planning/RoadNetwork`: souvislé silniční komponenty, Zhang-Suen thinning pro
  osy vozovek, konce os, analýza rozvojových ploch a izolované zástavby.
  Vícezdrojová BFS propagace hledá kandidáty propojení mezi sítěmi.
- `planning/RoadPlanner`: A* nad stavem `(buňka, směr příjezdu)`, aby penalizace
  zatáček nezávisela na náhodně zvoleném předchůdci. Ověřuje celý koridor,
  sklon lineárního profilu a maximální rozsah zemních úprav. Osm směrů,
  úseky po jedné nebo čtyřech buňkách. Průchodnost se předpočítá pro šířku návrhu.
- `planning/PlanningSettings`, `RoadPlan`: neměnné nastavení, výsledné polyline,
  důvody neúspěchu, metriky a cílové funkce jednotlivých variant.
- `client/PlanningController`: zrušitelná úloha na jednom pracovním vlákně.
  Používá snapshot průzkumu, výsledky přebírá jen klientské vlákno. Změna identity
  nebo revize průzkumu ruší pending Future a zahazuje zastaralé trasy.
- `client/RoadPlanningScreen`, `PlanningSettingsScreen`, `NetworkDetailsScreen`:
  ovládání plánování, volba míst, srovnání metrik a výškových profilů.
- `client/RoadPreview`: Fabric `LevelRenderEvents.BEFORE_GIZMOS` a aktuální
  `collectPerFrameRenderThreadGizmos()` z Minecraftu 26.3. Renderovací callback
  čte jen publikovaný neměnný plán a stav kamery, nepřistupuje k živému světu.
  Klientská grafika kreslí osu a okraje; má limit segmentů i vzdálenosti.
- `Survey.protectedLand`: bitová maska chráněných buněk. `SurveyStore` zapisuje
  v3 a načítá v1, v2 i v3. Starší v1 nemá ochranu pozemků. Geometrie výsledných tras
  se neserializuje a není součástí herního světa.

## Optimalizace existujícího města

- `optimization/CityTopology`: silniční komponenty, skeleton, příčné šířky,
  pěší přístup po rozpoznaných cestách a směrový graf ručních dopravních poznámek.
- `optimization/CityOptimizer`: omezená sada deterministických geometrických nálezů,
  kandidáti řešení a vyhodnocení konkrétního náhledu. Routované návrhy používají
  jeden cíl stávajícího `RoadPlanner`; plošné návrhy kontrolují dopad a ochrany.
- `optimization/CityProposal`: neměnný nález, řešení, původní vzdálenost, plocha,
  seznam navržených buněk a odhad dopadu. Náhled původní `Survey` neupravuje.
- `client/OptimizationController`: vlastní přerušitelný worker a snapshoty.
  Změna identity/revize nebo plánovacích ochran ruší zastaralé úlohy i náhledy.
  Otevření přehledu synchronizuje revizi ještě před nabídkou starých tlačítek.
- `client/OptimizationScreen`, `ProposalDetailScreen`, `OptimizationRulesScreen`:
  filtrovaný seznam, scrollovatelný detail, pravidla, před/po a export.
- `client/TrafficAnnotationScreen`: explicitní obdélník silničních buněk a směr.
  `Survey.roadDirections` se ukládá ve v3, starší soubory mají výchozí nulovou masku.
- `client/OptimizationPreview`: immutable vzorkovaný renderovací snímek, pouze
  gizmo obrysy a šipky. Renderovací callback nečte živý svět. Mapové šipky se
  předpočítávají při obnově textury, nikoli pro celou plochu při každém snímku.
- `SurveyStore.exportProposal`: čitelný Markdown s důvody a souhrnným dopadem,
  nejvýše 1000 řádky buněk před/po. Export ani náhled nemají realizační operaci.

## Tablet a interoperabilita

- Hlavní JAR stále deklaruje `environment: client` a neobsahuje registraci itemů.
  `TabletScreen` je hlavní navigace z M a z mapy; používá stávající obrazovky skenu,
  průzkumů a plánování. `ApprovedPlansScreen` zobrazuje trvalou lokální historii.
- Samostatný source set `tablet` produkuje doplněk s jiným Fabric ID a `environment: *`.
  `TabletAddon` registruje item a vlastní kategorii na obou stranách. `TabletClient`
  zveřejní obsah kategorie pouze při podpoře serverového kanálu `availability`.
  Hlavní klientská obsluha použití itemu kontroluje tento kanál a nemá přímou
  závislost na třídách doplňku. Serverová obsluha kanálu nemění svět.
- `BlockPalette`: validovaný neměnný soubor přesných ID. `ScanJob` přijímá snapshot,
  registry čte dál pouze `MinecraftWorldReader` na vlastnícím herním vlákně s rozpočtem.
  Pracovní vlákna nesmí číst živé chunky. Nenačtené buňky zůstávají UNKNOWN.
- `RoadPlanner.planVia`: posloupnost A → Via1 → … → B pro každou cílovou funkci,
  s kooperativním přerušením a kontrolou koridoru pro každý úsek.
- `PlanArchive`: oddělené lokální JSON záznamy schválení a exporty, identita světa
  a dimenze, atomic write, validace čtení a limit velikosti. Rekonstrukční buňky
  nejsou vydávané za trasu. Schválení nemá žádnou stavební/síťovou realizační operaci.
- `update/*` + `ClientUpdateChecker`: metadata přes bounded HTTP na daemon vlákně,
  Fabric sémantické verze a predikáty, přesné ID/repozitář, session notification
  budget a cooldown. `UpdateScreen` používá standardní Minecraft `OPEN_URL`.
- `docs/road-builder-plan-v1.md` a JSON Schema definují exportní kontrakt;
  v Road Builder repozitáři nebyly provedeny žádné změny ani přidán importer.
