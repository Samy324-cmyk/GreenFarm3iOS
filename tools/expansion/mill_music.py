"""La rueda del río. Original score and instruments for the watermill lesson.

24 bars of lightly swung 4/4 in G. All voices are synthesized at build time
from this score. Nothing is sampled from another track or required at runtime.
"""
from array import array
from io import BytesIO
from math import exp, sin, sqrt, tanh, tau
from random import Random
import sys
import wave

_RATE = 32000
_EIGHTH = 30 / 132
# A dot sustains the preceding note and a dash leaves a rest.
_SCORE = (
    ("G",  "B4 .  G4 A4 B4 D5 .  B4"),
    ("D/F","A4 .  .  F#4 A4 .  -  D4"),
    ("Em", "G4 .  B4 .  A4 G4 E4 ."),
    ("CD", "-  E4 G4 E4 F#4 .  A4 ."),
    ("G",  "B4 .  G4 A4 B4 D5 .  B4"),
    ("Am", "C5 .  .  E5 D5 C5 B4 A4"),
    ("D7", "A4 .  D4 .  F#4 A4 C5 A4"),
    ("GD", "G4 .  .  .  -  A4 B4 C5"),
    ("C",  "E5 .  .  G5 E5 .  D5 ."),
    ("G/B","B4 .  D5 .  G4 .  .  -"),
    ("Am", "C5 .  A4 B4 C5 E5 .  C5"),
    ("D7", "D5 .  .  .  -  D5 E5 F#5"),
    ("Em", "G5 .  .  E5 D5 .  B4 ."),
    ("C",  "E5 .  C5 .  A4 .  .  -"),
    ("A7", "A4 .  C#5 . E5 D5 C#5 B4"),
    ("D7", "A4 .  .  .  D4 .  F#4 A4"),
    ("G",  "B4 .  G4 A4 B4 D5 .  B4"),
    ("D/F","A4 .  .  F#4 A4 .  -  D4"),
    ("Em", "G4 .  B4 .  A4 G4 E4 ."),
    ("CD", "-  E4 G4 E4 F#4 .  A4 ."),
    ("G/B","B4 .  D5 B4 A4 G4 D4 ."),
    ("Am", "E4 .  G4 A4 C5 .  B4 A4"),
    ("D7", "F#4 .  D4 .  D5 C5 B4 A4"),
    ("G",  "G4 .  B4 D5 G5 .  .  ."),
)
# A lighter answer to the main phrase for Cindy and the mailbox.
_REPRISE = (
    ("G",  "B4 .  G4 A4 B4 D5 .  B4"),
    ("C",  "E5 .  D5 C5 G4 .  .  -"),
    ("Em", "B4 .  D5 E5 G5 .  E5 ."),
    ("Am", "C5 .  A4 G4 E4 .  G4 A4"),
    ("D7", "F#4 A4 C5 D5 F#5 .  E5 D5"),
    ("G",  "B4 .  D5 .  G4 .  .  ."),
)
# Bass on beats 1 and 3, followed by the guitar's four upper strings.
_CHORDS = {
    "G":   "G2 D3 B3 D4 G4 B4",
    "G/B": "B2 D3 B3 D4 G4 B4",
    "D/F": "F#2 A2 A3 D4 F#4 A4",
    "D7":  "D2 A2 A3 C4 F#4 A4",
    "Em":  "E2 B2 G3 B3 E4 G4",
    "C":   "C3 G2 G3 C4 E4 G4",
    "Am":  "A2 E3 A3 C4 E4 G4",
    "A7":  "A2 E3 G3 C#4 E4 A4",
}


def _pitch(token):
    return (int(token[-1])+1)*12 + "C D EF G A B".index(token[0]) + int("#" in token)


def _table(harmonics):
    return tuple(sum(a*sin((i+1)*tau*j/2048 + i*i*.67) for i,a in enumerate(harmonics))
                 for j in range(2048))


