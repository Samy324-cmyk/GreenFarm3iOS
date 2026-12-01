"""Export a genuine first-letter save with Manic's own SaveManager."""
import argparse, asyncio, base64, hashlib, io, json
from pathlib import Path
from zipfile import ZipFile
from runtime import session
MATCH="""async ([x,y,w,h,expected])=>{
    const c=document.querySelector('#canvas');
    if(!c || c.width!==480 || c.height!==800)return false;
    const rgba=c.getContext('2d').getImageData(x,y,w,h).data;
    const mask=new Uint8Array(w*h);
    for(let i=0;i<mask.length;i++)mask[i]=rgba[i*4]===72 && rgba[i*4+1]===44 && rgba[i*4+2]===80?1:0;
    const sum=await crypto.subtle.digest('SHA-256',mask);
    return Array.from(new Uint8Array(sum),v=>v.toString(16).padStart(2,'0')).join('')===expected;
}"""
LETTER=[125,293,56,370,"dbfc99decd849acd08d1879753426ae6b3e508be48558fccc69b197576bfd006"]
async def run(jar,out):
    out.mkdir(parents=True,exist_ok=True)
    async with session(jar,engine="chromium",size="480x800",viewport=(480,800)) as (page,logs):
        await page.wait_for_function(MATCH,arg=LETTER,timeout=180000)
        data=await page.evaluate("window.j2meAPI.getSaveData()")
        if not data:raise RuntimeError("Manic did not export its first-boot save")
        raw=base64.b64decode(data,validate=True)
        with ZipFile(io.BytesIO(raw)) as archive:
            if archive.testzip() or "info.json" not in archive.namelist():
                raise RuntimeError("Invalid Manic SaveManager ZIP")
            files=archive.namelist()
        (out/"GreenFarm3-inicio.sav").write_bytes(raw)
        (out/"GreenFarm3-inicio.zip").write_bytes(raw)
        (out/"GreenFarm3-inicio.state").write_text(json.dumps({"version":1,"saveData":data}),encoding="utf8")
        (out/"carta.png").write_bytes(base64.b64decode(await page.evaluate("document.querySelector('#canvas').toDataURL('image/png').split(',')[1]")))
        (out/"report.json").write_text(json.dumps({"jarSha256":hashlib.sha256(jar.read_bytes()).hexdigest(),"firstLetter":True,"files":files,"note":"Clean profile; ZIP import merges existing files and cannot erase old saves."},indent=2),encoding="utf8")
    async def restore(page):
        await page.wait_for_function("typeof fs !== 'undefined' && fs.exists('/Persistent')")
        await page.evaluate("(b64)=>new Promise((ok,fail)=>SaveManager.importSaveFromZip(new Blob([Uint8Array.from(atob(b64),c=>c.charCodeAt(0))]),v=>v?ok():fail(Error('Import failed'))))",data)
    async with session(jar,engine="chromium",size="480x800",viewport=(480,800),before_open=restore) as (page,logs):
        await page.wait_for_function(MATCH,arg=LETTER,timeout=180000)
    print("FRESH_MANIC_RELOAD_OK")

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("jar",type=Path);p.add_argument("out",type=Path)
    a=p.parse_args();asyncio.run(run(a.jar.resolve(),a.out.resolve()))
