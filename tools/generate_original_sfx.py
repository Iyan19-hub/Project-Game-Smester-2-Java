from pathlib import Path
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

SR = 22050
OUT = Path('res/audio/sfx')
OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(40721)

def env(n, attack=0.01, release=0.15):
    a = max(1, int(SR * attack))
    r = max(1, int(SR * release))
    e = np.ones(n)
    e[:min(a,n)] = np.linspace(0,1,min(a,n))
    rr = min(r,n)
    e[-rr:] *= np.linspace(1,0,rr)**1.5
    return e

def tone(freq, dur, amp=1.0, phase=0.0, decay=None, wave='sine'):
    n = int(SR*dur); t=np.arange(n)/SR
    if wave=='triangle':
        x=2/np.pi*np.arcsin(np.sin(2*np.pi*freq*t+phase))
    elif wave=='square':
        x=np.sign(np.sin(2*np.pi*freq*t+phase))
    else:
        x=np.sin(2*np.pi*freq*t+phase)
    if decay is not None: x*=np.exp(-t/decay)
    return amp*x

def chirp(f0,f1,dur,amp=1.0,curve=1.0):
    n=int(SR*dur); t=np.arange(n)/SR
    phase=2*np.pi*(f0*t + (f1-f0)*t**(curve+1)/((curve+1)*dur**curve))
    return amp*np.sin(phase)

def noise(dur, amp=1.0, low=None, high=None):
    n=int(SR*dur); x=rng.normal(0,1,n)
    if low or high:
        ny=SR/2
        if low and high: sos=butter(3,[low/ny,high/ny],btype='bandpass',output='sos')
        elif low: sos=butter(3,low/ny,btype='highpass',output='sos')
        else: sos=butter(3,high/ny,btype='lowpass',output='sos')
        x=sosfilt(sos,x)
    m=np.max(np.abs(x)) or 1
    return amp*x/m

def mix(parts, dur=None):
    length=max((offset+len(x) for offset,x in parts), default=1)
    if dur is not None: length=max(length,int(SR*dur))
    y=np.zeros(length)
    for off,x in parts: y[off:off+len(x)]+=x
    return y

def at(sec): return int(sec*SR)

def save(name,x, peak=0.9):
    x=np.asarray(x,dtype=float)
    x=np.nan_to_num(x)
    m=np.max(np.abs(x)) or 1
    x=np.clip(x/m*peak,-1,1)
    wavfile.write(OUT/name,SR,(x*32767).astype(np.int16))

# UI
x=mix([(0,tone(740,.07,.7,decay=.045)),(0,tone(1110,.05,.25,decay=.035))]); save('ui_move.wav',x,.48)
x=mix([(0,tone(523.25,.18,.7,decay=.16)),(at(.055),tone(783.99,.20,.55,decay=.18)),(at(.11),tone(1046.5,.23,.35,decay=.20))]); save('ui_confirm.wav',x,.62)
x=mix([(0,chirp(520,240,.18,.8)),(0,noise(.12,.18,1200,5000))]); save('ui_back.wav',x*env(len(x),.003,.12),.52)
x=mix([(0,noise(.24,.55,500,5000)),(0,chirp(1500,700,.20,.25))]); save('page_open.wav',x*env(len(x),.005,.18),.45)
x=mix([(0,tone(330,.10,.5,decay=.07)),(at(.05),tone(220,.16,.5,decay=.12))]); save('pause.wav',x,.48)

