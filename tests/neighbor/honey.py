"""Play quest 9304 through the actual touch controls in FreeJ2ME."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess

HERE=Path(__file__).resolve().parent


def main():
    p=argparse.ArgumentParser(description=__doc__)
    for name in ('jar','api','out'):p.add_argument(name,type=Path)
    p.add_argument('--java',default='java')
    mode=p.add_mutually_exclusive_group()
    mode.add_argument('--save',action='store_true')
    mode.add_argument('--reload-from',type=Path)
    mode.add_argument('--timers',action='store_true',help='Check APK durations and the actual J2ME producer panel')
    p.add_argument('--predator',action='store_true')
    mode.add_argument('--defend',choices=('fox','wolf'),help='Accept the honey card after a predator arrives on the farm')
    mode.add_argument('--guard-only',action='store_true',help='Test raid protection and recovery using a controlled lesson checkpoint')

    args=p.parse_args()
    if args.guard_only: args.predator=True
    if args.defend and args.predator: p.error('Use --defend for an active encounter or --predator for a queued one')
    if args.predator and args.reload_from: p.error('--predator tests begin with a new controlled farm')
    api,out=args.api.resolve(),args.out.resolve()
    out.mkdir(parents=True,exist_ok=False)
    shutil.copytree((args.reload_from or HERE.parent/'emulator/fixtures/level15')/'rms',out/'rms')
    source=(HERE.parent/'emulator/TouchBench.java').read_text('utf8')
    (out/'TouchBench.java').write_text(source.replace('case "quit":','case "honey": HoneyProbe.run(t[1]);break;\n'
                                                     '            case "quit":'),encoding='utf8')
    subprocess.run(['javac','--release','17','-cp',str(api),'-d',str(out),str(out/'TouchBench.java'),
                    str(HERE/'HoneyProbe.java'),str(HERE.parent/'catalog/MarketProbe.java')],check=True)
    ready=(HERE.parent/'emulator/verify-extractor.txt').read_text().splitlines()[0]
    commands=ready+'\n'
    if args.timers: commands+='honey timers\n'
    elif args.reload_from: commands+='honey restored\n'
    else:
        commands+=('honey seed-with-raid' if args.predator else 'honey seed')+'\nwait 1600\n'
        if args.defend:commands+='honey live-'+args.defend+'\n'
        if args.predator: commands+='honey guard\n'
        else: commands+='shot diario-cerrado\nhoney accept-from-journal\n'
        if not args.guard_only:
            commands+='shot apicultor\n'
            if args.defend:commands+='honey warn\nshot aviso-depredador\nhoney defend\nhoney after-defense\n'
            else:commands+='honey intro\n'
            commands+='shot colmena\nhoney harvest\n'
    if args.timers: pass
    elif args.guard_only: commands+='honey clear-guidance\nhoney resume-raids\n'
    elif args.save: commands+='shot colmena-limpia\nhoney checkpoint\nclose\nwait 700\n'
    else:
        commands+='shot extractor\nhoney press\nshot miel\n'
        if args.predator or args.defend: commands+='honey protection-ended\n'
    commands+='quit\n'
    with (out/'run.log').open('wb') as log:
        r=subprocess.run([args.java,'-Djava.security.manager=allow','-Djava.awt.headless=true',
                          '-Dfile.encoding=ISO_8859_1',
                          f'-Duser.home={out}',f'-Djava.io.tmpdir={out}','-cp',os.pathsep.join([str(out),str(api)]),
                          'TouchBench',str(args.jar.resolve()),'480','800','0'],cwd=out,input=commands.encode(),
                         stdout=log,stderr=subprocess.STDOUT,timeout=160)
    lines=(out/'run.log').read_text('latin1').splitlines()
    print('\n'.join(line for line in lines if line.startswith('HONEY')))
    markers=['HONEY_TIMERS_OK'] if args.timers else [] if args.guard_only else ['HONEY_SAVE_OK' if args.save else 'HONEY_OK']
    if not (args.reload_from or args.guard_only or args.timers):markers.append("HONEY_TIMER_ARROW_OK")
    if args.predator:
        markers.append('HONEY_PREDATOR_OK')
        if not args.save: markers.append('HONEY_RAIDS_RESUME_OK' if args.guard_only else 'HONEY_PROTECTION_ENDED_OK')
    if args.defend:markers+=['HONEY_DEFENSE_OK','HONEY_PROTECTION_ENDED_OK']
    if not (args.predator or args.reload_from or args.timers):markers.append("HONEY_JOURNAL_TAP_OK")
    if args.reload_from: markers.append('HONEY_RELOAD_OK')
    if r.returncode or not all(any(line.startswith(m) for line in lines) for m in markers):
        raise SystemExit(f'Incomplete beekeeping lesson: {out/"run.log"}')


if __name__=='__main__': main()
