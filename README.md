# Dejvax Terrain Tools — 0.2.1 ALPHA

**Instant Terrain Editing · Smart Terraforming · [machihatten.me](https://machihatten.me)**

Nástroje pro **Minecraft Java 26.3**, **Fabric** a **Javu 25**. Sedm existujících
nástrojů je okamžitě použitelných z hotbaru. Základní práce probíhá přímo ve světě,
bez toolboxu, povinných příkazů a bez AI. Klient i server musí používat stejnou
verzi modu; síťový protokol 0.2.1 rozlišuje malé kontextové menu.

## Instalace

1. Nainstalujte Minecraft **26.3**, Javu **25** a Fabric Loader **0.20.1+**.
2. Do `mods` vložte **Fabric API pro 26.3**; ověřená verze je `0.170.0+26.3`.
3. Z [GitHub Releases](https://github.com/dejviiikk/dejvax-terrain-tools/releases)
   stáhněte `dejvax-terrain-tools-0.2.1-alpha.jar` a vložte jej do `mods`.
   Starý JAR 0.1.0 odeberte. Kontrolní součet je v přiloženém `SHA256SUMS.txt`.

Mod patří na klienta i Fabric server; v singleplayeru pracuje s integrovaným
serverem. Pro editování potřebujete oprávnění **gamemaster / OP úrovně 2**,
případně zapnuté cheaty v singleplayeru. Samotné držení nástroje oprávnění nedává.

## Okamžité ovládání z hotbaru

V kreativním inventáři otevřete vlastní kategorii **Dejvax Terrain Tools**.
Zachováno je všech sedm položek, jejich identifikátory a textury i globální hledání
`dejvax_terrain_tools:`. Registrace bloků se nemění.

1. Vezměte nástroj do hlavní ruky a namiřte na povrch. Modrý obrys sleduje
   hranici štětce; nad hotbarem vidíte jednoduché pokyny a velikost.
2. **Pravé kliknutí** vytvoří přesný náhled. Svět se nezmění. Další pravé
   kliknutí pouze připraví nový náhled; ani držení tlačítka nic nepotvrdí.
3. Prohlédněte změny přímo ve světě: **červená** odstranění, **zelená** přidání,
   **oranžová** změna materiálu. **Enter** provede výslovné potvrzení až po
   přijetí celého náhledu. Server plán znovu vypočítá a ověří.
4. **X** náhled nebo probíhající operaci zruší. Během zápisu spustí rollback.
   Levé kliknutí terénním nástrojem na blok také ruší a blok nerozbije.
5. **[ / ]** rychle zmenší/zvětší poloměr štětce v rozsahu **1–31**.
   Změna velikosti ruší starý náhled; nové pravé kliknutí připraví nový.
6. **Z / Y** provedou Undo/Redo bez otevírání menu. **R** nebo
   **Shift + pravé kliknutí** otevře malé kontextové nastavení.

Klávesy lze přemapovat v nastavení Minecraftu v kategorii Dejvax Terrain Tools.
HUD zobrazuje skutečné přiřazení. Nastavení se pamatují samostatně pro každý
nástroj po dobu relace. Přepnutí na jiný terénní nástroj zahodí nepotvrzený náhled.
Zrušení klávesou X zůstává dostupné i po přepnutí na běžnou položku.

| Nástroj | Základní použití |
| --- | --- |
| **Selection Wand / Výběrová hůlka** | Levé kliknutí vybere první roh, pravé druhý, bez ničení bloků. Modrý kvádr ukazuje výběr. Malé menu nabízí uložit/odebrat ochranu nebo vyčistit výběr. |
| **Flatten Tool / Zarovnávací nástroj** | Automaticky převezme výšku povrchu vybraného pravým kliknutím. Není potřeba zadávat Y. |
| **Smooth Tool / Vyhlazovací nástroj** | Najde přirozený přechod podle původních okolních výšek 3 × 3 a automatického okrajového přechodu. |
| **Raise Tool / Zvyšovací nástroj** | Výchozí zvýšení o **jeden blok**. Přesnou výšku 1–32 lze uložit v malém menu. |
| **Lower Tool / Snižovací nástroj** | Výchozí snížení o **jeden blok**, se zachovanou ochranou podzemí. |
| **Vegetation Tool / Vegetační nástroj** | Náhled a potvrzení odstraní pouze podporované rostliny v oblasti. Výchozí filtr ponechá kmeny a listí; rozšířený filtr lze zvolit v menu. |
| **Terrain Inspector / Inspektor terénu** | Pravým kliknutím změří povrch a zobrazí výšku a sklon nad hotbarem. Svět nemění. |

Kontextové menu obsahuje poloměr, použití štětce/výběru, odpovídající přesnou
volbu nástroje, Undo/Redo, zrušení a zachovaný updater. Základní průchod
nevyžaduje volbu algoritmu, síly, tvaru ani souřadnic. Původní pokročilý toolbox
zůstává dostupný přes volitelný `/dtt`; pro základní práci jej nepotřebujete.
U terénních operací určuje výběr hůlkou rozsah X/Z. Pro ochranu stavby se používá
celý 3D kvádr včetně Y. Náhled platí 60 sekund od dokončení plánování.

Podporované jsou běžné trávy, květiny, kapradiny, liány, suché keře, sněhové vrstvy,
listí a kmeny. Filtr „vše“ zahrnuje i kmeny: dřevěné stavby nejprve explicitně
označte ochranou. Ostatní bloky vegetační nástroj neodstraňuje.

## English quick start

Minecraft **26.3**, Fabric Loader **0.20.1+**, Fabric API **0.170.0+26.3**, Java **25**.
Install the matching mod on both client and server; terrain edits require OP level 2.
Equip any of the seven tools from the Dejvax creative category. Aim to see the brush
outline. **Right-click** prepares a preview, **Enter** explicitly confirms it,
and **X** cancels (or rolls back an active edit). Holding right-click never applies
an edit. **[ / ]** changes brush radius; **Z / Y** is Undo/Redo. **R** or
**Shift + right-click** opens a small optional settings menu with the updater.
All keys are rebindable and the HUD shows their current bindings.

Flatten samples the selected surface height. Smooth uses surrounding heights and
automatic edge blending. Raise/Lower default to exactly one block. Vegetation
removes supported plants inside the confirmed footprint; logs/leaves require an
explicit filter choice. The wand selects corners with left/right click; Inspector
reports height and slope without changing blocks. No commands or AI are required.
Previews, server permissions, building/liquid/cave safeguards, bounded transactions,
Undo/Redo and rollback remain active. Protect builds made from natural materials
explicitly; third-party claim integrations and downstream physics are outside the
transaction. Back up important worlds before using this alpha.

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

Kontextové menu → **Aktualizace** používá veřejný endpoint:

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
používá skutečný vstup myši/klávesnice pro všech sedm nástrojů bez GUI, prověřuje kontextové menu, přesné náhledy, kreativní inventář, ochrany, historii,
větší dávky, zrušení, odebrání oprávnění a aktualizační odkazy.

Testovací mixiny jsou pouze v odděleném testovacím modu a nevstupují do distribučního
JARu. Testovací okno se před zobrazením přesune na nalezený vedlejší monitor,
pokud existuje, a zobrazí se bez aktivace. Screenshoty jsou v
`build/run/clientGameTest/screenshots`; nové spuštění testů jejich pracovní složku
obnoví. Vybrané ověřené snímky jsou v `docs/screenshots`.

Výsledný mod je `build/libs/dejvax-terrain-tools-0.2.1-alpha.jar`.
`-sources.jar` slouží pouze ke čtení zdrojů. Česká a anglická lokalizace se volí
podle jazyka Minecraftu. Změny vydání najdete v [CHANGELOG.md](CHANGELOG.md).

Všechna práva vyhrazena. Uložené světy, herní přístupové
údaje a lokální konfigurace nepatří do repozitáře ani do vydání.
