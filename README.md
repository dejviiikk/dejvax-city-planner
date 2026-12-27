# Dejvax City Planner — 0.1.0 ALPHA

**Advanced World Scanner** pro **Minecraft 26.3, Fabric a Java 25**.
Klientský mod postupně čte dostupný svět, sestavuje barevnou 2D mapu a navrhuje
základní rozložení města. Výsledky můžeš prohlížet, ručně opravit a uložit.
Produkční kód nemění bloky, negeneruje chunky ani neposílá příkazy serveru.

## Instalace

1. Nainstaluj Minecraft **26.3**, Java **25** a Fabric Loader **0.20.1 nebo novější**.
2. Do `mods` vlož Fabric API **0.170.0+26.3 nebo novější pro 26.3**.
3. Přidej `dejvax-city-planner-0.1.0-alpha.jar` z `build/libs`.
   Soubor s příponou `-sources.jar` slouží vývojářům.
4. Vstup do světa a stiskni **M**. Mod se instaluje pouze na klienta.

## První průzkum

- **M** otevře mapu. Klávesy lze změnit v nastavení ovládání.
- **[** nastaví první roh oblasti, **]** druhý. Použije se zaměřený blok;
  když na blok nemíříš, použije se pozice hráče. Výškový rozsah se zadává samostatně.
- V **Nový sken** zvol režim **dva body**, nebo **rozměry** od prvního rohu směrem +X/+Z.
  Souřadnice druhého bodu jsou zahrnuté do oblasti. Obrácené rohy se automaticky seřadí.
- Předvolby **128**, **256** a **512** nastaví čtvercovou oblast v blocích.
  Vlastní šířka i délka mohou být **1–512**. Zadej také minimální a maximální Y v rozsahu dimenze.
- **Spustit sken** zahájí práci. **Pauza / Pokračovat** ovládá průběh,
  **Ukončit** zachová dosud načtenou část pro případné uložení.

Sken čte jen **chunky aktuálně načtené klientem**. Ani v singleplayeru neotevírá
regionové soubory světa a nevyžaduje načtení vzdálených chunků. Na serveru má
přístup pouze k datům, která server klientovi poslal. Šachovnice označuje chybějící
data; není důkazem, že chunk ještě nikdy nebyl vygenerovaný.
Tlačítko **Chunky** zobrazí jejich souřadnice a umožní **export CSV**.
Pro doplnění chybějící oblasti ji navštiv a spusť nový průzkum. Alfa zatím
neslučuje několik průzkumů do jedné mapy.

## Mapa a opravy

- Kolečko přibližuje kolem kurzoru, tažení levým tlačítkem posouvá mapu.
- Kliknutí vybere bod a zvýrazní hranice jeho objektu. Pravé tlačítko obnoví celou mapu.
- **Vrstvy** zapínají a vypínají jednotlivé typy. Barvy jsou vidět také na mapě.
- **Mapa: objekty / výšky** přepíná klasifikaci a výškový gradient.
- Pravý panel ukazuje souřadnice, výšku nejvyššího nalezeného bloku,
  povrchový blok, jistotu pravidla a plochu objektu.
- **Detail / oprava** nabídne celý detail, změnu typu souvislé plochy
  a obnovení všech automatických odhadů. Úprava mění pouze mapu.
- **Uložit** uloží dokončený nebo ukončený průzkum včetně oprav.
  **Uložené** umožňuje načíst dřívější průzkum aktuálního světa a dimenze.
  Před odchodem ze světa průzkum ulož; automatické ukládání ani obnovení rozepsaného skenu není v alfě.

Data jsou v `<herní složka>/dejvax-city-planner/surveys/<identifikátor>/`.
Identifikátor odděluje lokální světy podle umístění save, servery podle adresy
a všechny dimenze. Přesunutí save nebo změna adresy serveru vytvoří jinou knihovnu.
Na disk se ukládají komprimované soubory `.dcp.gz`; export neprozkoumaných chunků je `.csv`.
Soubory se čtou a zapisují na samostatném vlákně; ukládání používá dočasný soubor
a pokud to systém podporuje, atomickou náhradu.

## Co alfa rozpoznává

