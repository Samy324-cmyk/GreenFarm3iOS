"""Original watermill Foley and short musical cues, rendered at build time.

Only oscillators, resonant filtered noise and a seeded random stream are used.
The pitched cues share the tutorial's G major palette and 132 bpm pulse.
"""
from array import array
from io import BytesIO
from math import cos, exp, sin, sqrt, tanh, tau
from random import Random
import sys
import wave


RATE = 32000
BEAT = 60 / 132
G, A, B, D, E = (440 * 2 ** (step / 12) for step in (-2, 0, 2, 5, 7))


class _Sound:
    def __init__(self, duration, seed, loop=False):
        self.samples = [0.0] * round(duration * RATE)
        self.loop = loop
        self.rng = Random(seed)

    def _add(self, at, values):
        # Wrap whole events (including their tails) across the wheel seam.
        samples = self.samples
        n = len(samples)
        pos = round(at * RATE)
        if self.loop:
            pos %= n
        for v in values:
            if pos == n:
                if not self.loop:
                    break
                pos = 0
            samples[pos] += v
            pos += 1

    def tone(self, at, hz, gain, decay, attack=.001, bend=0.0, phase=0.0):
        """A struck mode. Its initial pitch offset dissipates with the impact."""
        def voice():
            angle = phase
            step = tau * hz / RATE
            offset = step * bend
            glide = exp(-1 / (RATE * decay * .54))
            envelope = exp(-1 / (RATE * decay))
            amp = gain
            ramp = 1 / (RATE * attack)
            for i in range(round(7 * RATE * decay)):
                yield amp * sin(angle) * min(1., i * ramp)
                angle += step + offset
                amp *= envelope
                offset *= glide
        self._add(at, voice())

    def noise(self, at, hz, gain, decay, attack=.0007, q=.72):
        """Damped band-pass burst, from soft cloth friction to a nail click."""
        w = tau * hz / RATE
        alpha = sin(w) / (2 * q)
        a1 = 2 * cos(w) / (1 + alpha)
        a2 = (alpha - 1) / (alpha + 1)
        b = sqrt(3 * alpha / (1 + alpha))
        def voice():
            random = self.rng.random
            x1 = x2 = y1 = y2 = 0.
            envelope = exp(-1 / (RATE * decay))
            amp = gain
            ramp = 1 / (RATE * attack)
            for i in range(round(6 * RATE * decay)):
                x = 2 * random() - 1
                y = b * (x - x2) + a1 * y1 + a2 * y2
                yield y * amp * min(1., i * ramp)
                x2, x1, y2, y1 = x1, x, y1, y
                amp *= envelope
        self._add(at, voice())

    def wood(self, at, hz, gain):
        self.noise(at, 3240, .34 * gain, .008)
        self.noise(at, 620, .23 * gain, .023)
        for ratio, weight, decay in ((1, 1, .044), (1.65, .51, .028),
                                     (2.71, .62, .017), (4.1, .29, .011)):
            self.tone(at, hz * ratio, weight * gain, decay, bend=.14)

    def bell(self, at, hz, gain, sustain=.18):
        self.noise(at, 4400, .13 * gain, .007)
        for ratio, weight, duration in ((1, .86, 1), (1.004, .18, 1.2),
                                        (2.02, .28, .53), (2.76, .27, .32),
                                        (4.13, .14, .20), (5.43, .09, .14)):
            self.tone(at, hz * ratio, weight * gain, duration * sustain, .003)

    def pluck(self, at, hz, gain):
        self.noise(at, 1680, .12 * gain, .015)
        for h, weight in enumerate((1, .53, .18, .22, .08, .06), 1):
            self.tone(at, hz * h, weight * gain, .148 / sqrt(h), .003, .012)

    def water(self, at, length, gain):
        # Overlapping eddies, punctuated by air bubbles that rise in pitch
        # as they shrink. Many different sizes keep the wash irregular.
        u = self.rng.uniform
        for i in range(round(length * 9)):
            t = at + i / 9
            self.noise(t, u(240, 410), .19 * gain, .14, .08)
            self.noise(t, u(1480, 3100), .074 * gain, .105, .081)
        for _ in range(round(length * 95)):
            t = at + u(0, length)
            hz = 340 * 2 ** u(0, 3.8)
            strength = gain * u(.08, .33) * sqrt(520 / hz)
            self.tone(t, hz, strength, u(5, 14) / hz, .00065, u(-.36, -.11))

    def wav(self, rms_db):
        # Three quiet early reflections place these sounds in the same room.
        dry = self.samples[:]
        for delay, strength in ((.017, .13), (.039, -.076), (.064, .048)):
            self._add(delay, (strength * value for value in dry))
        samples = self.samples
        if not self.loop:
            for i in range(round(RATE * .052)):
                samples[-1-i] *= i / (RATE * .052)
        scale = 10 ** (rms_db / 20) / sqrt(sum(v*v for v in samples) / len(samples))
        # Soft peak protection leaves room for the game's concurrent music.
        pcm = array('h', (round(24575 * tanh(v * scale / .75)) for v in samples))
        if sys.byteorder != "little":
            pcm.byteswap()
        result = BytesIO()
        with wave.open(result, "wb") as stream:
            stream.setparams((1, 2, RATE, len(pcm), "NONE", ""))
            stream.writeframes(pcm.tobytes())
        return result.getvalue()


