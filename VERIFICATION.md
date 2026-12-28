# Ověření 0.4.1 BETA — Complete UI Overhaul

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
