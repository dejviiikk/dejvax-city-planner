# Dejvax City Planner — 0.4.2 BETA

**Better World Analysis · World Scanner + Road Planning + City Optimization**
pro **Minecraft 26.3, Fabric a Java 25**.
Klientský mod postupně čte dostupný svět, sestavuje barevnou 2D mapu a navrhuje
základní rozložení města. Výsledky můžeš prohlížet, ručně opravit a uložit.
Produkční kód nemění bloky, negeneruje chunky ani neposílá příkazy serveru.

## Instalace

1. Nainstaluj Minecraft **26.3**, Java **25** a Fabric Loader **0.20.1 nebo novější**.
2. Do `mods` vlož Fabric API **0.170.0+26.3 nebo novější pro 26.3**.
3. Přidej `dejvax-city-planner-0.4.2-beta.jar` z `build/libs` a odeber starší JAR City Planneru.
   Soubor s příponou `-sources.jar` slouží vývojářům.
4. Vstup do světa a stiskni **M**. Hlavní mod se instaluje pouze na klienta a otevře přímo hlavní mapu.

## Better World Analysis — nové ve 0.4.2

Analýza upřednostňuje doloženou souvislou geometrii před jednotlivými bloky.
Značení se spojí s vozovkou; parkoviště vyžaduje kompaktní plochu a opakovaný
vzor. Budovy potřebují souvislý půdorys i stavební indicie ve výšce. Chodníky
a úzké příjezdy se posuzují vůči silnicím a budovám. Ploty a jejich známé
uzavřené pozemky chrání plánovač samostatně od ručních ochran.

Slepé konce stejné silnice se seskupují a chybějící data se neposuzují jako
volný terén. Běžná travnatá krajina už nevytváří množství malých rozvojových
ploch ani automatickou poptávku po parkování. Návrhy se řadí podle přínosu pro
síť, dostupného prostoru, kolizí, terénních úprav a ověřené délky. Zkratky musí
prokazatelně zkrátit současnou cestu po silničním grafu.

Výsledky projdou skutečným ověřením prostorového návrhu, odstraněním překryvů
a prahem kvality. Jednoduchá mapa ukáže nejvýše **3 nejlepší doporučení**,
pokročilý přehled nejvýše **5**. Pokud nic kvalitního nezbude, seznam zůstane
prázdný. Vysvětlení je dostupné také najetím na doporučení; kliknutí otevře
stávající prostorový náhled. UI, updater, CZ/EN, starší průzkumy a volitelný
tablet zůstávají zachované. Nové analýze a jejím omezením se věnuje
[docs/better-world-analysis.md](docs/better-world-analysis.md).

## Jednoduché rozhraní z 0.4.1

**M** i fyzický tablet otevřou přímo mapu s akcemi **Analyzovat okolí**,
**Doporučení** a **Moje město**. Nastavení je pod malým ozubeným kolem.
Výchozí průzkum má **512 × 512 bloků kolem hráče**, bez označování bodů.
Po skenování se výsledky a nejvýše tři doporučení připraví automaticky.
Kliknutí na doporučení zvýrazní návrh přímo ve světě a vrátí tě do hry.

Mapa používá zelený terén, modrou vodu, tmavé silnice a světlé budovy.
Ukazuje legendu a polohu hráče; kolečko přibližuje, tažení posouvá a pravé
tlačítko obnoví celou oblast. Souřadnice, chunky, malé rozvojové plochy
ani interní značky se ve výchozím režimu nezobrazují.

**Pokrytí** znamená skutečně přečtenou plochu. Dokončená kontrola oblasti
neznamená 100% pokrytí: klient nemůže číst nenačtené serverové chunky.
Pokračuj v průzkumu světa; nové dostupné chunky se automaticky doplní do
stejného průzkumu. Můžeš také použít **Pokračovat ve skenu**. Ruční opravy
a původní nasnímaná data zůstávají zachované, i když se původní chunky odpojí.

