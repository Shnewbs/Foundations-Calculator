# Current release candidates

Published on 2026-12-24 (UTC-8) as GitHub prereleases and CurseForge **beta** files. Release candidates are not stable releases.

| Minecraft | Version | CurseForge file | JAR SHA-256 |
|---|---|---|---|
| 1.21.1 | `0.1.0-rc.6` | 10592665 | `ef9f74e781a50cc723ecf70007104c8ded2b5046b522f4011fe53570b7441d11` |
| 26.1.2 | `26.1.2-0.1.0-rc.7` | 10592484 | `add86d9c199ca2e98621ea640c985a2e3a356a21bb43d3db408e877def38d46a` |
| 26.3 | `26.3-0.1.0-rc.7` | 10592490 | `385f432880d9a1feedf5a2c6de2eef89a0ab102754117bcdd255fb502bb8c228` |
| 26.4.1 | `26.4.1-0.1.0-rc.7` | 10592476 | `54a711169d0e0e0878697d04391987f59d3bfeb957fe094c1bf61309a7c97556` |

Each JAR was downloaded from its GitHub release, hashed, and matched against the accepted CurseForge receipt. Receipts for every candidate since RC1 are in [0.1.0-candidate-receipts.json](0.1.0-candidate-receipts.json).

Before publication each version passed its server checks and a real client run in the release pipeline. Full survival playthroughs, multiplayer sessions and upgrades of long-running worlds have not been tested.

## Known issue

If a dedicated server does not have JEI installed, clients with JEI keep showing the old Foundations recipes after `/reload`. Reconnecting fixes it.
