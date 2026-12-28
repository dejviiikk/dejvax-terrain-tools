# Terrain Toolbox 0.2.0 ALPHA — ověření

Platforma: Windows, Minecraft Java 26.3, Java 25.0.5, Fabric Loader 0.20.1,
Fabric API 0.170.0+26.3, Fabric Loom 1.20.2. Ověřeno 28. 12. 2026.

## Automatické kontroly

| Kontrola | Výsledek |
| --- | --- |
| Gradle `build` včetně kompilace klientské/serverové části a JARu | PASS |
| JUnit | 39 testů, 0 chyb, 0 selhání |
| Dedikovaný Minecraft GameTest server | 3 testy prošly: 2 projektové + kontrolní test Fabricu |
| `runClientGameTest` se skutečným vykreslováním | PASS |
| CZ/EN lokalizace | Shodných 114 klíčů, český jazyk načten v klientovi |
| Distribuční JAR | Správné mod ID/verze/entrypointy, všech 7 textur, bez testovacích tříd |
| Produkční update endpoint s hlavičkami checkeru | HTTP 200, schemaVersion 1, přesné mod ID nalezeno |

## Co ověřuje klientský scénář

- Přesně sedm samostatných nástrojů ve vlastní kreativní kategorii a dostupnost
  v globálním vyhledávání podle namespace; žádný nástroj ve vanilla kategoriích.
- Použití itemů, výběr hůlkou bez ničení bloku a otevření toolboxu.
- Uložení cílové výšky přes GUI, přepínání všech tří tvarů a výběru/štětce.
- Flatten/Raise/Lower se skutečnou kontrolou výsledných výšek. Smooth nad
  připraveným kopcem a Vegetation nad skutečnou květinou. Inspektor hlásí výšku
  64 a sklon 0° na připravené rovné ploše.
- Náhled nezmění svět, přenese všechny plánované buňky a skutečně se vykreslí.
- Potvrzení, Undo, Redo a opakované Undo u každého editačního nástroje.
- Explicitně chráněná oblast, kontejner, voda, podzemní dutina a stavební blok
  jsou vynechané. Zastaralý náhled po změně světa se odmítne.
- Úloha s **5 408 změnami** přejde do dávkového provádění. Zrušení po zápisu
  první části obnoví původní bloky; odebrání skutečného OP oprávnění během další
  úlohy také vede ke zrušení a obnově.
- Neoprávněný hráč je odmítnut u otevření, použití i síťové akce.
- Přechod do Netheru a zpět vyčistí starý výběr, historii a světový náhled.
- Update checker používá pracovní vlákno; řízený kompatibilní katalog vyvolá
  právě jedno oznámení se dvěma OPEN_URL odkazy. Opakované připojení ani ruční
  pokus během intervalu kontrol nevyvolá další HTTP požadavek či oznámení.
- Otevření Download update zobrazí Minecraft potvrzení webového odkazu;
  vypnutí kontrol se uloží a zabrání dalším požadavkům.

Unit testy navíc pokrývají přesnou shodu postupného plánování s původním enginem,
kolize historie, rollback po chybě zápisu, zachování cizího zásahu při rollbacku,
limity, verze a kompatibilitu aktualizací, neplatná data a výpadky HTTP.

Screenshoty z herního běhu jsou v [screenshots](screenshots). Testovací světy,
logy a lokální konfigurace zůstávají mimo repozitář i distribuční JAR.

Ověření není zárukou kompatibility s cizími claim systémy nebo každým modpackem.
Podrobné provozní limity a zacházení se stavbami z přírodních materiálů popisuje README.