Pod **ozubené kolo → Pokročilý režim** najdeš dosavadní editor a technické
vrstvy, vlastní oblast, plánování tras A/B, JSON export a další expertní funkce.
UI i analytické zprávy mají české a anglické lokalizační klíče.
Updater a uložené průzkumy v1/v2/v3 zůstávají kompatibilní.

Podrobnosti vydání: [0.4.2 BETA](RELEASE_NOTES_0.4.2.md).
Skutečné herní screenshoty: [ověření](VERIFICATION.md).

### Dva režimy instalace

| Režim | Klient | Server | Otevření |
| --- | --- | --- | --- |
| Čistě klientské plánování | `dejvax-city-planner-0.4.2-beta.jar` + Fabric API | Bez City Planneru; může být vanilla | Klávesa M. Žádný nový item se neregistruje. |
| Skutečný tabletový item | Hlavní mod + `dejvax-city-planner-tablet-0.4.2-beta.jar` + Fabric API | Tabletový doplněk + Fabric API | Pravým tlačítkem tabletu nebo M. |

Volitelný doplněk má přesné ID `dejvax_city_planner_tablet`, univerzální prostředí
a vlastní společnou registraci itemu `dejvax_city_planner_tablet:planning_tablet`.
Na server neinstaluj hlavní klientský plánovač; potřebuje jen tabletový doplněk.
Item má původní 32×32 pixelovou texturu, CZ/EN název a vlastní kreativní kategorii
**Dejvax City Planner**. Není přidaný do vanilla kategorií. V kreativním světě si
ho vezmi z vlastní kategorie; recept ani povinný příkaz nejsou součástí 0.4.2.

Doplněk instaluj vždy na klienta i server. Dostupnost skutečného tabletu je
ověřená deklarovaným síťovým kanálem serveru. Bez něj se tablet nenabízí v jeho
kreativní kategorii a klientská obsluha item nepoužije. Pro vanilla server používej
čistě klientský hlavní JAR bez doplňku; mod nevytváří falešný item s vanilla ID.
V singleplayeru doplněk automaticky obslouží integrovaný server.

### Průjezdní body, schválení a Road Builder

V **Plánování silnic** nastav A/B, potom **+ Via** a klikni do mapy. Lze zadat až
16 průjezdních bodů, které všechny alternativy musí navštívit v pořadí zadání.
**Smazat Via** odstraní celou sadu. Změna průjezdních bodů vyžaduje nový výpočet.
Jednotlivé varianty dál porovnávej podle délky, sklonu, zásahu a výškového profilu.
Každý úsek respektuje překážky a nastavené ochrany. Tečná návaznost v průjezdním
bodě není zaručená; dopady překrývajících se úseků mohou být započtené opakovaně.

**Schválit / JSON** u varianty nebo průchodného návrhu rekonstrukce uloží místní
plánovací záznam a automaticky exportuje JSON. **Schválené návrhy / JSON** v tabletu
ukazují dřívější záznamy aktuálního světa a dimenze a umožňují opakovaný export.
Schválení je plánovací rozhodnutí, **nikoli povolení k demolici**.
V nastavení silnic lze zadat volitelný registry ID materiálu pro export,
např. `dejvax_road_builder:asphalt_dark`.

Export obsahuje verzovaný formát, identitu světa, dimenzi, souřadnice celé trasy,
šířku, výšku, průjezdní body a volitelný materiálový profil. Rekonstrukce mají
samostatný seznam buněk před/po, nikoli nepravou trasu. Viz
[specifikace JSON v1](docs/road-builder-plan-v1.md).
Soubory jsou v `dejvax-city-planner/exports`, historie v `dejvax-city-planner/approved`.
**Road Builder 0.4.1 zatím tento formát automaticky neimportuje**; jde o připravený
interoperabilní kontrakt, žádné automatické volání stavebních operací.

### Palety a aktualizace

