# Changelog

## 0.2.1-alpha — Instant Terrain Editing

- Okamžité použití všech sedmi nástrojů z hotbaru bez velkého toolboxu.
- Obrys štětce před použitím a CZ/EN instrukce nad hotbarem.
- Pravé kliknutí připraví náhled, samostatný Enter jej potvrdí až po úplném přijetí. X ruší nebo vrací probíhající zápis.
- Přemapovatelné klávesy pro potvrzení, zrušení, velikost, kontextové menu a Undo/Redo.
- Flatten přebírá výšku zvoleného povrchu, Smooth používá okolní výšky a automatický přechod, Raise/Lower standardně mění výšku o jeden blok.
- Vegetation ve výchozím stavu odstraňuje podporované rostliny pouze v potvrzené oblasti; stavby chrání původní kontroly.
- Malé kontextové menu (R / Shift + pravé kliknutí), přesná výška Raise/Lower, výběr/štětec, ochrany a zachovaný updater.
- Zachované položky, kreativní kategorie, limity, serverová oprávnění, přesný náhled, Undo/Redo a rollback.
- Nový klientský herní scénář se skutečnou myší/klávesnicí pro všech sedm nástrojů; zachované regresní testy pokročilého toolboxu.
- Klient a server vyžadují stejnou verzi 0.2.1 kvůli rozšířenému protokolu menu.


## 0.2.0-alpha — Terrain Toolbox

- Přidáno sedm samostatných nástrojů: Selection Wand, Flatten Tool, Smooth Tool,
  Raise Tool, Lower Tool, Vegetation Tool a Terrain Inspector.
- Každý nástroj má vlastní originální texturu 32 × 32, tooltip a GUI. Přidána
  vlastní kreativní kategorie pomocí FabricCreativeModeTab, bez přidávání do
  vanilla kategorií a se zachovaným globálním hledáním.
- Toolbox nabízí kruhový, čtvercový a kosočtvercový štětec, velikost, sílu,
  cílovou výšku, povrch, přechody, režim výběru/štětce a přehled historie.
- Hůlka vybírá dva rohy bez ničení bloků. Ochrany staveb lze uložit i odebrat
  z GUI. Inspektor měří výšku a sklon s nastavitelným poloměrem.
- Přidán prostorový náhled: modrý výběr, červené odstraňování, zelené přidávání
  a oranžová změna materiálu. Potvrzení, počet změn, zrušení a průběh jsou v GUI/HUD.
- Zachován původní terénní engine; přidáno postupné plánování po sloupcích,
  dávkovaná validace/zápis/rollback a dočasné držení chunků pro bezpečné dokončení.
- Zachována oprávnění, limity, ochrana vody/dutin/kontejnerů a přesná historie
  Undo/Redo. Staré ochranné oblasti ze souboru 0.1.0 se načítají beze změny.
- Odebrání oprávnění, odpojení, změna dimenze nebo zrušení úlohy spustí obnovu
  rozpracovaných změn. Zastaralé náhledy a kolidující historie se odmítají.
- Příkazy nejsou potřeba; `/dtt` je pouze volitelná zkratka k toolboxu. Staré
  editační podpříkazy byly přesunuty do GUI a dávkového serverového provádění.
- Přidán asynchronní checker webového API schemaVersion 1 se skutečným mod ID,
  kontrolou kompatibility, verzí a kanálů, jedním oznámením za spuštění,
  klikacími odkazy, intervalem kontrol a uložitelným vypnutím. Žádné automatické
  stahování ani instalování aktualizací.
- Přidána česká a anglická lokalizace, unit testy, serverové GameTests
  a klientský integrační scénář přímo v Minecraftu 26.3.

### Limity alfy

Historie a nastavení nástrojů jsou pro aktuální relaci hráče. U náhledu se
vykresluje nejvýše 2 048 buněk do 64 bloků; počet změn v GUI zahrnuje celý plán.
Stavby z přírodních materiálů vyžadují explicitní ochranu. Claim systémy jiných
modů a následné fyzikální/tickové změny nejsou součástí transakce.

## 0.1.0-alpha

- První Fabric verze pro Minecraft 26.3 a Javu 25.
- Terénní operace přes `/dtt`, textový náhled, povrchové materiály a přechody.
- Ochranné oblasti, konzervativní ochrana vody a dutin, limity a Undo/Redo.
