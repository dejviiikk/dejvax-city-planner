# Architektura 0.1.0 ALPHA

- `scan/ScanBounds`: normalizované, zahrnující hranice, validace rozměrů a výšek.
- `scan/WorldReader`: pouze dostupnost chunku a čtení bloku. Rozhraní nemá operaci zápisu.
- `client/MinecraftWorldReader`: čte `ClientChunkCache.getChunk(..., false)`;
  nikdy nevyžaduje vytvoření chunku. Popisy blokových stavů cachuje podle identity.
- `scan/ScanJob`: stavový automat `SCANNING → ANALYZING → COMPLETE`, s `PAUSED`
  a `CANCELLED`. Čte celý zadaný výškový interval po jednotlivých blocích;
  dostupnost chunku znovu ověřuje i po obnovení rozpracovaného sloupce.
- `scan/Classifier`: lokální pravidla a volitelná kompatibilita podle registry ID.
- `scan/ContextAnalyzer`: postupně upřesňuje klasifikaci podle okolních sloupců.
  Používá kopii původních kategorií, takže výsledek nezávisí na pořadí úprav.
- `scan/RegionAnalyzer`: postupný flood fill přes čtyři sousedy, bez rekurze.
  Ukládá plochu a osově zarovnaný obdélník každého objektu.
- `scan/Survey`: výšky, povrchy, odhady, jistoty, přepisy uživatele a chybějící chunky.
- `storage/SurveyStore`: verzovaný binární formát uvnitř gzip. Čtení ověřuje
  rozměry, ID kategorií, jistoty a souřadnice; nepoužívá Java deserializaci objektů.
- `client/CityPlannerClient`: klávesy, životní cyklus světa, časový rozpočet,
  asynchronní IO. Opožděný výsledek načítání nemůže nahradit mapu jiného světa.
- `client/*Screen`: nativní obrazovky Minecraftu 26.3 a textura mapy.
  GPU prostředky se uvolní při opuštění obrazovky.

Čtení světa probíhá výhradně na klientském vlákně. Vlákno pro soubory pracuje
s kopií průzkumu; nepřistupuje k živému světu ani k renderovacím objektům.
Odpojení nebo změna dimenze zruší a odstraní rozpracovaný průzkum z paměti.

Záměrně zde není síťový protokol, generování chunků, vlastní serverová komponenta,
automatické stavění ani zápis do regionových souborů. Budoucí čtení existujících
nenačtených chunků by vyžadovalo samostatně navrženou serverovou / offline vrstvu.
