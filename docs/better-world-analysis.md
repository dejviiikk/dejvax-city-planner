# Better World Analysis — 0.4.2 BETA

Minecraft 26.3 · Fabric · Java 25. Pravidlová geometrická analýza bez AI, commandů
a změn bloků. Jednoduchá mapa z 0.4.1 zůstává hlavním rozhraním.

## Rozpoznávání

- `Classifier` dává pouze počáteční odhad materiálu. Budova vyžaduje nejméně tři
  stavební indicie ve sloupci do osmi bloků pod povrchem a podporu sousedních
  sloupců v `ContextAnalyzer`. Tráva nad pohřbenou konstrukcí není budova.
  Samostatný průchod souvislého střešního materiálu doplní půdorys duté místnosti:
  vyžaduje nejméně osm doložených stavebních sloupců, alespoň 12% oporu v těchto
  sloupcích, výškový rozsah vůči počáteční buňce do dvou bloků a nejvýše 4096 buněk.
  Samotná prkenná plošina bez stěn se budovou nestane.
- Kontext používá neměnnou kopii původních kategorií: nově odhadnutá silnice
  nemůže sama vytvářet další důkazy. Souvislé vozovky zvedají jistotu; osamocené
  kusy asfaltu a stavební sloupky zůstávají neurčitými buňkami.
- Bílé a žluté značení uvnitř vozovky se spojí s jejím povrchem. Samotné dva
  bloky značení ani jediná řada pruhů nejsou důkazem parkoviště. Parkovací odhad
  vyžaduje plochou kompaktní zpevněnou geometrii a opakování značení ve dvou
  směrech. Lokální test samostatných malovaných prvků rozezná i jádro parkoviště
  připojeného k průběžné silnici. Jistota tohoto odhadu je 65/100.
- Chodníkový materiál potřebuje souvislost a sousední vozovku. Úzký zpevněný
  příjezd u souvislé budovy se sleduje k větvení veřejné komunikace; nenavrhuje se
  automaticky rozšíření celého soukromého příjezdu. Napojený rozpoznaný chodník
  nebo příjezd zpřístupňuje budovu i při délce přes 12 bloků.
- Ploty, branky, zdi a železné mříže tvoří konzervativní bariéry. `SiteConstraints`
  odvozuje uzavřený vnitřek oplocení odděleně od ručních ochran. Odvozená maska se
  nepřepisuje do uživatelových poznámek; po načtení se znovu vypočte. Neznámá buňka
  uvnitř oplocení brání tvrzení, že vnitřek je kompletně prozkoumaný uzavřený pozemek.
  Samotné známé ploty jsou i tehdy překážkou. Branka není automatický souhlas s trasou.
- Voda a vegetace používají skutečné klientské fluidní/blokové tagy. Prudký lokální
  reliéf je označen zvlášť a návrhy navíc kontrolují uložené výšky celého koridoru.
- `RegionAnalyzer` zachovává všechny nasnímané buňky, ale nepočítá malé ostrůvky
  jako objekty: budovy od 9 buněk, terénní oblasti od 16, ostatní oblasti od 4.
  Dopravní značky mohou mít jedinou buňku. Nezapočítaná buňka stále umožňuje ruční
  opravu. Silnice a chodníky se nespojí přes výškový skok větší než jeden blok.

## Parcely a síť

`LAND` na mapě znamená materiál terénu, nikoliv stavební povolení. Rozvojová
parcela musí být jedna celá známá souvislá plocha, mít 64–4096 buněk, oba rozměry
nejméně 8 bloků, alespoň 55% vyplnění obálky, výškový rozsah nejvýše 2 bloky
a alespoň čtyři sousedství s rozpoznanou vozovkou. Nesmí zasahovat ochranu,
oplocení, hranici průzkumu nebo neznámou buňku. Povrch se již nedělí na množství
malých výškových segmentů, které by se pak vydávaly za samostatné parcely.

Silniční síť ignoruje slabé automatické materiálové odhady pod 55/100; ruční
opravy mají přednost. Starší data bez uložené jistoty jsou dál čitelná.
Blízké konce stejné komponenty se seskupují v okruhu 6 bloků pomocí prostorových
bucketů. Detekce neznámého pokračování počítá i se šířkou vozovky před ztenčením.
Neznámé chunky se nikdy nezmění na volnou plochu.

## Doporučení

Spojení různých sítí se hodnotí podle velikosti zpřístupněných komponent,
délky, známého volného koridoru a terénních úprav. Zkratka uvnitř stejné sítě
musí mít změřenou současnou délku po grafu a po ověření ušetřit alespoň 8 bloků.
U izolované budovy se vyžaduje skutečný souvislý půdorys a chybějící rozpoznaný
přístup. Pouhá přítomnost volné trávy již nevytváří poptávku po parkovišti.

Předběžný konzervativní koridor odmítá neznámá data, ochrany, budovy, les,
vodu, zemědělskou plochu, prudký reliéf a nepřiměřené převýšení. U nejvýše 24
kandidátů se potom prověří celý prostorový návrh skutečným plánovačem s výchozími
ochranami. Plošné návrhy projdou kontrolou kolizí také. Skóre zohledňuje ověřenou
délku, odhad úprav terénu a dotčenou plochu. Skóre není statistická pravděpodobnost
ani dopravní prognóza. Slabé výsledky pod interním prahem se zahodí.

V seznamu zůstane nejvýše 5 prostorově odlišených kvalitních návrhů, jednoduchá
mapa ukáže nejvýše 3. Odstraňují se opačné dvojice, blízké varianty i překrývající
se koridory a plochy. Prázdný výsledek je platný. Každé doporučení má lidské
vysvětlení, tooltip v jednoduché mapě a ověřený mapový/světový náhled.

## Kompatibilita a hranice

Uložené průzkumy v1/v2/v3, opravy, ochrany, updater, CZ/EN, client-only režim
a volitelný tablet zůstávají podporované. Nové kategorie jsou připojeny na konec
číselníku, aby se neposunuly staré identifikátory. Původní nasnímané materiály se
při načtení nepřepisují; pro nové rozpoznání celé starší mapy spusť nový průzkum.

Model používá jeden povrch na sloupec, neumí spolehlivě oddělit více podlaží,
mosty a tunely, zjistit právní vlastnictví ani měřit dopravní či parkovací poptávku.
Neoznačené parkoviště nebo nestandardní materiály mohou zůstat neurčité. U připojeného
parkoviště může být rozpoznáno pouze bezpečně doložené jádro. Jednobuněčný příjezd
se odhaduje konzervativně; širší soukromé cesty mohou zůstat běžnou vozovkou.
Předběžný přímý koridor může odmítnout propojení, pro které by existovala delší
objížďka. Ruční plánování A/B pro takové posouzení zůstává dostupné.

`BetterWorldAnalysisTest` a `BetterAnalysisClientTest` obsahují regresní scénáře.
Přesné výsledky vydání uvádí `VERIFICATION.md`.
