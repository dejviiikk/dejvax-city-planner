# Ověření 0.4.0-beta

Datum: 28. prosince 2026. Prostředí: Windows, Temurin JDK 25.0.5,
Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.170.0+26.3, Loom 1.20.2.

## Automatické kontroly

`gradlew.bat build`:

- 63 JUnit testů: 10 pro skener a úložiště, 15 pro plánování, 16 pro optimalizaci,
  6 pro palety / průjezdní body / JSON historii a 16 pro update checker.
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
- Optimalizace: oddělené sítě, změřené objížďky, přerušené chodníky, skutečný
  rozpoznaný přístup k budově, volné plochy, úzké silnice, stísněná větvení a výškově
  přerušené napojení; konkrétní důvody a potřebné změny.
- Dopad rozšíření na chráněnou budovu, neprůchodnost neznámých dat a vysvětlení
  nenalezeného řešení; nemožnost změnit vstupní průzkum samotným návrhem.
- Jednosměrky vyžadují ruční anotaci; porovnání původní a obrácené dosažitelnosti
  se zachováním původního směru ve vstupních datech.
- Dopravní anotace ve formátu v3, čtení v2 i v1, odmítnutí poškozeného směru,
  nezávislá kopie a odstranění poznámky po překlasifikování silniční buňky.
- Markdown export s důvodem, dopadem a tabulkou před/po.
- Ohraničený počet nálezů i při syntetické optimalizaci plochy 512 × 512.
- Přesné registry ID Road Builderu 0.4.1 a Dejvax Road Signs, oddělení značek od sloupků,
  validace / reload palet a sken nad vlastní paletou se zachováním UNKNOWN chunků.
- Návštěva průjezdních bodů v pořadí ve všech variantách a zákaz chráněného bodu.
- JSON v1: identita světa a dimenze, výšková reference, šířka, materiálový profil,
  zachování trasy a průjezdních bodů, atomický záznam, historie a přesný opakovaný export.
- Rekonstrukční JSON s buňkami před/po, zákaz schválení kolizního návrhu, nulové oprávnění k demolici.
- Update checker: numerické Fabric verze, prerelease pořadí, žádné downgrady,
  kompatibilita predikátů MC/loaderu, prostředí a kanály, přesný ID/repozitář, HTTPS odkazy,
  chyby schématu a poškozených záznamů, jednorázová notifikace a throttling.
- Skutečný lokální HTTP transport: odpověď, 503, nepovolený redirect, příliš velká data
  a nedostupný server. Konfigurace oznámení přežije opětovné načtení.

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
- Přehled optimalizace, obrazovka pravidel a ruční označení jednosměrného režimu.
- Přepočet po změně poznámky a výběr aktuálního nálezu z nově vytvořeného seznamu.
- Konkrétní řešení přístupu k budově, nulový zásah do stavby a export návrhu.
- Náhled Po na mapě i ve světě, přepnutí Před ve světě a vypnutí zvýraznění.
- Zachování směrové poznámky během náhledu, uložení a opětovné načtení.
- Odstranění náhledu optimalizace při nahrazení průzkumu.
- Sken vzdáleného nenačteného chunku, jeho výpis a export CSV.
- Kontrola zachování testovací budovy a silnice na serveru po skenování.
- Tablet přes M, palety, navigace do mapy, průjezdní bod přes mapové kliknutí,
  schválení varianty a strojové načtení vytvořeného JSON, seznam schválených návrhů.
- Klientský režim: absence registrace skutečného tabletového itemu.
- Update UI nad deterministickým fixture fetcherem: pracovní vlákno mimo game thread,
  jeden požadavek při opakovaném vstupu, jednorázové oznámení, dva OPEN_URL odkazy,
  Minecraft potvrzení odkazu a uložené vypnutí.

`gradlew.bat runClientGameTest -PwithTablet`:

- Skutečný registrovaný tablet v integrovaném serveru otevře menu pravým tlačítkem.
- Vlastní kreativní kategorie obsahuje jediný tablet, žádná vanilla kategorie jej nepřidává.
- Testovací dedikovaný server, síťové připojení, synchronizovaný item a potvrzená podpora
  serverového kanálu; použití tabletu opět otevře menu.
- Hlavní klientský integrační scénář se skenováním a ukládáním proběhne i s doplňkem.
- Screenshoty zahrnují tabletové menu, vlastní kreativní kategorii, historii a update UI.

Klient používal OpenGL na Intel HD Graphics P630. Log vývojového klienta může
obsahovat upozornění na neexistující prázdnou cestu klientských resources,
offline autorizaci Realms a výchozí nastavení anizotropního filtrování.
Výsledky kontrol určuje dokončený test a návratový kód Gradlu.

## Rozsah ověření

Distribuční JAR obsahuje klientskou inicializaci, produkční třídy a resources;
neobsahuje testovací mod ani přípravu testovacích bloků.
Samostatný tabletový JAR má odlišné mod ID, univerzální prostředí a vlastní
registraci itemu; neobsahuje analytické klientské třídy hlavního modu.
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
Geometrické heuristiky optimalizace nejsou ověřené na referenční sadě reálných měst;
návrhy křižovatek a parkovišť jsou koncepční. Směrový model vychází pouze z ručních
poznámek, nikoli z automatického čtení orientace dopravních značek.
Výchozí registry palet byly ověřeny proti lokálním zdrojům Road Builderu 0.4.1
a Dejvax Road Signs; společný herní test obou cizích modů není součástí tohoto běhu.
Export je zdokumentovaný kontrakt. Import v Road Builderu 0.4.1 zde nebyl přidán
ani tvrzen jako funkční. Připojení k veřejnému vanilla serveru nebylo testováno;
čistě klientský režim ověřuje, že vůbec neregistruje item ani vanilla náhražku.