def _tone(kind, key, tables):
    """Short-lived high partials over a darker sustained body."""
    notes = array("f")
    freq = 440 * 2**((key-69)/12)
    fundamental, bright = tables[kind]
    # Attack, body falloff, high-frequency falloff, max duration, tuning pair.
    attack, decay, transient, length, detune = {
        "guitar": (.003, .24, .046, .65, .0016),
        "pick":   (.002, .33, .066, .92, .0035),
        "bass":   (.006, .28, .065, .67, .0003),
        "flute":  (.035, 2.5, .140, 1.05, .0004),
        "pad":    (.126, 1.6, .400, 1.99, .0046),
    }[kind]
    phase = .0
    hertz = freq*2048/_RATE
    rng = Random(key*19)
    air = .0
    for i in range(round(length*_RATE)):
        t = i/_RATE
        if kind == "flute":
            drift = .005*sin(tau*(4.9*t+.2*t*t)) * min(1, t*6)
            phase += hertz*(1 + drift - .041*exp(-43*t))
            air = .75*air + .25*(rng.random()-.5)
            noise = air*(.20+.8*exp(-23*t))
        else:
            phase += hertz*(1+.012*exp(-110*t))
            noise = 0
        a = int(phase) & 2047
        b = int(phase*(1+detune)) & 2047
        played = (fundamental[a]+.72*fundamental[b])/1.72
        bite = (bright[a]+.61*bright[b])/1.61
        level = 1 - exp(-2*t/attack)
        notes.append(level*(played*exp(-t/decay) + bite*exp(-t/transient) + noise))
    return notes


def _mallet(key, bell):
    # The wooden tongue and small metal bells have inharmonic overtones.
    f = tau*440*2**((key-69)/12)
    result = array("f")
    length = 1.12 if bell else .58
    for i in range(round(length*_RATE)):
        t = i/_RATE
        x = t*f
        if bell:
            sample = (.64*sin(x)+.36*sin(x*1.002))*exp(-3*t)
            sample += .3*sin(x*2.71)*exp(-6*t)+.15*sin(x*4.12)*exp(-20*t)
        else:
            sample = sin(x + .3*(1-exp(-160*t)))*exp(-8*t)
            sample += .54*sin(x*3.96)*exp(-34*t)+.33*sin(x*6.17)*exp(-84*t)
        result.append(sample*(1-exp(-1400*t)))
    return result


def _percussion(kind, variant):
    rng = Random(9300+variant)
    result = array("f")
    prev = smooth = 0
    for i in range(round(.26*_RATE)):
        t = i/_RATE
        r = rng.random()*2-1
        smooth = .68*smooth+.32*r
        if kind == "seed":
            env = 0
            for time, amplitude in ((.002,1),(.011,.55),(.022,.68),(.046,.35)):
                u = t-time
                if u>=0:
                    env += amplitude*exp(-73*u)*(1-exp(-320*u))
            hit = (r-prev)*env
        elif kind == "brush":
            hit = (smooth+.15*(r-prev))*(exp(-20*t)+.36*exp(-250*abs(t-.02)))
            hit += .35*sin(tau*t*238)*exp(-49*t)
        elif kind == "block":
            hit = (.75*sin(tau*t*924)+.5*sin(tau*t*1264))*exp(-110*t) + smooth*exp(-320*t)
        else:
            hit = sin(tau*(84*t-.88*exp(-84*t)))*exp(-20*t)
            hit += .38*sin(tau*t*174)*exp(-41*t) + .58*smooth*exp(-140*t)
        prev = r
        result.append(hit*(1-exp(-2000*t)))
    return result


def tutorial_music():
    """Play once as the letter or the first lesson opens."""
    return _render(_SCORE, False)


def tutorial_reprise():
    return _render(_REPRISE, True)


