# Ověření 0.4.2 BETA — Better World Analysis

28. prosince 2026 · Windows · Temurin JDK 25.0.5 · Minecraft Java 26.3 ·
Fabric Loader 0.20.1 · Fabric API 0.170.0+26.3 · Loom 1.20.2.

## Automatické regresní testy

`gradlew.bat build` — **83 testů, 0 selhání, 0 chyb, 0 přeskočených**.
Obsahuje 16 nových testů `BetterWorldAnalysisTest` nad celým řetězcem
ScanJob → ContextAnalyzer → RegionAnalyzer → RoadNetwork → CityOptimizer:

- Široká vozovka s čárkovaným značením: jedna vozovka, dva konce, žádné
  parkoviště, rozvojové parcely nebo umělá doporučení.
- Kompaktní opakovaně značené parkoviště i parkoviště připojené k průběžné
  silnici. Přechod pro chodce a dva bloky značení se neoznačí jako parkoviště.
- Les s drobnými mezerami, izolované stavební sloupky a asfaltové ostrůvky:
  žádné falešné budovy, stavební parcely ani doporučení.
- Souvislá budova s příjezdem: rozpoznání příjezdu až k větvení, žádné falešné
  hlášení izolace nebo rozšiřování soukromého příjezdu. Dutá místnost má
  souvislý střešní půdorys; samostatná dřevěná plošina není budovou.
- Souvislý chodník u vozovky a osamocená deska mimo komunikaci.
- Uzavřené oplocení chrání vnitřek i při vypnutých ochranách lesa a budov.
  Ochrana se obnoví po uložení/načtení bez přepsání ručních poznámek.
  Chybějící data uvnitř brání tvrzení o kompletně známém uzavřeném pozemku.
- Skutečná známá prázdná parcela zůstává informativní: sama nevytváří
  poptávku po parkování. Voda, les a prudký svah blokují automatické propojení.
- Neúplná mapa: žádné propojení přes neznámý pás, falešné parcely nebo
  doporučení. Zohlednění šířky silnice při označení neznámého pokračování.
- Přínos propojení větších veřejných sítí převáží kratší cestu k malému
  zpevněnému ostrůvku. Výsledky mají vysvětlení, proveditelný prostorový náhled
  a nevyskytují se mezi nimi překrývající se stejné koridory.
- Přírodní povrch nad pohřbenou konstrukcí není automaticky budovou.

Původní testy nadále ověřují klientské plánování, sklony, ochrany, kooperativní
rušení, maximální mapu 512 × 512, starší soubory průzkumů v1/v2/v3, opravy,
historii, JSON export, lokalizační klíče a updater. Starší očekávání automatického
parkování z otevřené trávy, počítání jediného bloku jako objektu a zveřejnění
kolizního rozšíření byla nahrazena regresí pro chování 0.4.2.

## Herní scénáře

`gradlew.bat runClientGameTest` a `gradlew.bat runClientGameTest -PwithTablet`
ověřují skutečné klientské chunky, registry a renderování OpenGL na Intel HD
Graphics P630. `PlannerClientTest` zachovává GUI scale 2/3/4, přepnutí CZ/EN,
jednoduchou mapu, náhledy na mapě i ve světě, ukládání a automatické doplňování
dat. Po ruční dopravní poznámce vybírá nejvýše hodnocený ověřený návrh; pořadí
již není svázáno se starým pořadím nálezů před zavedením deduplikace.

Nový `BetterAnalysisClientTest` staví pouze ve vlastním dočasném světě skutečnou
mapu 96 × 64 se širokou vozovkou, připojeným parkovištěm, budovou s příjezdem,
lesem, oploceným pozemkem, vodou a svahem. Ověřuje tyto klasifikace, ochranu
oplocení, nulový počet umělých parcel, žádné falešné chybějící přístupy a nejvýše
tři doporučení celkem. Další 96 × 64 mapa vzdálená mimo klientské chunky musí
mít 0 % pokrytí, žádné parcely a žádná doporučení. Běh s tabletem navíc ověřuje
item a připojení ke skutečnému dedikovanému serveru v `TabletDedicatedTest`.

## Distribuční kontrola

