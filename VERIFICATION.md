# Ověření 0.2.0-alpha

Datum: 27. prosince 2026. Prostředí: Windows, Temurin JDK 25.0.5,
Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.170.0+26.3, Loom 1.20.2.

## Automatické kontroly

`gradlew.bat build`:

- 25 JUnit testů: 10 pro skener a úložiště, 15 pro plánování.
  Žádné selhání, chyba ani přeskočený test.
- Obrácené rohy, záporné souřadnice, validace rozměrů a výškového intervalu.
- Počet čtení omezený na krok, pauza, pokračování, ukončení.
- Chybějící chunk i odpojení chunku během rozpracovaného sloupce.
- Konzervativní klasifikace, kandidát parkoviště a registry ID Road Signs.
- Seskupování bez přetečení řádků a bez rekurze na ploše 512 × 512.
- Zachování oprav, výšek a identity světa při uložení a načtení.
- Nezávislost snapshotu, odmítnutí poškozeného souboru a export CSV.
- Tři cílové funkce, přímá nejkratší trasa na rovině a odlišné varianty při
  konfliktu délky se zemními úpravami či zástavbou.
- Sklon včetně rampy na čtyřech blocích, celá šířka koridoru a diagonální rohy.
- Zákaz přechodu vody bez mostů, ochrana lesa, pozemků a neprozkoumaných dat.
- Slepé konce široké vozovky po ztenčení, oddělené sítě a automatická doporučení.
- Izolovaná zástavba a oddělení konce na hranici průzkumu; velká budova dotýkající
  se sítě nesmí být označena za izolovanou jen kvůli vzdálenému druhému konci.
- Uložení ochrany pozemků, nezávislost kopie, kompatibilita načítání formátu v1.
- Přerušení práce, validace nastavení a vysvětlené neúspěchy hledání.
- Návrh přes syntetickou rovinu 512 × 512 ve všech třech variantách a ověření
  zakázaného koridoru při obou preferencích vedení silnice.

`gradlew.bat runClientGameTest`:

- Jeden integrační scénář v reálném klientovi a vlastním dočasném světě.
- Otevření přes M, obrazovka nastavení skenu, pauza před prvním čtením.
- Čtení testovací oblasti 16 × 16 bloků ve výškách Y 98–110.
- Nalezení silnice, vody, stromů, ornice, budovy a volného pozemku.
- Vykreslení textury, výběr objektu a přiblížení mapy.
- Detail, ruční oprava, přepínání obrazovek a seznam vrstev.
- Uložení, výběr ze seznamu, opětovné načtení výšky a ruční opravy.
- Ochrana vybraného objektu přes UI a opětovné načtení její masky ze souboru.
- Automatická analýza po načtení, seznam míst a obrazovka nastavení plánování.
- Výběr bodů A/B skutečnými kliknutími v mapě, výpočet tří variant a kontrola
  maximálního sklonu i nulového zásahu do chráněné budovy.
- Náhled zvolené trasy v mapě a vykreslení barevných čar přímo ve světě,
  včetně vypnutí grafiky bez změny bloků.
- Zrušení opakovaného výpočtu a odstranění starého plánu po nahrazení průzkumu.
- Sken vzdáleného nenačteného chunku, jeho výpis a export CSV.
- Kontrola zachování testovací budovy a silnice na serveru po skenování.
- Dvanáct screenshotů včetně nastavení, přehledu variant, mapy i světového náhledu.

Klient používal OpenGL na Intel HD Graphics P630. Log vývojového klienta může
obsahovat upozornění na neexistující prázdnou cestu klientských resources,
offline autorizaci Realms a výchozí nastavení anizotropního filtrování.
Výsledky kontrol určuje dokončený test a návratový kód Gradlu.

## Rozsah ověření

Distribuční JAR obsahuje klientskou inicializaci, produkční třídy a resources;
neobsahuje testovací mod ani přípravu testovacích bloků.
Produkční adaptér světa nabízí pouze načtení existujícího klientského chunku
s `create=false` a čtení blokových stavů.

Nebyl proveden výkonnostní benchmark celého skenu 512 × 512 v reálném městě,
test na vzdáleném multiplayer serveru ani herní test s nainstalovaným Saro’s
Road Signs. Jeho identifikátory byly zkontrolovány proti distribučnímu JARu 4.22
pro Fabric 26.3; žádné jeho třídy ani assety se do tohoto projektu nepřebírají.
Přesnost heuristik není měřená na referenční sadě měst. Test 512 × 512 je
ověření syntetického plánovacího vstupu; nenahrazuje měření FPS v reálném městě.
Mosty jsou testované jako povolení / zákaz vodního koridoru, nikoli statika
stavební konstrukce. Návrhy nepředstavují simulaci provozu a víceúrovňových komunikací.
