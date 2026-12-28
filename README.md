# Dejvax Terrain Tools — 0.2.0 ALPHA

**Terrain Toolbox · Smart Terraforming · [machihatten.me](https://machihatten.me)**

Nástroje pro **Minecraft Java 26.3**, **Fabric** a **Javu 25**. Terén upravujete
samostatnými předměty a grafickým toolboxem, bez povinných příkazů a bez AI.
Výpočty původního enginu 0.1.0 zůstávají zachované; plánování, ověřování,
provádění i vracení rozsáhlých změn nově probíhají postupně na serveru.

## Instalace

1. Nainstalujte Minecraft **26.3**, Javu **25** a Fabric Loader **0.20.1+**.
2. Do `mods` vložte **Fabric API pro 26.3**; ověřená verze je `0.170.0+26.3`.
3. Z [GitHub Releases](https://github.com/dejviiikk/dejvax-terrain-tools/releases)
   stáhněte `dejvax-terrain-tools-0.2.0-alpha.jar` a vložte jej do `mods`.
   Starý JAR 0.1.0 odeberte. Kontrolní součet je v přiloženém `SHA256SUMS.txt`.

Mod patří na klienta i Fabric server; v singleplayeru pracuje s integrovaným
serverem. Pro editování potřebujete oprávnění **gamemaster / OP úrovně 2**,
případně zapnuté cheaty v singleplayeru. Samotné držení nástroje oprávnění nedává.

## Sedm samostatných nástrojů

V kreativním inventáři otevřete kategorii **Dejvax Terrain Tools**. Nástroje
nejsou přidané do vanilla kategorií a zůstávají dostupné v globálním hledání,
včetně hledání `dejvax_terrain_tools:`. Každý má vlastní originální pixelovou
texturu 32 × 32, tooltip a toolbox s odpovídajícím nastavením.

| Předmět | Použití |
| --- | --- |
| **Selection Wand / Výběrová hůlka** | Levým kliknutím vyberte první roh, pravým druhý. Blok se při tom nerozbije. GUI nabízí výběr rohů, zrušení výběru a uložení/odebrání ochrany. |
| **Flatten Tool / Zarovnávací nástroj** | Zadejte cílovou výšku Y, potvrďte její uložení a vytvořte náhled rovné stavební plochy. |
| **Smooth Tool / Vyhlazovací nástroj** | Vyhlazení výšek podle původního okolí 3 × 3, s nastavitelnou silou. |
| **Raise Tool / Zvyšovací nástroj** | Zvednutí terénu o 1–32 bloků podle síly. |
| **Lower Tool / Snižovací nástroj** | Snížení terénu o 1–32 bloků podle síly. |
| **Vegetation Tool / Vegetační nástroj** | Výběr rostlin, listí, stromů nebo veškeré podporované vegetace. |
| **Terrain Inspector / Inspektor terénu** | Výška povrchu Y a sklon ve stupních, s nastavitelným poloměrem měření. Svět nemění. |

Pravým kliknutím nástrojem na terén nastavíte střed štětce a otevřete GUI.
**Shift + pravé kliknutí**, případně použití do vzduchu, otevře nastavení bez
změny středu. Hůlka při běžném kliknutí vybírá rohy místo otevření GUI.
Nastavení se pamatují samostatně pro každý nástroj v aktuální relaci hráče.

## Postup úpravy bez příkazů

1. Vezměte nástroj z vlastní kreativní kategorie a klikněte na terén.
2. V toolboxu zvolte **štětec** nebo **vybranou oblast**. Pro oblast nejprve
   označte oba rohy hůlkou. U terénních operací určují rohy rozsah X/Z.
3. Nastavte poloměr **1–31**, tvar **čtverec / kruh / kosočtverec**, sílu **1–100 %**,
   šířku přechodu **0–16** a povrch **tráva / hlína / kámen / písek / štěrk / jíl**.
   Tvar se používá také uvnitř obdélníku vybrané oblasti.
4. U Flatten Tool nastavte a uložte výšku Y. Síla určuje, jak daleko se terén
   posune k cíli; pro přesné zarovnání použijte **100 %**. Pro rovinu až k okraji
   nastavte přechod na **0**. U vyhlazení síla určuje posun k průměru.
5. Zvolte **Vytvořit náhled**. Plánování svět nemění. GUI zobrazuje počet změn;
   po zavření GUI můžete plán prohlédnout přímo ve světě.
6. **Modrá** označuje vybranou oblast, **červená** bloky k odstranění,
   **zelená** bloky k přidání a **oranžová** změny materiálu.
7. Otevřete stejný nástroj a zvolte **Potvrdit změny**. Náhled platí 60 sekund
   od dokončení plánování. Server jej před provedením znovu vypočítá a ověří.
8. **Zpět**, **Znovu**, **Historie** a **Zrušit** jsou přímo v toolboxu. Průběh
   je vidět v GUI i v HUD. Zrušení během zápisu spustí postupné vrácení již
   provedené části; vyčkejte na dokončení obnovy.

U Vegetation Tool síla řídí deterministickou hustotu odstraňování, u změny
povrchu hustotu přemalování. Běžné trávy, květiny, kapradiny, liány, suché keře,
sněhové vrstvy, listí a kmeny jsou podporované; ostatní vegetace se nemění.
Stromy zahrnují kmeny: před tímto režimem označte dřevěné stavby ochranou.
Nástroje Smooth/Raise/Lower také nabízejí náhled samostatné změny povrchu.

Volitelný `/dtt` pouze otevře toolbox. Staré podpříkazy z 0.1.0 byly přesunuté
do GUI, aby neobcházely dávkové provádění. Pro běžnou práci příkaz nepotřebujete.

## Ochrana světa

- Hůlkou označte **celý 3D kvádr stavby včetně výšky Y** a v jejím toolboxu
  zvolte **Chránit výběr**. Ochrana platí pro všechny editory a přežije restart.
  Pro odebrání znovu vyberte stejný kvádr; pořadí jeho rohů nerozhoduje.
- Používá se původní soubor světa `data/dejvax-terrain-protections.json`.
  Uložené ochrany z 0.1.0 se načítají beze změny. Nečitelný nebo neplatný
  soubor vypne editování, aby nemohlo pokračovat bez ochrany.
- Sloupce s kontejnery, dalšími block entities, neznámými stavebními materiály
  nebo explicitní ochranou se vynechají. Přirozený kámen, hlínu a kmeny nelze
  zpětně spolehlivě odlišit od hráčem postavených bloků: takové stavby vždy
  označte hůlkou. Mod neintegruje claim ochrany jiných modů.
- Kapaliny včetně waterlogged bloků mají jednoblokový ochranný odstup.
  Kontrola dutin prochází až 32 bloků pod nejnižší dotčenou výškou;
  nejde o analýzu celého podzemního systému.
- Zachované limity: **4 096 sloupců**, **32 768 přímých změn bloků**,
  **32 bloků výškového rozdílu**, **1 024 uložených ochran** a **8 operací historie**.
- Oprávnění, aktuální dimenze, načtení chunků, hranice světa, původní bloky,
  kontejnery a kapaliny se kontrolují na serveru. Zastaralý náhled je odmítnut.
  Odebrání oprávnění, odpojení nebo změna dimenze rozpracovaný zápis zruší a vrátí.
- Plánování zpracuje nejvýše 4 sloupce za tick; validace, zápis a rollback
  nejvýše 128 kroků za tick, vždy s měkkým rozpočtem 2 ms. Současně běží jedna
  terénní úloha na server, ostatní dostanou informaci, že je obsazeno.
- Aktivní zápis drží potřebné chunky načtené pomocí dočasných ticketů, aby šlo
  dokončit i vrácení změn po odpojení. Při řádném zastavení serveru se nedokončená
  operace vrátí před uložením. Náhlý pád procesu není transakční uložiště.
- Undo/Redo zaznamenává přesné přímé stavy bloků a odmítne kolidující změny.
  Při rollbacku nepřepisuje cizí zásahy. Následná fyzika, růst, náhodné tickování
  a změny jiných modů nejsou součástí historie. Historie a výběr nepřežijí
  odpojení, změnu dimenze ani restart. Před úpravou důležitého světa mějte zálohu.

Náhled synchronizuje všechny plánované změny po stránkách. Pro zachování výkonu
vykreslí nejvýše 2 048 buněk v zorném poli do vzdálenosti 64 bloků; počet v GUI
vždy odpovídá celému plánu. U většího výběru nemusí být všechny buňky vidět naráz.

## Kontrola aktualizací

Toolbox → **Aktualizace** používá veřejný endpoint:

`https://dejvax-city-building.dejvax.workers.dev/api/updates`

Checker vyžaduje `schemaVersion: 1`, přesné **`modId: dejvax_terrain_tools`**
a repozitář `dejviiikk/dejvax-terrain-tools`. Porovnává skutečnou verzi modu
z metadat a Fabric pravidla pro Minecraft, Loader i prostředí; nenabízí starší
nebo nekompatibilní verzi. Podporuje kanály ALPHA, BETA, RC, PRERELEASE a STABLE.

HTTP běží mimo herní vlákno s timeoutem a limitem velikosti odpovědi. Automatická
kontrola proběhne nejvýše jednou za spuštění a oznámení také nejvýše jednou,
i při připojení do dalšího světa. Ruční opakování má interval alespoň 15 minut
s náhodným rozptylem. Chyba sítě nebo katalogu znamená **nedostupnou kontrolu**,
nikoli tvrzení, že aktualizace neexistuje.

**Download update** a **Changelog** jsou klikatelné odkazy s běžným Minecraft
potvrzením otevření webu. Mod nestahuje ani neinstaluje aktualizace automaticky.
Kontrolu lze úplně vypnout; volba se uloží do
`config/dejvax-terrain-tools-client.json` a přežije restart hry.

## Build a testování

```powershell
powershell -NoProfile -File .\scripts\build.ps1
powershell -NoProfile -File .\scripts\build.ps1 -GradleArgs runClientGameTest
```

Pomocný skript použije Javu 25 z `PATH`. Alternativně nastavte `JAVA_HOME` na JDK 25
a použijte Gradle wrapper: `gradlew.bat build` a `gradlew.bat runClientGameTest`.
Build obsahuje unit testy a testy v dedikovaném Minecraft serveru. Klientský
scénář spouští skutečný renderovaný Minecraft 26.3 s izolovaným testovacím světem,
ovládá GUI, prověřuje nástroje, náhledy, kreativní inventář, ochrany, historii,
větší dávky, zrušení, odebrání oprávnění a aktualizační odkazy.

Testovací mixiny jsou pouze v odděleném testovacím modu a nevstupují do distribučního
JARu. Testovací okno se před zobrazením přesune na nalezený vedlejší monitor,
pokud existuje, a zobrazí se bez aktivace. Screenshoty jsou v
`build/run/clientGameTest/screenshots`; nové spuštění testů jejich pracovní složku
obnoví. Vybrané ověřené snímky jsou v `docs/screenshots`.

Výsledný mod je `build/libs/dejvax-terrain-tools-0.2.0-alpha.jar`.
`-sources.jar` slouží pouze ke čtení zdrojů. Česká a anglická lokalizace se volí
podle jazyka Minecraftu. Změny vydání najdete v [CHANGELOG.md](CHANGELOG.md).

Všechna práva vyhrazena. Uložené světy, herní přístupové
údaje a lokální konfigurace nepatří do repozitáře ani do vydání.
