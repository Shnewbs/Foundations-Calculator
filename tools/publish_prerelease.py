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

Fixed:
- Fix item duplication with the Atomic Terrain Module: it copied double slabs, stacked candles and grown crops whole for the price of one item. It now copies only the direction a block faces.
- Greenhouses, the CO2 Generator, Dynamic Calculator, Module Workstation, Atomic Multiplier, assimilators and Calculator Screens turn to face the way they were placed. Their models always faced north.
- Calculator Screens show their text on the panel instead of floating in front of it.
- Calculator Locators, Calculator Plugs, Rain Sensors and Gas Lanterns look active while they work.
- Held calculators and modules no longer bob in the hand whenever their charge or progress changes.
- Sneak-using a Warp Module on a block that is not stable stone no longer warps you away.
- Warp, ender pearl and grenade modules say why they did nothing, for example a blocked destination or too little energy.
- The upper parts of Conductor Masts, Weather Stations and Transmitters can be picked with the middle mouse button, have a name, and no longer drop the machine in Creative.
- Greenhouses can be built with stairs of any material, including this mod's own.
- This mod's wood counts as wood: its fences connect to vanilla ones, and its planks, stairs, fences, gates and saplings work in recipes and with tools that use the vanilla tags.

Restored from the original 1.12.2 mod:
- Lanterns and Gas Lanterns hang on walls, and Lanterns use their own model instead of the vanilla one.
- Smoke, sparks and portal particles from lit lanterns, working locators, Atomic Multipliers, Fabrication Chambers, transmitters and End Diamond Blocks. The `machineAnimations` client setting turns the machine ones off.
- Optional light beam above working Calculator Locators: set `locatorBeam` in the client config. It is off by default, as in the original.
- Original item names, such as "Circuit 1", "Amethyst Shard" and "Gas Lantern", and the original's Chinese and Russian item and block names.
- JEI and EMI list the Sickle for leaf harvesting.
- Throwing an Ender Pearl through a Flawless Calculator makes a sound.
- Analysed circuits are labelled "A" when stable and "B" otherwise, as in the original.
- Advancement for obtaining a Flawless Calculator.
- Separators, the Reinforced Furnace, Analysing Chamber, nutrition processors and Advanced Power Cube show which sides are set to output. Separators and the furnace light up while they run.
- Rotten Pears work as slime balls in recipes that accept the common slime ball tag.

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