# movement / world
x=mix([(0,noise(.11,.65,100,1200)),(0,tone(120,.08,.5,decay=.04)),(at(.025),tone(950,.035,.14,decay=.02))]); save('footstep_wood.wav',x*env(len(x),.002,.08),.48)
x=mix([(0,chirp(350,1800,.32,.65)),(0,noise(.34,.65,700,7000))]); save('cast_swish.wav',x*env(len(x),.008,.20),.68)
x=mix([(0,noise(.40,.7,120,3500)),(0,tone(120,.32,.35,decay=.16)),(at(.08),chirp(800,200,.18,.25))]); save('bobber_splash.wav',x*env(len(x),.003,.28),.72)
x=mix([(0,tone(880,.22,.55,decay=.15)),(at(.06),tone(1320,.20,.45,decay=.14)),(0,noise(.28,.32,500,4500)),(at(.10),tone(170,.20,.25,decay=.12))]); save('fish_bite.wav',x,.78)
x=mix([(0,noise(.15,.75,600,8000)),(0,chirp(260,1100,.12,.48)),(at(.06),tone(180,.12,.25,decay=.06))]); save('hook_set.wav',x*env(len(x),.001,.10),.70)

# minigame
clicks=[]
for i in range(4):
    clicks.append((at(i*.035), tone(1350+i*90,.025,.48,decay=.012)))
    clicks.append((at(i*.035), noise(.024,.25,1800,8000)))
save('reel_tick.wav',mix(clicks),.52)
x=mix([(0,chirp(240,430,.28,.45)),(0,tone(120,.30,.28,decay=.20)),(0,noise(.25,.16,100,900))]); save('line_tension.wav',x*env(len(x),.015,.20),.46)
x=mix([(0,noise(.28,.62,120,2600)),(at(.08),noise(.24,.55,300,5000)),(at(.04),tone(160,.24,.3,decay=.13))]); save('fish_struggle.wav',x*env(len(x),.002,.18),.58)

# outcomes
notes=[523.25,659.25,783.99,1046.5]
parts=[]
for i,f in enumerate(notes): parts.append((at(i*.12),tone(f,.42,.55,decay=.28)))
parts += [(at(.02),noise(.12,.16,3500,9000)),(at(.38),noise(.22,.12,3500,9000))]
save('catch_success.wav',mix(parts),.72)
parts=[]
for i,f in enumerate([440,349.23,293.66,220]): parts.append((at(i*.11),tone(f,.30,.5,decay=.20)))
parts.append((0,noise(.5,.10,100,900)))
save('catch_fail.wav',mix(parts),.55)

# shop / economy
x=mix([(0,tone(740,.35,.5,decay=.25)),(at(.04),tone(1110,.32,.35,decay=.23)),(at(.11),tone(1480,.28,.24,decay=.20)),(0,noise(.12,.10,2000,7000))]); save('shop_open.wav',x,.58)
x=mix([(0,tone(310,.16,.45,decay=.10)),(at(.05),tone(220,.18,.42,decay=.12)),(0,noise(.12,.18,150,1200))]); save('shop_close.wav',x,.48)
parts=[]
for i,f in enumerate([1400,1750,1200,2100,1600]):
    parts.append((at(i*.045),tone(f,.20,.45,decay=.09)))
    parts.append((at(i*.045),noise(.035,.12,2500,9000)))
save('sell_fish.wav',mix(parts),.68)
parts=[]
for i,f in enumerate([392,523.25,659.25,783.99,1046.5]): parts.append((at(i*.08),tone(f,.30,.45,decay=.20)))
parts.append((0,noise(.50,.10,4000,10000)))
save('buy_upgrade.wav',mix(parts),.68)

# travel / qte
x=mix([(0,chirp(110,185,.72,.4)),(0,tone(82.4,.80,.35,decay=.65)),(0,noise(.8,.2,80,900))]); save('area_travel.wav',x*env(len(x),.03,.42),.58)
x=mix([(0,tone(880,.12,.55,decay=.08)),(at(.04),tone(1320,.14,.35,decay=.09))]); save('qte_correct.wav',x,.52)
x=mix([(0,chirp(300,120,.24,.65)),(0,noise(.18,.20,300,2500))]); save('qte_wrong.wav',x*env(len(x),.002,.16),.58)

print('generated', len(list(OUT.glob('*.wav'))), 'effects')