`python tools/verify_release.py` kontroluje přesně čtyři JARy 0.4.2-beta:
hlavní mod, tablet a oba zdrojové archivy. Ověřuje integritu ZIP, verzi a ID,
Minecraft 26.3 / Java 25, `environment: client` u hlavního modu a `*` u tabletu,
Java bytecode major 69 a nepřítomnost testovacích tříd či světů. Vygeneruje
SHA-256 pouze pro tyto výslovně vybrané soubory do `build/libs/SHA256SUMS.txt`.

`tools/collect_analysis_evidence.py` kopíruje pouze čtyři vybrané skutečně
vykreslené PNG do `docs/screenshots/0.4.2`. Distribuce neobsahuje herní saves,
uživatelské konfigurace ani obsah celých testovacích run adresářů.

## Screenshoty a hranice ověření

- [Smíšená mapa bez umělých doporučení](docs/screenshots/0.4.2/better-world-analysis.png)
- [Zcela neznámá mapa bez doporučení](docs/screenshots/0.4.2/unknown-world.png)
- [Zachovaná česká mapa](docs/screenshots/0.4.2/map-czech-scale-4.png)
- [Prostorový náhled doporučení](docs/screenshots/0.4.2/world-highlight.png)

Testy používají kontrolované geometrické vstupy a dočasné skutečné světy.
Nejde o benchmark celého skenu 512 × 512 v rozsáhlém hráčském městě ani o
statistické ověření rozpoznávání na široké sadě staveb. Není proveden test na
veřejném vanilla serveru. Jistota je orientační skóre pravidel, nikoliv změřená
pravděpodobnost. Neobvyklé materiály, více pater a víceúrovňová doprava zůstávají
omezením. Podrobnosti jsou v [pravidlech analýzy](docs/better-world-analysis.md).

## Historický protokol 0.4.1 BETA — Complete UI Overhaul

28. prosince 2026 · Windows · Temurin JDK 25.0.5 · Minecraft Java 26.3 ·
Fabric Loader 0.20.1 · Fabric API 0.170.0+26.3 · Loom 1.20.2.
Skutečné herní vykreslování: OpenGL na Intel HD Graphics P630.

## Automatické kontroly

`gradlew.bat build` — **67 JUnit testů, žádné selhání, chyba ani přeskočení**.

- Zachovaná sada testů skeneru, serializace průzkumů v1/v2/v3, plánování,
  optimalizace města, palet, průjezdních bodů, archivů JSON a updateru.
- Kontrola 100 % sloupců neznamená úplné pokrytí. Průzkum nad 32 sloupci
  nejprve přečte 16 a zaznamená chybějící chunk; po zpřístupnění druhého
  pokračuje nad stejným průzkumem a přečte pouze 16 nových sloupců.
  Původní chunk je mezitím nedostupný.
- Uložení/načtení zachová datum, ruční opravu, ochranu a dopravní poznámku
  i při pokračování skenu. Opakování bez dostupných dat nevymýšlí pokrytí.
  Dokončený sloupec tvořený vzduchem se počítá jako přečtený.
- Zrušený a znovu načtený průzkum nabízí doplnění dosud nenavštívené oblasti.
- Český a anglický katalog mají shodnou sadu klíčů i formátovacích zástupců;
  všechny výchozí analytické zprávy mají překlady.

`gradlew.bat runClientGameTest` — reálný klient bez tabletového doplňku.

- Klávesa **M** otevře přímo jednoduchou mapu, bez výběru bodů.
- **Analyzovat okolí** skutečně vytvoří oblast 512 × 512 kolem hráče.
  Následuje zrušení tohoto rozsáhlého testovacího skenu; klasifikační scénář
  používá samostatnou plně načtenou oblast 16 × 16, Y 98–110.
- Skutečné bloky silnice, vody, stromů, ornice a cihlové budovy v dočasném světě.
  Kontrola úplného pokrytí a automatické přípravy analýz.
- Úplná mapa při **GUI scale 2, 3 a 4**, rozlišení **1920 × 1080**.
  Ověření mezí tlačítek, přibližování, tažení, obnovení celé mapy a návratu přes
  **Esc → svět → M → mapa** při každém měřítku.
- Skutečné přepnutí jazyka na češtinu a screenshot po dokončení načítacího
  překryvu. Tlačítka a stav mapy odpovídají aktuálnímu jazyku hry.
- Jediné kliknutí na doporučení otevře svět a vykreslí náhled. Opětovné otevření
  mapy ukáže žlutou navrženou trasu; tlačítko vypnutí skryje zvýraznění.
