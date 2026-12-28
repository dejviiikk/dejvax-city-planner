# 0.4.2 BETA — Better World Analysis

Minecraft Java **26.3** · Fabric Loader **0.20.1+** · Fabric API **0.170.0+26.3** · Java **25**

Vydání se zaměřuje na kvalitu rozpoznávání světa a doporučení. Zachovává
jednoduchou mapu z 0.4.1, ovládání přes **M**, updater, CZ/EN a volitelný tablet.

- Souvislé vozovky a jejich značení se vyhodnocují jako geometrický celek.
  Drobné materiálové ostrůvky už nezvyšují počet městských objektů.
- Parkoviště vyžaduje opakované značení a kompaktní plochý povrch. Řada pruhů
  nebo několik betonových bloků z běžné silnice parkoviště neudělá. Rozpoznává
  se i doložené jádro parkoviště připojeného k průběžné komunikaci.
- Budovy potřebují souvislý půdorys a opakované stavební indicie blízko povrchu.
  Chodníky a úzké příjezdy se posuzují v kontextu okolní zástavby a silnic.
  Rozpoznaný připojený příjezd brání falešnému hlášení izolované budovy.
- Ploty, zdi, branky a uzavřené oplocení chrání plánování. Odvozená ochrana
  nepřepisuje ruční poznámky. Voda, les, převýšení a neznámé chunky se kontrolují
  v celé šířce návrhu; neznámá mapa nikdy neznamená volný stavební prostor.
- Rozvojové parcely potřebují úplná data, souvislou využitelnou geometrii,
  rozumnou velikost, malý výškový rozsah a kontakt se silnicí. Otevřená krajina
  už není souborem automatických parcel. Samotná tráva nevytváří návrh parkoviště.
- Blízké konce stejné silnice se seskupují. Opačné, duplicitní a překrývající
  se návrhy se vyřazují. Zkratky uvnitř sítě musí ušetřit skutečnou cestu po grafu.
- Hodnocení zohledňuje přínos pro síť, velikost připojovaných částí, dostupný
  koridor, kolize, terénní úpravy, dotčenou plochu a ověřenou délku.
  Návrhy projdou kontrolou prostorového řešení před zobrazením.
- Výchozí mapa nabízí nejvýše **3 nejlepší doporučení**, pokročilý seznam
  nejvýše **5**. Nekvalitní výsledek se nenahrazuje umělým návrhem. Každý tip má
  vysvětlení, tooltip a prostorový náhled na mapě i ve světě.

**City Planner je plánovací mod. Sám nepokládá ani nebourá bloky.** Nevyžaduje
AI, povinné commandy ani serverovou součást hlavního modu.

**Instalace:** `dejvax-city-planner-0.4.2-beta.jar` patří pouze na klienta.
`dejvax-city-planner-tablet-0.4.2-beta.jar` je volitelný fyzický tablet a patří
na klienta i Fabric server s Fabric API. Bez doplňku funguje vše přes **M**.
JARy s `-sources` obsahují zdrojové kódy pro vývojáře. Odeber předchozí verze
modu; ověření souborů umožňuje přiložený `SHA256SUMS.txt`.

Průzkumy v1/v2/v3 a ruční opravy zůstávají podporované. Pro nové rozpoznání
celé starší mapy spusť nový průzkum; načtení nepřepisuje původní nasnímaná data.

Analýza zůstává konzervativní heuristikou nad jedním povrchem na sloupec.
Neověřuje vlastnictví, parkovací poptávku ani dopravní kapacitu a nemusí poznat
nestandardní materiály, více pater, tunely nebo neoznačené parkoviště. U připojených
parkovišť může vyznačit jen doložené jádro. Může odmítnout přímý koridor, i když by
existovala delší objížďka; ruční plánování A/B zůstává dostupné.

Podrobné podmínky rozpoznávání a omezení: [Better World Analysis](https://github.com/dejviiikk/dejvax-city-planner/blob/v0.4.2-beta/docs/better-world-analysis.md).
Regresní scénáře a ověření distribučních souborů uvádí přiložený `VERIFICATION.md`.
