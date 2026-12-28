# 0.4.1 BETA — Complete UI Overhaul

Minecraft Java **26.3** · Fabric Loader **0.20.1+** · Fabric API **0.170.0+26.3** · Java **25**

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

**Stažení:** `dejvax-city-planner-0.4.1-beta.jar` je hlavní mod.
`dejvax-city-planner-tablet-0.4.1-beta.jar` je volitelný fyzický tablet a instaluje
se na klienta i server s Fabric API. Bez doplňku funguje vše přes **M**.
Starší verze těchto JARů odeber. Kontrolní součty jsou v `SHA256SUMS.txt`.

Herní screenshoty a podrobnosti automatického ověření jsou přiložené ve vydání
a v `docs/screenshots/0.4.1` / `VERIFICATION.md` ve zdrojovém repozitáři.

## Skutečné herní screenshoty

Česká hlavní mapa při GUI scale 4:

![Česká hlavní mapa](https://raw.githubusercontent.com/dejviiikk/dejvax-city-planner/v0.4.1-beta/docs/screenshots/0.4.1/map-czech-scale-4.png)

Dokončená kontrola oblasti s neúplným pokrytím:

![Neúplné pokrytí](https://raw.githubusercontent.com/dejviiikk/dejvax-city-planner/v0.4.1-beta/docs/screenshots/0.4.1/incomplete-scale-4.png)

**Ověření:** 67 JUnit testů a herní integrační scénáře s doplňkem i bez něj,
GUI scale 2/3/4, přepnutí jazyka, zvýraznění ve světě, ukládání a automatické
doplnění dostupných chunků. Úplné a neúplné čtení bylo testováno na kontrolované
oblasti; celý sken 512 × 512 v plném výškovém rozsahu nebyl benchmarkován
v rozsáhlém městě. Podrobnosti a hranice ověření jsou ve `VERIFICATION.md`.
