# Změny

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