| Vrstva | Použitá vodítka a omezení |
| --- | --- |
| Silnice | Vybrané tmavé materiály, plošná návaznost; černý beton má sám o sobě nízkou jistotu. |
| Chodníky | Kamenné desky / schody; také ověřený blok chodníku ze Saro’s Road Signs. |
| Budovy / půdorysy | Opakovaná stavební vodítka ve sloupci: sklo, cihly, prkna, dveře. Půdorys je projekce rozpoznané plochy. |
| Parkoviště | Širší plochá zpevněná plocha v okolí bílého / žlutého betonového značení. |
| Zemědělské plochy | Ornice a bloky plodin. |
| Stromy / les | Listí a kmeny podle vanilla tagů; jde o společnou vegetační vrstvu. |
| Řeky / jezera | Voda na povrchu. Alfa je zatím nerozlišuje na dva samostatné typy. |
| Kopce / údolí | Lokální výškové extrémy volného terénu vůči okolí 7 × 7; podrobnější reliéf poskytuje výšková mapa. |
| Volné pozemky | Povrch trávy, hlíny, písku či štěrku. Stavební vhodnost se zatím neposuzuje. |
| Dopravní značky | Volitelná integrace podle identifikátorů bloků; viz níže. |

**Nejde o spolehlivou sémantickou rekonstrukci města.** Jistota je orientační
skóre pravidla, nikoli statisticky ověřená pravděpodobnost. Neobvyklé materiály,
podzemní stavby, mosty a více pater nad sebou mohou být vyhodnocené chybně.
Mapa má jednu buňku na sloupec X/Z a jednu hlavní kategorii. Automatické objekty
jsou plochy stejného typu spojené stranami; sousedící budovy mohou splynout.
Ruční oprava zachová hranice původního objektu, nespojuje automaticky sousední objekty.

### Road Signs

Ověřené názvy bloků pocházejí ze **Saro’s Road Signs 4.22 pro Fabric 26.3**
([projekt](https://modrinth.com/mod/saros-road-signs)). Rozpoznávání podporuje namespace
`saros_road_signs_mod`, značky včetně `schild_30` a `stopp_schild`, semafory,
asfalt a `gehweg`; sloupky ani řídicí jednotky nepovažuje za značky.
Základní odhad existuje také pro namespace `roadsigns`, `road_signs`, `roadstuff`
s názvy obsahujícími `sign` nebo `traffic`.
Mod je volitelný a není přibalený. Ověření identifikátorů a unit testy nenahrazují
herní test s konkrétně nainstalovaným Road Signs; ten zatím nebyl proveden.

## Vývoj a ověření

Gradle Wrapper je součástí repozitáře. Nastav `JAVA_HOME` na **JDK 25**:

```powershell
./gradlew.bat build
./gradlew.bat runClientGameTest
./gradlew.bat runClient
```

Na Linuxu/macOS použij `./gradlew`. `build` spouští samostatné JUnit testy jádra
a vytvoří distribuční JAR i zdrojový JAR. `runClientGameTest` spustí skutečný
klient a vlastní dočasný svět, připraví testovací bloky a ověří GUI, klasifikaci,
pauzu, zoom, detail, opravy, ukládání / načítání a neprozkoumané chunky.
Testovací příprava bloky mění výhradně v tomto dočasném světě.
Výsledky jsou v `build/reports/tests/test/`, screenshoty v
`build/run/clientGameTest/screenshots/`. Testovací mod se do distribučního JARu nezahrnuje.

Sken a analýza běží na klientském vlákně s kooperativním limitem přibližně
**2 ms nebo 8192 pracovních kroků na tick**. Kontrola času probíhá mezi kroky;
nejde o záruku přesné maximální latence. Práce se pozastaví i uprostřed sloupce.
Mapa používá texturu a během skenu se obnovuje nejvýše jednou za pět ticků.
Tvorba snímku, alokace polí a nahrání textury mají samostatnou režii.

Viz [ARCHITECTURE.md](ARCHITECTURE.md), [CHANGELOG.md](CHANGELOG.md)
a [VERIFICATION.md](VERIFICATION.md).

Projekt není oficiálním produktem Mojang ani Microsoftu a není jimi schválen.
