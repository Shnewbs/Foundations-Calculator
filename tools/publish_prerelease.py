"""Publish an audited alpha/beta on GitHub and upload the same bytes to CurseForge."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from release_versions import candidate_type, candidate_stage
from publish_curseforge import metadata

def gh(*args):
    return subprocess.run(['gh',*args],check=True,text=True,capture_output=True).stdout

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--directory',type=Path,required=True)
    parser.add_argument('--audit',type=Path,required=True)
    parser.add_argument('--version',required=True)
    args=parser.parse_args()
    audit=json.loads(args.audit.read_text())
    target=audit.get('minecraft_version','1.21.1')
    kind=candidate_type(args.version)
    if kind not in {'alpha','beta'}:
        raise ValueError('Automatic publishing only creates alpha/beta prereleases')
    jar=args.directory/f'FoundationsCalculator-{args.version}.jar'
    sources=jar.with_name(f'FoundationsCalculator-{args.version}-sources.jar')
    assert audit['sources_sha256']==hashlib.sha256(sources.read_bytes()).hexdigest()
    tag='v'+args.version
    stage='Release candidate' if candidate_stage(args.version)=='release_candidate' else kind.title()
    notes=f'''Foundations Calculator — Minecraft {target} — {args.version}

**{stage} prerelease.** CurseForge category: {kind}. This is not a stable release.

First build for Minecraft 26.4.1. It carries the full RC1 feature set.

First build for Minecraft 26.4.1 (NeoForge 26.4.1.5-beta or newer).

Fixed since 26.4.1 development builds and earlier release candidates:
- Fix behaviour lost to renamed Minecraft methods: installed smelting and nutrition modules work in the background again, connected glass, stone and pipes update when a neighbour changes, and machine energy, progress and lids reach clients. No 26.4.1 build was published with this bug.
- Fix every connected player being kicked when `/reload` adds a recipe that uses a new item tag.
- Fix item duplication or loss when another mod moved items through two faces of one machine in a transaction that was then cancelled.
- Fix Conductor Masts and Weather Stations vanishing while still in view.
- Calculator Screens show storage above 2,147,483,647 FE, and `/foundations power inspect` reports a full receiver as full.
- Greenhouses harvest torchflowers, pitcher plants and sweet berries. They were planted but never collected, which blocked the plot.
- JEI/EMI recipe fill puts extractor ingredients in the feed slot instead of the fuel slot.
- Recipes that name an exact item win over recipes that accept a tag, so stained-glass recipes work again.
- Weather Station dishes point at their mast whichever way the block faces.
- The Mods > Config screen shows readable names, and guide live values keep loading on slow or frozen servers.

Restored from the original 1.12.2 mod:
- Fabrication Chamber: choose the device to build, queue or repeat it, and use circuits from connected Storage Chambers. Automatic mode is unchanged.
- Jump Module: teleports you onto the block you are looking at, up to 500 blocks away in loaded chunks, for 1,000 FE with a 50-tick cooldown. It previously only pushed you upwards. Servers get new `teleportCost`, `teleportCooldown` and `range` settings; the old `cost`, `cooldown` and `velocity` settings are no longer used.
- Dispensers throw grenades, baby grenades, small stone and soil. The server setting that disables grenades also applies here.
- Pear and diamond leaves stop growing at the stage that gives both products, and always give the main one. The Algorithm Assimilator gets the second product from half of its harvests.
- Calculator Screens are thin, have no collision, fall off with their wall and drop the item that places them. Other low or narrow machines have matching outlines.
- Use a circuit or soil on a Calculator Plug to insert it.

Existing worlds can update directly; back up first, as with any prerelease.

Native unit tests: {audit['unit_tests']}. Server/integration, minimum-loader and
real-client evidence is required by the publication workflows. Audit attached.
Full player-world migration, survival/multiplayer playthrough and long-world soak
acceptance remain open; these are not claimed complete by the RC label.
See docs/RC1_AUDIT.md for original 1.12.2 comparisons and deliberate port differences.
Requires Java {'21' if target=='1.21.1' else '25'}.
'''
    if target!='1.21.1':
        notes+='\nMatching JEI, Jade, AE2 and GuideMe were tested. KubeJS, CraftTweaker and the other 1.21.1 energy integrations are not supported on this port.\n'
    with tempfile.TemporaryDirectory(prefix='calculator-publish-') as temporary:
        p=Path(temporary)
        shutil.copy2(jar,p/jar.name)
        shutil.copy2(args.audit,p/'release_checks.json')
        (p/'release-notes.md').write_text(notes)
        metadata(p/jar.name,p/'release_checks.json',p/'release-notes.md',args.version)
        existing=subprocess.run(['gh','release','view',tag,'--json','isPrerelease,assets'],text=True,capture_output=True)
        if existing.returncode==0:
            release=json.loads(existing.stdout)
            assert release['isPrerelease'],'Existing tag is not a prerelease'
            if any(a['name']=='curseforge-upload.json' for a in release['assets']):
                with tempfile.TemporaryDirectory() as downloaded:
                    gh('release','download',tag,'--pattern','curseforge-upload.json','--dir',downloaded)
                    receipt=json.loads((Path(downloaded)/'curseforge-upload.json').read_text())
                    assert receipt['jar_sha256']==audit['jar_sha256'],'Published version has different bytes; increment version'
                print(f'{tag}: matching accepted CurseForge receipt exists; skipping duplicate upload')
                return
            with tempfile.TemporaryDirectory() as downloaded:
                gh('release','download',tag,'--pattern',jar.name,'--dir',downloaded)
                assert hashlib.sha256((Path(downloaded)/jar.name).read_bytes()).hexdigest()==audit['jar_sha256'],'Version already exists with different bytes; increment version'
        else:
            # A missing tag is expected; verify repository access before creating it.
            gh('repo','view','--json','nameWithOwner')
            gh('release','create',tag,str(jar),str(sources),str(args.audit),
               '--target',os.environ['VALIDATED_COMMIT'],'--prerelease',
               '--title',f'Foundations Calculator — {target} — {args.version}',
               '--notes-file',str(p/'release-notes.md'))
        subprocess.run(['python','tools/publish_curseforge.py','--version',args.version,'--directory',str(p)],check=True)
        # Preserve the accepted receipt even if the GitHub attachment request fails.
        destination=Path('build/curseforge-upload.json')
        destination.parent.mkdir(exist_ok=True)
        shutil.copy2(p/'curseforge-upload.json',destination)
        gh('release','upload',tag,str(destination))
        print(f'{tag}: GitHub prerelease and CurseForge upload complete')

if __name__=='__main__':
    main()