- Vzdálená nenačtená oblast 16 × 16: úloha je hotová, pokrytí **0 %**.
  Screenshoty neúplné mapy při **GUI scale 2, 3 a 4**. Ruční pokračování bez
  nových dat stále ukazuje 0 %. Po přesunu testovacího hráče do této oblasti
  klient přijme chunky a automaticky doplní **tentýž objekt průzkumu** na 100 %.
- Pokročilý režim: výběr objektu a oprava, ochrana, vrstvy, uložení/načtení,
  dopravní poznámky, výběr A/B a průjezdního bodu, tři varianty silnic,
  dodržení sklonu a ochran, světové náhledy, optimalizace, export a historie JSON.
- Updater: asynchronní požadavek mimo herní vlákno, throttling, jedna notifikace,
  potvrzení HTTPS odkazů a trvalé vypnutí upozornění.
- Hlavní klientský mod neregistruje žádný tabletový item.

`gradlew.bat runClientGameTest -PwithTablet` — stejný hlavní scénář s doplňkem,
navíc použití skutečného tabletu v integrovaném serveru, vlastní kreativní
kategorie a síťové připojení k testovacímu dedikovanému serveru. Pravé tlačítko
tabletu otevře přímo mapu; ověří se registrace a serverový kanál dostupnosti.

Produkční JARy byly zkontrolovány jako ZIP: verze 0.4.1-beta, prostředí `client`
u hlavního modu a `*` u doplňku, bytecode Java 25 (major 69), bez testovacích tříd.
Distribuce obsahuje oba JARy a SHA256SUMS.txt. Screenshotový archiv obsahuje
pouze PNG a tento protokol; žádné herní saves ani uživatelské konfigurace.

## Skutečné screenshoty

Snímky pocházejí přímo z herního framebufferu integračních testů. Nejsou to
návrhy UI ani dodatečně skládané ilustrace. Malá testovací mapa používá skutečné
bloky v kontrolované oblasti, proto má jednoduchý geometrický vzhled.

- [Úplná mapa — scale 2](docs/screenshots/0.4.1/map-scale-2.png)
- [Úplná mapa — scale 3](docs/screenshots/0.4.1/map-scale-3.png)
- [Úplná mapa — scale 4](docs/screenshots/0.4.1/map-scale-4.png)
- [České UI — scale 4](docs/screenshots/0.4.1/map-czech-scale-4.png)
- [Neúplné pokrytí — scale 2](docs/screenshots/0.4.1/incomplete-scale-2.png)
- [Neúplné pokrytí — scale 3](docs/screenshots/0.4.1/incomplete-scale-3.png)
- [Neúplné pokrytí — scale 4](docs/screenshots/0.4.1/incomplete-scale-4.png)
- [Doporučení zvýrazněné ve světě](docs/screenshots/0.4.1/world-highlight.png)
- [Navržená trasa v jednoduché mapě](docs/screenshots/0.4.1/suggested-route.png)
- [Automaticky doplněný průzkum](docs/screenshots/0.4.1/exploration-complete.png)
- [Jednoduché nastavení](docs/screenshots/0.4.1/settings.png)
- [Fyzický tablet na dedikovaném serveru](docs/screenshots/0.4.1/dedicated-tablet.png)

## Rozsah a omezení

Celý výchozí průzkum 512 × 512 v plném výškovém rozsahu dimenze nebyl dokončen
ani benchmarkován v reálném městě. Jeho velikost a spuštění se ověřují přes UI;
úplné a neúplné čtení se ověřuje na kontrolovaných oblastech a syntetických
vstupech. Testy nenahrazují měření FPS v rozsáhlém městě ani ověření heuristik
na referenční sadě skutečných staveb. Není proveden test na veřejném vanilla
serveru; client-only registrace a čtení pouze dostupných klientských chunků jsou
ověřené samostatně. Produkční kód nikdy neotevírá nenačtené serverové chunky.

Heuristiky rozpoznávání, plánování a optimalizace zůstávají geometrické.
Zvýraznění je pouze klientská grafika a nemění bloky. JSON export nepřidává
import do Road Builderu. Hloubková kompatibilita cizích modů není nově rozšiřována.

Vývojový klient může zapisovat známá upozornění na prázdnou cestu resources,
offline autorizaci Realms nebo výchozí anizotropní filtr. Výsledek gate určuje
dokončení herních testů a návratový kód Gradlu.
