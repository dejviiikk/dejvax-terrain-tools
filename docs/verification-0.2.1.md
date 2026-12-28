# 0.2.1 ALPHA — verification

Verified locally on 2026-12-28 with Minecraft 26.3, Fabric Loader 0.20.1,
Fabric API 0.170.0+26.3 and Java 25 (Windows, visible OpenGL client).

The combined `build runClientGameTest` invocation completed successfully.
It ran 39 JUnit tests, 3 dedicated-server GameTests, and both client scenarios:
`InstantClientGameTest` and `ToolboxClientGameTest`. No failing gate was waived.

## Direct hotbar use

The new scenario uses Fabric's simulated mouse and keyboard input against a
rendered Minecraft client and its integrated server. It equips each of the
seven actual registered items; basic actions assert that no screen opens.

| Tool | Checked behavior |
| --- | --- |
| Selection Wand | Left/right click selects both corners without breaking blocks. |
| Flatten | Right-click samples surface Y=64; preview leaves the hill unchanged; Enter removes the hill to the selected height. |
| Smooth | Neighbor heights produce an automatic transition and remove the test hill after confirmation. |
| Raise | Default amount is one; surface becomes exactly one block higher. Keyboard brush resizing works. X cancels even after the tool is removed from the hand. |
| Lower | Default amount is one; surface becomes exactly one block lower. |
| Vegetation | Supported flower inside the confirmed footprint is removed; a flower outside and a brick block remain. |
| Inspector | Right-click reports height 64 and slope without changing the world. |

For all five editing tools, the test holds use for 30 ticks and verifies that
the world remains unchanged, waits for the entire exact preview, cancels it,
prepares another preview, explicitly confirms with Enter, and exercises keyboard
Undo, Redo and Undo. It checks the rendered footprint and screenshots.

The small menu opens through R and Shift + use. Czech resources load correctly;
the scenario captures the Czech HUD and restores English for the regression test.

## Preserved safety and existing features

The existing client scenario covers creative category and global search,
non-operator rejection, selected protection save/remove, advanced settings,
five edit modes, exact ghosts, Undo/Redo, inspector results, container exclusion,
stale-preview rejection, liquid/cave/building protection, a large batched edit,
partial-write cancellation rollback, revoked-permission rollback, dimension reset,
update links and persisted update preferences, and the Czech toolbox.

Dedicated-server tests check registration without client classes and loading the
legacy protection format. Unit tests cover the pure terrain engine, batched
validation/write/rollback behavior, update catalog, update session and HTTP client.

Client/server code, limits, and edit engine were unchanged after the successful
combined run. A final CZ/EN text correction removed the obsolete instruction to
confirm in the toolbox; the distributable was rebuilt afterward. Translation key
parity and final JAR metadata/test-class separation were checked directly.

## Evidence and limits

- [Czech instant HUD](screenshots/021-czech-instant-hud.png)
- [Small context menu](screenshots/021-small-context-menu.png)
- Full screenshots and logs are generated under `build/run/clientGameTest` and
  excluded from Git along with the isolated test saves.
- Test-only window placement detects a secondary monitor and shows without
  activation; test mixins are excluded from the distributable.
- These are automated playtests of an isolated fixture, not a guarantee about
  every world or third-party mod. Natural-material builds require explicit
  protection. Existing alpha limits and transaction scope are documented in README.
