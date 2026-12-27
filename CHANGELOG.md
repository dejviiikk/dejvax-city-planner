# Změny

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
