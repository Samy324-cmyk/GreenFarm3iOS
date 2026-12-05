"""Prepare the 14 source locales against the final Java ME string IDs.

This does not activate untested fonts or claim a complete translation of the
new offline helper classes. Preview packs and coverage are build outputs.
"""
from collections import defaultdict, Counter
from difflib import SequenceMatcher
import re
from .media import read_groups, write_groups
from .mexican_spanish import adapt
from .loading_screen import font_map
from .world import entries

LANGUAGES=('BR','DE','EN','ES','FR','IT','JP','KR','LATAM','PL','RU','TH','TR','VI')
TOKEN=re.compile(r'%[a-zA-Z]+|%[0-9]+|%%')
def tokens(s):return Counter(TOKEN.findall(s))

def prepare_locales(jar,apk,final):
    prefix='assets/800x480/'
    base=read_groups(jar.read('EN'))
    original=read_groups(apk.read(prefix+'EN'))
    spanish=read_groups(apk.read(prefix+'LATAM'))
    target=read_groups(final)
    # Stable native IDs have priority; do not pick an arbitrary duplicate
    # translation when identical Spanish captions differ in another locale.
    candidates=defaultdict(list)
    for g,words in spanish.items():
        for i,word in enumerate(words):
            candidates[g,adapt(word)].append((g,i))
    aligned={}
    for g,words in base.items():
        for block in SequenceMatcher(None,words,original[g],autojunk=False).get_matching_blocks():
            for d in range(block.size):
                aligned[g,block.a+d]=(g,block.b+d)
    glyphs=set(font_map(entries(jar.read('2'))[-1]))
    outputs={}
    report={}
    for code in LANGUAGES:
        source=read_groups(apk.read(prefix+code))
        if set(source)!=set(spanish) or any(len(source[g])!=len(spanish[g]) for g in spanish):
            raise ValueError('Mismatched APK language IDs: '+code)
        groups={}
        unresolved=[]
        missing=set()
        translated=0
        for g,rows in target.items():
            output=[]
            for i,text in enumerate(rows):
                value=text
                if code!='LATAM':
                    pos=aligned.get((g,i))
                    options=candidates[g,text]
                    # For shared entries check the final wording against the
                    # exact APK text first; modified offline strings must not
                    # accidentally reintroduce old billing or online prompts.
                    if pos in options:
                        value=source[pos[0]][pos[1]]
                    elif options:
                        choices={source[a][b] for a,b in options}
                        if len(choices)==1:value=next(iter(choices))
                    if not options or (pos not in options and len({source[a][b] for a,b in options})>1) or tokens(value)!=tokens(text):
                        value=text
                        if text.strip():unresolved.append((g,i))
                    else:translated+=1
                missing.update(ch for ch in value if ch.isprintable() and ord(ch) not in glyphs and ch!=' ')
                output.append(value)
            groups[g]=output
        binary=write_groups(groups)
        if read_groups(binary)!=groups:raise ValueError('Locale round trip: '+code)
        outputs[code]=binary
        report[code]={'total':sum(map(len,groups.values())),'matchedOriginal':translated if code!='LATAM' else sum(map(len,groups.values())),
                      'unresolved':unresolved,'missingNativeGlyphs':''.join(sorted(missing)),
                      'playableValidated':False}
    return outputs,report