def _render(score, short):
    frames = round((len(score)*8*_EIGHTH+.52)*_RATE)
    mix = [0.] * frames
    rng = Random(1931)
    tables = {
        name: (_table(low),_table(high)) for name,low,high in (
            ("guitar",(1,.44,.25,.09),(.12,.3,.22,.39,.14,.15,.05,.13,.07,.032)),
            ("pick",(1,.33,.12,.045),(.14,.27,.37,.17,.23,.08,.07,.13,.04,.022)),
            ("bass",(1,.84,.25,.09),(.03,.09,.47,.58,.12,.16,.15,.06)),
            ("flute",(1,.15,.13,.02),(.05,.13,.145,.017,.012)),
            ("pad",(1,.64,.31,.27,.17,.14,.06,.05),(.12,.12,.21,.07,.08,.06,.03)),
        )
    }
    cache = {}

    def play(kind, key, pos, gain, sustain=2., delay=0.):
        if (kind,key) not in cache:
            if kind in tables:
                v = _tone(kind,key,tables)
            elif kind in ("wood","bell"):
                v = _mallet(key, kind=="bell")
            else:
                v = _percussion(kind,key)
            cache[kind,key] = v
        v = cache[kind,key]
        swing = .016 if int(pos)%2 else 0.
        start = round((.01+pos*_EIGHTH+swing+delay+rng.uniform(-.005,.005))*_RATE)
        gain *= rng.uniform(.93,1.05)
        tail = .14 if kind=="pad" else .063 if kind=="flute" else .036
        count = min(frames-start,len(v),round((sustain*_EIGHTH+tail)*_RATE))
        fade = max(0,count-round(tail*_RATE))
        for i in range(fade):
            mix[start+i] += v[i]*gain
        step = gain/(count-fade)
        for i in range(fade,count):
            mix[start+i] += v[i]*(count-i)*step

    for bar,(chord,melody) in enumerate(score):
        base = bar*8
        bridge = 8<=bar<16 or short and 1<=bar<5
        ending = bar==len(score)-1
        for half in range(2):
            pos = base+half*4
            harmony = chord[half] if chord in ("CD","GD") else chord
            if harmony=="D":
                harmony="D7"
            bass,alternate,*strings = map(_pitch,_CHORDS[harmony].split())
            root = bass if half==0 or chord in ("CD","GD") else alternate
            hush = ending and half==1
            if hush:
                root=bass
                for n,key in enumerate(strings):
                    play("guitar",key,pos,.27,3.,.012*n)
                play("bell",_pitch("G5"),pos,.19,5)
            play("bass",root,pos, .65 if half else .81, 1.28 if half else 1.87)
            play("kick",bar%3,pos,.25 if half else .39)
            play("guitar",strings[half],pos,.35,1.72)
            if not hush:
                for n,key in enumerate(strings):
                    play("guitar",key,pos+2,.20 if bridge else .25,.76,.009*n)
                if (bar+half)%3!=2:
                    play("guitar",strings[2+half],pos+3,.21,1.16)
                for offset in range(4):
                    play("seed",(bar+offset)%5,pos+offset,(.024,.055,.043,.071)[offset])
                play("brush",bar%3,pos+2,.19)
                if half or bar%2:
                    play("block",0,pos+2,.13)
            if bridge or (bar%4==3 and not ending) or bar>=20:
                if not half or chord in ("GD","CD"):
                    for key in strings[:3]:
                        play("pad",key,pos,.082,3.8 if chord in ("GD","CD") else 7.7)
        tones = melody.split()
        for offset,token in enumerate(tones):
            if token in ".-":
                continue
            length = 1
            while offset+length<8 and tones[offset+length]==".":
                length += 1
            key = _pitch(token)
            pos = base+offset
            amp = 1 if offset==0 else .92 if offset%2==0 else .83
            if bridge:
                play("flute",key,pos,.52*amp,length-.19)
                play("pick",key-12,pos,.33*amp,length-.17)
                if offset==0 or length>1:
                    play("wood",key-12,pos,.29*amp)
            else:
                play("pick",key,pos,.72*amp,length-.16)
                play("wood",key-12,pos,.56*amp,1.86)
                if bar>=16 and (offset==0 or length>1):
                    play("flute",key,pos,.24*amp,length-.19)
            if (offset==0 and bar in (0,4,8,12,16,20,23)) or (offset==5 and bar in (0,4,16)):
                play("bell",key+12,pos,.115,4.2,.014)
        if bar in (1,5,9,13,17,21):
            for n in range(3):
                play("wood",strings[3-n],base+5+n,.22,.65)
        if bar in (3,7,11,15,19,22):
            play("brush",0,base+7.5,.092,.4)
            play("block",0,base+7.5,.084,.4)

    # Short room reflections. Keep the final chord's decay out of the attack.
    for delay,amount in ((.029,.135),(.043,.108),(.079,.085),(.133,.061)):
        n = round(delay*_RATE)
        for i in range(n,frames):
            mix[i] += mix[i-n]*amount
    fade = round(.4*_RATE)
    for i in range(fade):
        mix[frames-1-i] *= i/fade
    level = .093/sqrt(sum(v*v for v in mix)/frames)
    pcm = array("h",(round(24000*tanh(x*level*32768/24000)) for x in mix))
    if sys.byteorder!="little":
        pcm.byteswap()
    out = BytesIO()
    with wave.open(out,"wb") as audio:
        audio.setparams((1,2,_RATE,0,"NONE","not compressed"))
        audio.writeframes(pcm.tobytes())
    return out.getvalue()
