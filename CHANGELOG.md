# Změny

## 0.4.1-beta — Complete UI Overhaul

Tablet i klávesa **M** nyní otevírají přímo hlavní mapu. Vyber **Analyzovat okolí**:
plánovač bez zadávání rohů zkontroluje oblast **512 × 512 bloků kolem hráče**.
Výsledky a doporučení připraví automaticky. **Doporučení** a **Moje město** jsou
na stejné obrazovce; nastavení najdeš pod malým ozubeným kolem.

- Přehledná mapa: zelený terén, modrá voda, tmavé silnice, světlé budovy,
  žluté navržené trasy, legenda a aktuální poloha hráče. Kolečko přibližuje,
  tažení posouvá, pravé tlačítko zobrazí celou oblast.
- Nejvýše tři srozumitelná doporučení, bez drobných rozvojových ploch.
  Jedno kliknutí zvýrazní návrh přímo ve světě a vrátí hráče do hry.
- Stav úlohy a zkontrolovaná oblast jsou oddělené od skutečného pokrytí.
  Dokončená kontrola nenačtené oblasti může správně ukazovat **0 % pokrytí**.
  Mapa otevřeně označuje neúplná data a nabízí pokračování skenu.
- Při průzkumu světa se nově dostupné klientské chunky automaticky doplňují
  do stejného průzkumu. Již přečtená plocha, ruční opravy, ochrany, dopravní
  poznámky a identita průzkumu zůstávají zachované, i po uložení a načtení.
- Pokročilý režim zachovává starý editor, vlastní oblast a výškový rozsah,
  technické vrstvy, plánování A/B a průjezdních bodů, pravidla, palety,
  schvalování, historii i JSON/CSV export. Technické značky a souřadnice
  jsou ve výchozí mapě skryté.
- České a anglické lokalizační klíče pro původní UI i analytické zprávy.
  Zachovaný updater, uložené průzkumy v1/v2/v3 a volitelný tabletový doplněk.

**Client-only režim:** hlavní JAR patří pouze na klienta. Nevyžaduje commandy,
AI API ani serverovou komponentu a nemá přístup k nenačteným serverovým chunkům.
Čte pouze chunky skutečně přijaté klientem; negeneruje je a nemění svět.
Návrhy jsou geometrické odhady pro ruční posouzení.



## 0.4.0-beta — Interactive City Planning Tablet

- Jednotné tabletové menu pro průzkumy, skenování, mapu, nové silnice, rekonstrukce,
  historii schválených návrhů, palety a aktualizace; CZ/EN popisky nového menu.
- Zachovaný čistě klientský hlavní mod přes M, bez registrace itemů na vanilla serveru.
- Samostatný volitelný tabletový doplněk pro klienta i server: skutečný item,
  původní 32×32 textura, vlastní kreativní kategorie a serverová kontrola dostupnosti.
- Konfigurovatelné palety přesných registry ID v JSON i GUI, ověřená výchozí podpora
  Dejvax Road Builderu 0.4.1 a Dejvax Road Signs. Neměnná kopie palety pro každý sken.
- Průjezdní body (až 16) pro všechny tři varianty silnic a zobrazení v mapě.
- Trvalá místní historie schválených návrhů, verzovaný JSON export tras a rekonstrukcí,
  svět/dimenze, šířka, výška a volitelný materiálový profil. Dokumentovaný kontrakt pro Road Builder.
- Update checker podle webového API a Road Builderu 0.4.1: přesný Fabric ID,
  kompatibilita a verze, asynchronní HTTP, limit jedné notifikace za relaci,
  klikatelné Download update / Changelog, deaktivace a CZ/EN.
- Barevná legenda a skupinové vrstvy mapy; zachované ruční opravy a čtení průzkumů v1/v2/v3.
- Testy exportu, průjezdních bodů, palet, update checkeru a klientského/společného režimu.

Plánovač ani tablet nestaví a nemaže bloky. Road Builder 0.4.1 zatím JSON kontrakt
automaticky neimportuje; schválení plánu není povolením k demolici.

## 0.3.0-beta — Existing City Optimization

- Automatická analýza existujícího města: špatná napojení, objížďky, volné plochy,
  úzké silnice, stísněné křižovatky, přerušené chodníky, izolované budovy a oddělené sítě.
- Nastavitelná pravidla šířky, objížděk, vzdáleností, velikosti parkovací plochy a křižovatek.
- Návrhy spojovacích ulic, napojení slepých konců, přístupů, chodníků, rozšíření,
  přestaveb křižovatek a koncepčních parkovišť.
- Důvody nálezů, potřebné změny, odhad zásahu do okolí a přepínání před/po
  na mapě i ve světě; zobrazení kolizí a neúspěšných tras.
- Ruční směrové poznámky pro jednosměrky a koncepční porovnání obráceného směru.
- Export návrhu do Markdownu s tabulkou před/po. Všechny akce zůstávají bez změn světa.
- Průzkum v3 ukládá dopravní poznámky; zachované čtení v1 a v2.
- Zrušitelné pracovní úlohy a zneplatnění nálezů při změně průzkumu nebo pravidel.
- Rozšířené unit a klientské testy včetně dopadů, formátů a světového náhledu.

Tato BETA neobsahuje stavební ani demoliční režim. Omezení heuristik a dopravního
modelu jsou popsána v README.

## 0.2.0-alpha — Intelligent Road Planning

- Automatická analýza rozpoznaných silničních sítí a jejich oddělených částí.
- Ztenčení vozovek na osy, odhalení slepých konců a odlišení pokračování mimo data.
- Přehled izolované zástavby, rozvojových ploch a kandidátů pro nové napojení.
- Výběr počátku a konce na mapě nebo použití automatického tipu.
- Tři varianty: nejkratší, šetrná k terénu a šetrná k zástavbě; délka, sklon,
  orientační zemní úpravy a dotčené plochy, včetně výškového profilu.
- Nastavitelný sklon, šířka, ochrana budov a lesa, povolení mostů a preference tvaru.
- Ochrana vybraných objektů / pozemků, červené šrafování, ukládání ve formátu v2
  se zachovaným čtením původních průzkumů v1.
- Barevný návrh na 2D mapě i přímo ve světě, přepínání variant a obou náhledů.
- Výpočet na samostatném vlákně, zrušení a zneplatnění po změně průzkumu.
- Rozšířené unit testy a klientský integrační scénář včetně světového vykreslení.

Veškeré návrhy zůstávají pouze náhledem; mod nestaví ani nedemoluje bloky.
Omezení geometrie, heuristik a koncepčních mostů jsou popsána v README.

## 0.1.0-alpha

První implementace Advanced World Scanner pro Minecraft 26.3, Fabric a Java 25.

- Výběr dvěma body v herním světě nebo číselným zadáním rozměrů.
- Předvolby 128 × 128, 256 × 256 a 512 × 512; vlastní výškový interval.
- Postupné čtení načtených chunků, stav a procenta, pauza, pokračování, ukončení.
- Základní pravidla pro městské a přírodní plochy včetně volitelné integrace Road Signs.
- Interaktivní 2D mapa, zoom, posun, vrstvy a výšky.
- Souvislé objekty s plochou a půdorysným obdélníkem; ruční změna jejich typu.
- Ukládání a načítání map po světech a dimenzích, zachování oprav.
- Seznam chybějících chunků a export CSV.
- Automatické unit testy a klientský integrační test v dočasném světě.

Rozpoznávání je heuristické; omezení jsou popsána v README.
