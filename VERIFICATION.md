# Ověření 0.1.0-alpha

Datum: 27. prosince 2026. Prostředí: Windows, Temurin JDK 25.0.5,
Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.170.0+26.3, Loom 1.20.2.

## Automatické kontroly

`gradlew.bat build`:

- 10 JUnit testů, žádné selhání, chyba ani přeskočený test.
- Obrácené rohy, záporné souřadnice, validace rozměrů a výškového intervalu.
- Počet čtení omezený na krok, pauza, pokračování, ukončení.
- Chybějící chunk i odpojení chunku během rozpracovaného sloupce.
- Konzervativní klasifikace, kandidát parkoviště a registry ID Road Signs.
- Seskupování bez přetečení řádků a bez rekurze na ploše 512 × 512.
- Zachování oprav, výšek a identity světa při uložení a načtení.
- Nezávislost snapshotu, odmítnutí poškozeného souboru a export CSV.

`gradlew.bat runClientGameTest`:

- Jeden integrační scénář v reálném klientovi a vlastním dočasném světě.
- Otevření přes M, obrazovka nastavení skenu, pauza před prvním čtením.
- Čtení testovací oblasti 16 × 16 bloků ve výškách Y 98–110.
- Nalezení silnice, vody, stromů, ornice, budovy a volného pozemku.
- Vykreslení textury, výběr objektu a přiblížení mapy.
- Detail, ruční oprava, přepínání obrazovek a seznam vrstev.
- Uložení, výběr ze seznamu, opětovné načtení výšky a ruční opravy.
- Sken vzdáleného nenačteného chunku, jeho výpis a export CSV.
- Kontrola zachování testovací budovy a silnice na serveru po skenování.
- Šest screenshotů obrazovek pro kontrolu vzhledu.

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
Přesnost heuristik není měřená na referenční sadě měst.
