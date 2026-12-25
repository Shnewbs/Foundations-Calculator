# Current release candidates

Published on 2026-12-24 (UTC-8) as GitHub prereleases and CurseForge **beta** files. Release candidates are not stable releases.

| Minecraft | Version | CurseForge file | JAR SHA-256 |
|---|---|---|---|
| 1.21.1 | `0.1.0-rc.5` | 10591381 | `880bba7e9f70897a2b9381ad54ecf98e38a8e92a3c26be73c5ba017d3d92e0bb` |
| 26.1.2 | `26.1.2-0.1.0-rc.6` | 10591389 | `1c7dfb5242f9c7069b48107a0eddf12131f185bd8ea72e3660bb9bb96be9d74a` |
| 26.3 | `26.3-0.1.0-rc.6` | 10591384 | `9bb204e2093c2727e731c2c52443946e7f17b67fcb31272dbe76abc25cf665e1` |
| 26.4.1 | `26.4.1-0.1.0-rc.6` | 10591391 | `ff7525a64a3a884da639f7341b147f2c74107a2e70cac20b01b79f6349d880a9` |

Each JAR was downloaded from its GitHub release, hashed, and matched against the accepted CurseForge receipt. Receipts for every candidate since RC1 are in [0.1.0-candidate-receipts.json](0.1.0-candidate-receipts.json).

Before publication each version passed its server checks and a real client run in the release pipeline. Full survival playthroughs, multiplayer sessions and upgrades of long-running worlds have not been tested.

## Known issue

If a dedicated server does not have JEI installed, clients with JEI keep showing the old Foundations recipes after `/reload`. Reconnecting fixes it.
