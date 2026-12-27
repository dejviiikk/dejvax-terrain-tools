# Dejvax Terrain Tools — 0.1.0 ALPHA

**Smart Terraforming · [machihatten.me](https://machihatten.me)**

Fabric mod pro **Minecraft Java Edition 26.3**, Java **25** a Fabric Loader **0.20.1+**.
První alfa poskytuje serverové příkazy pro úpravy terénu. Funguje v integrovaném
serveru singleplayeru i na dedikovaném Fabric serveru. Vyžaduje Fabric API pro 26.3.

## Co je implementováno

- Výběr obdélníkové oblasti dvěma body.
- Zarovnání na zadanou výšku a vytvoření stavební plochy.
- Zvedání a snižování terénu, vyhlazení výšek podle okolních sloupců.
- Odstranění podporované vegetace a změna povrchového materiálu.
- Nastavitelný plynulý přechod směrem k hranicím výběru.
- Textový náhled s přesným počtem měněných bloků; samostatné potvrzení změn.
- Undo/Redo posledních osmi operací hráče v aktuální relaci a dimenzi.
- Označené chráněné stavební oblasti uložené ve světě pro všechny editory.
- Konzervativní ochrana kapalin, block entities, neznámých stavebních bloků a dutin pod úpravou.
- Limity 4 096 sloupců, 32 768 změn bloků a 32 bloků výškového rozdílu.

## Instalace a sestavení

Nainstalujte JDK 25. `java -version` musí hlásit verzi 25; `JAVA_HOME` má ukazovat
na stejnou instalaci. Gradle wrapper stáhne potřebné závislosti.

```powershell
.\gradlew.bat build
```

Pokud máte na Windows odlišné `JAVA_HOME` a `java` na `PATH`, pomocný skript
použije Javu 25 z `PATH` pouze pro tento build:

```powershell
powershell -NoProfile -File .\scripts\build.ps1
```

Výsledný mod: `build/libs/dejvax-terrain-tools-0.1.0-alpha.jar`.
Do složky `mods` vložte tento JAR a Fabric API `0.170.0+26.3`. Soubor se suffixem
`-sources.jar` obsahuje zdrojové kódy a neslouží k instalaci modu.

```powershell
.\gradlew.bat runClient
.\gradlew.bat runServer --args="--nogui"
```

Před prvním spuštěním vlastního serveru si přečtěte a sami potvrďte Minecraft EULA.

## Ovládání

Příkazy vyžadují hráče s oprávněním gamemaster (obvykle OP úrovně 2) nebo
povolené cheaty v singleplayeru. Konzole není editorem, protože výběr a historie
jsou svázané s hráčem. Souřadnice podporují běžný Minecraft zápis včetně `~`.

| Příkaz | Význam |
| --- | --- |
| `/dtt` | Stručná nápověda |
| `/dtt pos1 [x y z]` | První bod, bez souřadnic pozice nohou hráče |
| `/dtt pos2 [x y z]` | Druhý bod |
| `/dtt level <y>` | Náhled zarovnání na výšku Y |
| `/dtt raise <1..32>` | Náhled zvednutí |
| `/dtt lower <1..32>` | Náhled snížení |
| `/dtt smooth` | Náhled vyhlazení výšek průměrem 3 × 3 |
| `/dtt clear` | Náhled odstranění podporované vegetace |
| `/dtt surface <grass\|dirt\|stone\|sand\|gravel\|clay>` | Nastavení materiálu dalších úprav |
| `/dtt paint` | Náhled změny povrchové vrstvy na nastavený materiál |
| `/dtt blend <0..16>` | Šířka přechodu v blocích; výchozí 2, hodnota 0 dá rovinu až k okraji |
| `/dtt preview` | Počet změn připravené operace |
| `/dtt apply` | Provedení posledního náhledu, platného 60 sekund |
| `/dtt cancel` | Zrušení náhledu |
| `/dtt undo` / `/dtt redo` | Obnova historie |
| `/dtt protect` | Uložení aktuálního 3D výběru jako chráněné stavby |
| `/dtt unprotect` | Odebrání přesně stejného chráněného 3D výběru |

Příklad rovné plochy na výšce 70:

```text
/dtt pos1 100 60 100
/dtt pos2 115 80 115
/dtt blend 0
/dtt surface grass
/dtt level 70
/dtt preview
/dtt apply
/dtt undo
/dtt redo
```

Pro úpravy terénu určují body rozsah X/Z; povrch se hledá v každém sloupci
automaticky. Pro ochranu staveb určují oba body celý 3D kvádr včetně Y.
Označte stavbu příkazy `pos1`, `pos2`, `protect`, pak vyberte oblast terénu.
Změna dimenze zahodí výběr, náhled i historii hráče. Odpojení zahodí jeho relaci.
Ochranné oblasti přetrvají restart v `data/dejvax-terrain-protections.json` uvnitř
světa. Limit je 1 024 uložených oblastí. Odebrání ochrany vyžaduje znovu vybrat
stejný kvádr; pořadí jeho rohů nerozhoduje.

## Ochrany a limity alfy

Náhled svět nemění. Před potvrzením se operace znovu vypočítá a musí přesně
odpovídat náhledu. Undo/Redo ověřuje původní stavy všech zaznamenaných bloků;
při kolizi s jinou úpravou odmítne celou operaci. Při chybě zápisu se provede
pokus o návrat již zapsaných bloků. Ochrany jsou konzervativní: nebezpečné sloupce
se vynechají, takže výsledkem může být menší plocha či náhled s nulou změn.

- Kapalina nebo waterlogged blok v kontrolovaném sloupci či jednoblokovém okolí
  blokuje úpravu sloupce. Celý výběr i jednoblokové okolí musí být načtené a uvnitř hranice světa.
- Dutiny se kontrolují 32 bloků pod nejnižší dotčenou výškou. Nejde o úplnou analýzu jeskynního systému.
- Vegetace se odstraňuje do 32 bloků nad dotčeným povrchem. Podporovány jsou
  kmeny, listí, květiny, běžné trávy, kapradiny, liány, suché keře a sněhová vrstva;
  celé koruny velkých stromů mimo výběr se neodstraňují.
- Přirozený materiál nelze spolehlivě odlišit od hráčem postaveného. Stavby
  z hlíny, kamene, písku nebo kmenů vždy explicitně označte ochranou.
- Historie zaznamenává přímé změny bloků. Následné náhodné tickování, růst,
  gravitace, kapaliny nebo zásahy jiných modů nejsou součástí transakce.
- Mod zatím neintegruje claim pluginy ani ochrany jiných modů. Používejte jej
  jen s důvěryhodnými operátory. Před úpravou důležitého světa vytvořte zálohu.
- Náhled je **textový**, bez prostorového overlaye, GUI či vlastního předmětu.
  Tyto části patří do další iterace. Alfa nebyla ručně odehrána v klientovi.

## Ověření a další vývoj

`build` kompiluje adaptér proti skutečnému Minecraftu/Fabric API, sestaví JAR a
spustí JUnit testy plánovače. Testy pokrývají náhled bez zápisů, výškové operace,
vyhlazení, přechody, vegetaci, povrchy, vodu, dutiny, stavby, historii, kolize,
rollback zápisu a limity. Nenahrazují herní integrační test.

Další kroky: grafický náhled, nástroj pro označování myší, konfigurace limitů,
přehled uložených ochran a integrační testy v klientovi i na serveru.

Projekt je soukromý; všechna práva vyhrazena. Žádné uložené světy, přístupové
údaje ani lokální herní soubory nepatří do repozitáře.
