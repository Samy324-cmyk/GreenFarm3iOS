"""Observe and record the separate distant call in a restored, attack-free farm."""
import argparse
import asyncio
import base64
import json
from pathlib import Path

from audio import MONITOR
from farm import restore_level_three
from runtime import session

HERE = Path(__file__).resolve().parent
CAPTURE = MONITOR.replace(
    'analyser.connect(mute);',
    '''if (!window.ambientRecorder) {
        window.ambientSink=this.context.createMediaStreamDestination();
        window.ambientChunks=[];
        window.ambientRecorder=new MediaRecorder(ambientSink.stream);
        ambientRecorder.ondataavailable=e=>ambientChunks.push(e.data);
        ambientRecorder.start();
    }
    analyser.connect(ambientSink);
    analyser.connect(mute);''')
RECORDING = """() => new Promise(resolve => {
    ambientRecorder.onstop=() => {
        const data=new Blob(ambientChunks, {type:ambientRecorder.mimeType});
        const reader=new FileReader();
        reader.onload=()=>resolve(reader.result.split(',')[1]);
        reader.readAsDataURL(data);
    };
    ambientRecorder.stop();
})"""


async def check(jar, out, engine):
    out.mkdir(parents=True, exist_ok=True)
    report = json.loads(jar.with_name('build.json').read_text('utf8'))
    layers = {163:'distant',164:'brighter'}
    hashes = {r['wavSha256']: layers.get(r['j2me'],r['apk'])
              for r in report['media']['apkAudio']}

    async def prepare(page):
        await restore_level_three(page)
        await page.evaluate(CAPTURE, hashes)
        await page.touchscreen.tap(1, 1)

    async with session(jar, engine=engine, before_open=prepare, size='480x800',
                       init_script=(HERE/'scenes.js').read_text('utf8')) as (page, logs):
        try:
            await page.wait_for_function('gf3Scenes.matches({screen:17,button:65595})',timeout=90000)
            await page.wait_for_function(
                "played.filter(p=>p.id==='distant' && p.finished).length>=2",timeout=32000)
            await page.wait_for_function(
                "played.filter(p=>p.id==='brighter' && p.finished).length>=2",timeout=16000)
            results = await page.evaluate('played')
            (out/'ambiente.json').write_text(json.dumps(results,indent=2)+'\n')
            calls = [p for p in results if p['id']=='distant']
            interval = calls[1]['start'] - calls[0]['start']
            assert 13.7 <= interval <= 15.3, (interval, calls)
            assert all(.021 < p['peak'] < .034 for p in calls[:2]), calls
            stronger = [p for p in results if p['id']=='brighter' and p['finished']]
            bright_step=stronger[1]['start']-stronger[0]['start']
            assert 6.5 <= bright_step <= 8.0, stronger
            assert all(max(.031,calls[0]['peak']) < p['peak'] < .05 for p in stronger[:2]), (calls,stronger)
            assert any(p['id']==24 and p['peak']>.005 for p in results), results
            assert not any(p['id'] in (69,71) for p in results), results
            (out/'farm-audio.webm').write_bytes(base64.b64decode(await page.evaluate(RECORDING)))
            await page.screenshot(path=out/'granja.png')
            print(f'MANIC_AMBIENT_CALLS_OK distant={interval:.2f}s brighter={bright_step:.2f}s birds=true encounterCues=0',flush=True)
        finally:
            (out/'run.log').write_text('\n'.join(logs))


if __name__=='__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('jar', type=Path)
    p.add_argument('out', type=Path)
    p.add_argument('--engine', choices=('chromium','edge','webkit'), default='chromium')
    a = p.parse_args()
    asyncio.run(check(a.jar,a.out,a.engine))
