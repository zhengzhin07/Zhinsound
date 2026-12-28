"""Offline sound effects for touch playback checks. Filtered noise, no recordings."""
import numpy as np
from scipy.signal import butter, sosfilt
from pathlib import Path
import subprocess

rate = 24000
frames = rate * 36
t = np.arange(frames) / rate
rng = np.random.default_rng(865)
def sound(lo, hi):
    y = sosfilt(butter(2, [lo,hi], btype="band", fs=rate, output="sos"), rng.standard_normal(frames))
    return y / np.std(y)
def swell(seconds, shift=0):
    return .5 + .5*np.sin(2*np.pi*t/seconds + shift + .35*np.sin(t*.79))
def drops(count, freq, decay):
    d = np.zeros(frames)
    tt = np.arange(int(rate*.15))/rate
    for i in rng.integers(0,frames-len(tt),count):
        f = freq*rng.uniform(.48,1.7)
        d[i:i+len(tt)] += rng.random()**2 * np.sin(2*np.pi*f*tt*(1+.8*tt))*np.exp(-decay*tt)
    return d
def scene(i):
    rumble,breeze,air = sound(70,270),sound(230,900),sound(1000,7150)
    if i == 0:
        x=swell(7.6)
        return (.22+.65*x)*rumble+.45*breeze*x+.49*air*swell(7.6,-.65)**2
    if i == 1:
        return .42*breeze+.35*air+.23*rumble+2*drops(2700,1430,130)+1.4*drops(750,480,44)
    if i == 2:
        return (.44*rumble+.33*breeze)*(.3+.7*swell(13))+.28*sound(900,3600)*swell(3.9)*swell(7)
    if i == 3:
        return (.24+.35*swell(4.5))*rumble+.23*breeze+.20*air*swell(4.5,-.7)+1.7*drops(810,1080,116)
    if i == 4:
        return .4*rumble+.15*air+.25*breeze + .75*sound(65,175)*swell(12)**5+.1*sound(3700,5250)*swell(.175)*swell(4)
    return .18*rumble+.33*breeze+.31*air+2.3*drops(3900,720,90)
for i in range(6):
    y=scene(i)
    y = .31*np.tanh(y/np.std(y)*.30) * np.minimum(1, np.minimum(t,36-t)*4)
    subprocess.run(["ffmpeg","-v","error","-y","-f","f32le","-ar",str(rate),"-ac","1","-i","pipe:0","-c:a","aac","-b:a","64k","-movflags","+faststart",str(Path(__file__).parent / "media" / f"s{i}.m4a")],input=y.astype("<f4").tobytes(),check=True)