V **Palety bloků** lze zadat přesné registry ID, vybrat kategorii a přidat/odebrat
ho. Také lze upravit `config/dejvax-city-planner-palettes.json` a znovu jej načíst.
Výchozí palety jsou ověřené proti skutečným registrům **Dejvax Road Builderu 0.4.1**
a **Dejvax Road Signs**: `dejvax_road_builder:*` a `dejvaxroadsigns:*`, nikoli názvy
odvozené z repozitáře. Používají přesný seznam ID, bez namespace wildcardů.
Změny platí pro další sken; rozpracovaný sken má neměnnou kopii palety.
Viz [dokumentace palet](docs/block-palettes.md). Ruční opravy klasifikace zůstávají dostupné.

**Aktualizace** používají veřejné API webu a pravidla Fabric verzí i kompatibility.
Kontrola probíhá asynchronně, upozorní nejvýše jednou za relaci a nabídne klikatelné
**Download update / Changelog**. V menu lze automatické kontroly i oznámení vypnout.
Instalace je vždy ruční; žádné AI služby ani automatické přepisování JARů.
Podrobnosti v [update checkeru](docs/update-checker.md).

0.4.2 dál čte průzkumy v1/v2/v3 bez migrace. Historie a JSON jsou zvláštní soubory.

## Vlastní průzkum v pokročilém režimu

- **M → ozubené kolo → Pokročilý režim** otevře technický editor.
  Pro běžný průzkum stačí **M → Analyzovat okolí**. Klávesy lze změnit v nastavení ovládání.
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
Pro doplnění chybějící oblasti ji navštiv: nově dostupné chunky se automaticky
doplní do stejného průzkumu. Jednoduchá mapa také nabízí pokračování skenu.
Samostatné průzkumy různých oblastí se vzájemně neslučují.