def _letter():
    s = _Sound(.95, 11)
    # Two folds of paper, then an upbeat chime.
    for start in (0., .124):
        s.noise(start, 980, .34, .048, .018)
        for i in range(16):
            s.noise(start + i * .005, s.rng.uniform(1700, 5600),
                    s.rng.uniform(.04, .23), .005)
    s.bell(.176, G*2, .53, .105)
    s.bell(.277, B*2, .56, .147)
    return s.wav(-21)


def _crate(part):
    s = _Sound(.97 if part else .69, 34)
    s.wood(0, 243, .67)
    s.wood(.051, 278, .23)
    s.noise(.037, 1120, .20, .046, .025)
    if part:
        s.wood(.129, 202, .48)
        for i, note in enumerate((G, B, D*2)):
            s.pluck(.117 + i * .079, note, .73)
        s.bell(.274, 2*D, .59, .13)
    else:
        # Loose tin bouncing in an empty crate.
        for i, at in enumerate((.108, .213, .271, .304)):
            gain = .59 ** i
            s.noise(at, 3700, .22 * gain, .019)
            for hz in (299, 434, 711, 1540, 2124):
                s.tone(at, hz, gain * .25, .053, bend=.065)
    return s.wav(-21)


def _build():
    s = _Sound(1.17, 43)
    for at, pitch, volume in ((0, 195, .73), (.208, 215, .8), (.458, 241, .93),
                              (.773, 171, 1.2)):
        s.noise(at, 4800, volume * .25, .01)
        s.wood(at, pitch, volume)
        s.tone(at, 2330 + 2*pitch, volume * .18, .045)
        s.wood(at + .047, 309, volume * .17)
    return s.wav(-19)


def _celebrate(restored):
    s = _Sound(2.14 if restored else 1.73, 73 if restored else 74)
    if restored:
        s.wood(0, 136, 1.24)
        s.water(.02, 1.2, .72)
        s.noise(.113, 2000, .47, .17, .138)
        melody = (G, B, D, E, G*2)
    else:
        s.wood(0, 206, 1.)
        s.noise(.035, 1490, .24, .045)
        s.wood(.107, 310, .52)
        melody = (D, E, B, G)
    for i, note in enumerate(melody):
        t = .16 + i * BEAT / 2
        s.pluck(t, note, .71)
        s.bell(t, note*2, .46, .22 if i == len(melody)-1 else .097)
    for i, note in enumerate((G/2, D/2, G, B, D)):
        s.pluck(t + i * .014, note, .46)
    return s.wav(-20.5)


def _grind():
    # Two wheel turns with five wooden paddles. The axle, falling water and
    # turning stones wrap independently, without a fade or silent loop gap.
    length = 10 * BEAT
    s = _Sound(length, 95, loop=True)
    s.water(0, length, .77)
    u = s.rng.uniform
    for i in range(10):
        t = i * BEAT + u(-.02, .02)
        s.noise(t, 126, .39, .27, .18, 1.9)
        s.noise(t + .05, 460, .25, .14, .08)
        s.noise(t + .13, 2340, .13, .10, .05)
        s.wood(t + .08, u(135, 155), u(.32, .57))
        s.wood(t + u(.14, .19), u(215, 290), u(.11, .28))
        for _ in range(7):
            s.noise(t + u(.03, .18), u(550, 1250), u(.04, .12), .016)
    for at in (.3, .48, 2.62, 2.78):
        s.tone(at, 306 + u(-8, 8), .125, .079, .05, -.24)
        s.tone(at, 453 + u(-8, 8), .069, .078, .042, -.19)
    return s.wav(-25.5)


def _ready():
    s = _Sound(1.26, 82)
    s.wood(0, 350, .33)
    s.bell(0., 2*D, .72, .15)
    s.bell(BEAT / 2, 2*G, 1., .238)
    s.tone(BEAT / 2, G, .32, .143, .006)
    return s.wav(-21.5)


def _collect():
    s = _Sound(.96, 84)
    # The sack lands, the flour settles and the reward glints.
    s.noise(0, 1470, .43, .058, .047)
    s.noise(.083, 215, .64, .061, .008)
    s.tone(.08, 99, 1.05, .065, .006, .74)
    s.noise(.093, 3190, .18, .12, .037)
    for i, note in enumerate((B, D, G*2)):
        s.pluck(.14 + .07*i, note, .52)
    s.bell(.28, 2*G, .58, .125)
    return s.wav(-21.5)


def mill_effects():
    """Return standalone 32 kHz, 16-bit, mono WAVs for the mill campaign."""
    return {
        'letter': _letter(), 'junk': _crate(False), 'part': _crate(True),
        'build': _build(), 'restored': _celebrate(True), 'grind': _grind(),
        'ready': _ready(), 'collect': _collect(), 'deliver': _celebrate(False),
    }
