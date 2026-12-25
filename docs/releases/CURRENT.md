# Current release candidates

Published on 2026-12-24 (UTC-8) as GitHub prereleases and CurseForge **beta** files. Release candidates are not stable releases.

| Minecraft | Version | CurseForge file | JAR SHA-256 |
|---|---|---|---|
| 1.21.1 | `0.1.0-rc.4` | 10591169 | `26790f05b8d906f098b7af9935806a9984cf80120c0d4788bd6bd21bbf86fa92` |
| 26.1.2 | `26.1.2-0.1.0-rc.5` | 10591179 | `4ade9b76f64092fe69e17d14ebe42d5724c7b86e92586e5d4b00fa3eb684aac1` |
| 26.3 | `26.3-0.1.0-rc.5` | 10591177 | `bc56816f5e13683dd00c21042b6fe7176f3c0fd1fa9a01acb9887be10d2ee097` |
| 26.4.1 | `26.4.1-0.1.0-rc.5` | 10591181 | `39ed1d26b9be29a5ad17207c72719bf2a081a5d75b50970b52285147e4ecad08` |

Each JAR was downloaded from its GitHub release, hashed, and matched against the accepted CurseForge receipt. Receipts for every candidate since RC1 are in [0.1.0-rc.2-to-rc.5-receipts.json](0.1.0-rc.2-to-rc.5-receipts.json).

Before publication each version passed its server checks and a real client run in the release pipeline. Full survival playthroughs, multiplayer sessions and upgrades of long-running worlds have not been tested.

## Known issue

If a dedicated server does not have JEI installed, clients with JEI keep showing the old Foundations recipes after `/reload`. Reconnecting fixes it.
