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

Changed to match the original mod:
- Magnetic Flux can be crafted: a Fire Diamond on top, a Redstone Ingot, an Atomic Module and a Redstone Ingot in the middle, and three Stable Stone below. This is the recipe the original left disabled, with an Atomic Module in place of an item from another mod.
- Speed and Energy Upgrades use the original formulas. Each Speed Upgrade cuts 1/17 of the processing time and adds 1/16 to the energy cost; sixteen finish in 8 ticks. Each Energy Upgrade removes 1/16 of the energy cost; sixteen make processing free.
- Hand Cranked Generators need a Crank Handle on top, and using the generator opens its screen. One turn gives 72 FE over 18 ticks instead of 160 at once, and the handle has a 1% chance per turn to break into two sticks.
- Amethyst, Tanzanite, Pear and Diamond leaves no longer decay, and only ripen with at least one side open to the air. Pear leaves ripen 2.5 times slower than before and Diamond leaves about 6 times slower.
- Pears and diamonds can no longer be picked from leaves by hand. Use a Sickle or an Algorithm Assimilator.
- Health and Hunger Modules restore on sneak-use, and a plain use shows the stored points. Used by hand, the Hunger Module also restores saturation. Nutrition Modules only work by themselves while carried.
- A Void Upgrade in an Analysing Chamber discards the two common rewards, and no longer deletes blocked rewards or the circuit.
- Axes use the original damage and attack speed, so they hit more weakly and more slowly.
- The settings `machines.crankEnergyPerUse`, `upgrades.speedBonus` and `upgrades.energyDiscount` are replaced by `generation.crankEnergyPerPulse`, `upgrades.speedTimeReduction`, `upgrades.speedEnergyIncrease` and `upgrades.energyReduction`. Servers that changed the old ones need to set the new ones.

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