## Mapa a opravy v pokročilém režimu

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
  Před odchodem ze světa průzkum ulož; automatické ukládání není zapnuté.
  Načtený částečný průzkum lze doplňovat při dalším průzkumu oblasti.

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
./gradlew.bat runClientGameTest -PwithTablet
```

Na Linuxu/macOS použij `./gradlew`. `build` spouští samostatné JUnit testy jádra
a vytvoří hlavní distribuční JAR, zdrojový JAR a volitelný tabletový JAR.
`-PwithTablet` přidává doplněk do vývojového klienta a herních testů.
`runClientGameTest` spustí skutečný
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

## Intelligent Road Planning — nové ve 0.2.0

Po dokončení nebo načtení průzkumu se na samostatném vlákně automaticky analyzuje
rozpoznaná silniční síť. V mapě otevři **Plánování silnic**.

1. Přehled ukazuje počet samostatných sítí, slepé konce, pokračování mimo nasnímaná
   data, izolovanou zástavbu a rozvojové plochy. **Analýza / místa** otevře seznam
   souřadnic; výběr místa ho přiblíží na mapě.
2. Vyber automatický tip na propojení, nebo použij **Bod A** a **Bod B**.
   Každé tlačítko tě vrátí na mapu, kde klikneš na příslušný konec trasy.
3. V **Nastavení** zadej maximální sklon **0–100 %**, lichou šířku **1–15 bloků**,
   vyhýbání budovám, povolení mostů, ochranu lesa a preferenci rovnějšího nebo
   přirozenějšího vedení. Výchozí hodnoty: 25 %, šířka 3, budovy a les chráněné,
   mosty zakázané. U okraje průzkumu musí zbývat prostor pro celou šířku silnice.
4. **3 varianty** spustí hledání. **Zrušit výpočet** ukončí práci bez změny světa.
   Přehled vypíše délku, maximální sklon, orientační množství terénních úprav
   a počty dotčených buněk budov, lesa a vody. Na dostatečně vysoké obrazovce
   zobrazí také barevný výškový profil.
5. Kliknutím na variantu zobrazíš jen ji; **Všechny varianty** obnoví společný
   náhled. **Mapa: zap/vyp** a **Svět: zap/vyp** ovládají oba náhledy samostatně.
   Zavři mapu klávesou Esc a projdi návrh přímo ve světě.

| Varianta | Barva | Co optimalizuje |
| --- | --- | --- |
| Nejkratší | Oranžová | Délku průchodné trasy v prohledávané mřížce. |
| Šetrná k terénu | Tyrkysová | Délku s vysokou penalizací odhadovaných zemních úprav a přechodů vody. |
| Šetrná k zástavbě | Fialová | Délku s vysokou penalizací zásahu a blízkosti budov, dále lesa a zemních úprav. |

Všechny varianty dodržují zapnuté zákazy. Pokud je vyhýbání budovám vypnuté,
nejkratší varianta může navrhnout zásah do stavby a počet dotčených buněk ho ukáže.
Nic tím nedemoluje. Na jednoduchém terénu mohou varianty vést stejnou cestou;
algoritmus nevynucuje umělé objížďky. Při překryvu se na mapě vykreslí barva
pozdější varianty; pro porovnání vyber jednotlivou variantu.

### Ochrana vybraných pozemků

Na mapě vyber objekt → **Detail / oprava** → **Chránit pozemek**.
Chráněná plocha má červené šrafování a je vždy neprůchodná pro celou šířku návrhu,
i při vypnuté ochraně budov a lesa. Ochrana se vztahuje na celý původní souvislý
objekt, nikoli libovolný ručně kreslený polygon; rozsah ověř na mapě. Stejnou cestou
ji lze zrušit. **Uložit** zachová ochranu v průzkumu. Verze 0.3.0 načte staré
průzkumy 0.1.0 i 0.2.0; nově uložený formát v3 se ve starších modech již neotevře.

Změna klasifikace nebo ochrany zneplatní staré návrhy a znovu spočítá analýzu.
Nový průzkum, načtení jiného průzkumu, změna dimenze a odpojení odstraní staré
trasy. Vypočtené trasy a nastavení plánování jsou zatím pouze v paměti relace;
do souboru se ukládá průzkum, ruční klasifikace a ochrana pozemků.

### Jak číst výsledky plánování

- Silniční sítě jsou sousedící rozpoznané plochy silnic a parkovišť s rozdílem
  sousedních výšek nejvýše jeden blok. Nejde o simulaci provozu nebo pruhů.
- Slepé konce vycházejí ze ztenčených os vozovek. Konce u okraje nebo chybějících
  dat jsou vedené odděleně. Značky v mapě: červený bod = slepý konec,
  zelené `+` = rozvojová plocha, oranžové `!` = izolovaná zástavba.
- Rozvojová plocha má celou známou nechráněnou geometrii: 64–4096 buněk,
  oba rozměry alespoň 8 bloků, výškový rozsah nejvýše 2 bloky a kontakt se silnicí.
  Nesmí se dotýkat hranice průzkumu nebo neznámých dat. Budově chybí přístup,
  pokud nemá rozpoznaný chodník či příjezd napojený na známou silniční síť.
- Silniční přehled nabízí nejvýše 5 prostorově odlišených kandidátů. Optimalizace
  před zveřejněním ověřuje celý návrh s výchozími ochranami a hodnotí jeho přínos
  a náklady; jednoduchá mapa ukáže nejvýše 3. Změněná pravidla při ručním plánování
  mohou vyžadovat nové ověření. Bez kvalitního výsledku se žádný tip nevytvoří.
- Hledání používá osm směrů a úseky délky 1 nebo 4 buněk. Výšky mezi konci úseku
  se lineárně interpolují, takže lze navrhnout například rampu s převýšením jednoho
  bloku na čtyřech blocích délky (25 %). Mimo vodu je cut/fill omezen na 4 bloky.
- Průchodnost kontroluje konzervativní čtvercovou obálku kolem každého bodu osy,
  včetně rohů diagonálních průchodů. Neprozkoumanými daty neprochází žádná varianta.
- Terénní a stavební varianta používají vážené náklady, neslibují globální minimum
  zemních prací nebo demolic. Preference tvaru mění penalizaci zatáček těchto dvou
  variant; nejkratší nadále minimalizuje délku. Návrhy jsou lomené čáry, nikoli spline.
- Světový náhled tvoří klientské barevné čáry osy a okrajů, viditelné i skrz terén,
  do vzdálenosti 256 bloků. Nejsou to bloky ani stavební příkazy.
- Most znamená povolený koncepční přechod vodní plochy v navržené výšce. Alfa
  neověřuje hloubku, podpěry, plavební výšku, únosnost ani projekt mostní konstrukce.
- Plánuje se nad uloženým výškovým povrchem. Více pater, tunely, převisy, koruny
  stromů a chybně klasifikované objekty mohou návrh zkreslit. Po změně města znovu skenuj.

Plánování má limit 400 000 rozvinutých stavů a 800 000 čekajících stavů na variantu.
Při dosažení limitu nabídne zkrácení trasy nebo menší oblast. Neúspěšné hledání
není automatickým povolením porušit ochrany. Údaje z mapy jsou návrhová pomůcka,
nikoli záruka stavební proveditelnosti.

## Existing City Optimization — nové ve 0.3.0 BETA

Po dokončení nebo načtení průzkumu otevři **Optimalizace města** v pravém panelu
mapy. Analýza běží na vlastním vlákně a nabídne nálezy s místem, důvodem,
navrhovaným řešením a potřebnými změnami. Seznam lze stránkovat a filtrovat podle
typu problému. **Přepočítat** obnoví analýzu, **Zrušit výpočet** ji přeruší.

| Nález | Jak vzniká a co nabídne |
| --- | --- |
| Špatně napojená silnice | Výškově přerušené sousední vozovky nebo slepý konec s dlouhou cestou k blízkému úseku; prostor přestavby napojení nebo nové propojení. |
| Zbytečná objížďka | Existující vzdálenost po silničním grafu překročí nastavený násobek přímé vzdálenosti; kandidát spojovací ulice. |
| Nevyužitý pozemek | Dostatečně velká nechráněná volná plocha bez rozpoznaného parkoviště do 24 bloků; koncepční parkovací plocha. Potřeba parkování není měřená. |
| Příliš úzká komunikace | Odhad příčné šířky na ztenčené ose nesplní pravidlo; rozšíření koridoru kolem stávající osy. |
| Nevhodná křižovatka | Příliš blízká větvení nebo úzké příjezdy; koncepční prostor přestavby. Rozhled, přednost a kapacita vyžadují ruční posouzení. |
| Nenavazující chodníky | Blízké konce různých chodníkových komponent nejsou propojené; nová pěší trasa. |
| Izolovaná budova | U půdorysu chybí rozpoznaná komunikace napojená na silnici v limitu pěších kroků; přístupová cesta k okraji budovy. |
| Chybějící spojení | Blízké oddělené silniční komponenty; nová spojovací ulice. |
| Jednosměrné omezení | Ručně označený směr znemožní nebo výrazně prodlouží zpětnou cestu; návrh prověřit obrácení směru s výslovným upozorněním na opačný směr. |

### Detail a porovnání před / po

Kliknutím na návrh se na pracovním vlákně prověří řešení. Spojovací ulice,
napojení slepého konce a pěší přístupy hledají trasu se sklonem a ochranami
z plánovače 0.2.0. Silnice používá minimální šířku z pravidel optimalizace;
chodníky a přístupy mají v této verzi šířku jeden blok.
Rozšíření, křižovatka a parkoviště mají koncepční plošný náhled.

Detail obsahuje:

- Důvod nálezu a seznam potřebných změn.
- Počet dotčených buněk a změn povrchu / dopravní poznámky.
- Dotčené buňky budov, lesa, vody, ochran, neznámých a chybějících dat.
- Orientační plošný odhad zemních úprav a tam, kde to dává smysl, vzdálenost před a po.
- Důvod neúspěšného hledání, kolize a omezení návrhu.

Kolečkem posouvej dlouhý detail. **Před** obnoví nasnímaný povrch, **Po** zobrazí
navržené povrchy nebo obrácené směrové šipky. **Mapa / náhled** přiblíží místo na
mapě. Zavřením mapy lze porovnat obě varianty i ve světě: původní dotčený prostor
má oranžové obrysy, navržený stav zelené, kolizní návrh červené. Světový náhled je
vzorkovaný nejvýše na 3000 buněk do 256 bloků; není to změna terénu.
Při aktivním náhledu optimalizace se skryje překrývající náhled nových silnic.

**Export návrhu** zapíše Markdown do knihovny průzkumu: důvod, potřebné změny,
dopad a tabulku před/po včetně směrových poznámek. Tabulka je omezena na prvních
1000 buněk, celkové metriky zahrnují celý návrh. Exportované návrhy se automaticky
nenačítají zpět. **Skrýt náhled** vypne zvýraznění na mapě i ve světě.

### Pravidla optimalizace

Tlačítko **Pravidla** umožňuje změnit:

- Minimální šířku silnice: lichá 1–15 bloků, výchozí **5**.
- Prahový poměr objížďky: 1.2–10, výchozí **1.8×**.
- Maximální mezeru mezi kandidáty propojení: 3–64 bloků, výchozí **32**.
- Limit rozpoznaného přístupu k budově: 2–64 kroků, výchozí **12**.
- Minimální plochu koncepčního parkoviště: 16–4096 buněk, výchozí **24**.
- Minimální rozestup křižovatek: 3–32 bloků, výchozí **8**.

Změna pravidel přepočítá nálezy. Sklon, mosty a ochrana budov / lesa se přebírají
z **Plánování silnic → Nastavení**. Chráněné pozemky jsou vždy označené za kolizi.
Náhled kolizního plošného záměru lze prohlédnout, ale detail ho neoznačí jako
průchodný podle nastavených ochran. Nenalezená trasa nemá uměle vytvořený koridor.

### Jednosměrky a dopravní poznámky

**Jednosměrky** otevřou ruční označení obdélníku dvěma rohy. Poznámka se použije
jen na rozpoznané silnice a parkoviště uvnitř obdélníku. Vyber východ (+X), jih
(+Z), západ (-X), sever (-Z) nebo neurčeno / obousměrně.
Směr je nutné ověřit ručně; mod ho nevyvozuje ze vzhledu asfaltu ani z orientace
značek. Poznámka nemění značky, bloky ani provoz skutečného světa.

Analyzátor jednosměrek porovnává dosažitelnost v orientovaném buněčném grafu.
Obrácení může zkrátit jednu cestu a zhoršit opačnou; není automatickým doporučením
měnit dopravní režim. Šipky v mapě a náhledu slouží k posouzení této alternativy.
U pravoúhlého označení více pruhů nejsou modelované změny pruhu ani odbočovací pruhy.

**Uložit** v hlavní mapě zachová poznámky ve formátu v3. Starší v1 a v2 se načtou
bez jednosměrných poznámek. Ruční překlasifikování silniční buňky na nesilniční
typ její směrovou poznámku odstraní. Pravidla, nálezy a aktivní náhled jsou pouze
v paměti relace; změna průzkumu, klasifikace, ochrany nebo dimenze zneplatní staré výsledky.

### Rozsah BETA

Výsledky jsou geometrické kandidáty podle kvality průzkumu, nikoli dopravní
prognóza, kompletní stavební projekt nebo důkaz, že byly nalezeny všechny vady.
Šířka je měřená v osách mapy a diagonální komunikace může být podhodnocená.
Analýza objížděk vzorkuje nejvýše 64 míst, chodníkové mezery prvních 128 konců
a výběr ověří nejvýše 24 kandidátů. Zveřejní nejvýše 5 kvalitních prostorově
odlišených výsledků napříč typy, jednoduchá mapa nejvýše 3.
Hranice mapy a chybějící chunky mohou skrývat skutečné spojení.
Vchody, patra nad sebou, dopravní intenzity, rozhled a poptávka po parkování
nejsou součástí tohoto modelu. Po změně města znovu skenuj.

**Verze 0.3.0 nemá realizační režim. Žádné tlačítko nebourá ani nestaví bloky.**
Náhled Po, export a uložení dopravní poznámky nejsou potvrzením demolice.

Projekt není oficiálním produktem Mojang ani Microsoftu a není jimi schválen.
