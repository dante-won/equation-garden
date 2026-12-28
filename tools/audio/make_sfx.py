# 증명 화면의 효과음 네 개를 만든다(WAV). 앱에는 OGG 로 넣는다:
#   python3 make_sfx.py && for f in sfx_*.wav; do ffmpeg -y -i $f -c:a libvorbis -q:a 4 ${f%.wav}.ogg; done
# 만든 OGG 는 shared/src/androidMain/res/raw/ 에 둔다.
import numpy as np, wave, sys
SR=44100
def env(n,a=0.004,d=6.0):
    t=np.arange(n)/SR
    return np.minimum(t/a,1.0)*np.exp(-d*t)
def bell(f,dur,d=6.0,amp=1.0):
    n=int(SR*dur); t=np.arange(n)/SR
    s=np.sin(2*np.pi*f*t)+0.35*np.sin(2*np.pi*2*f*t)*np.exp(-4*t)+0.12*np.sin(2*np.pi*3.01*f*t)*np.exp(-8*t)
    return amp*s*env(n,d=d)
def mix(parts,total):
    out=np.zeros(int(SR*total))
    for off,s in parts:
        i=int(SR*off); out[i:i+len(s)]+=s[:len(out)-i]
    return out
def save(name,x,peak=0.5):
    x=x/np.max(np.abs(x))*peak
    k=int(SR*0.01); x[-k:]*=np.linspace(1,0,k)
    w=wave.open(name+'.wav','wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((x*32767).astype('<i2').tobytes()); w.close()
# 카드 놓기: 짧고 부드러운 나무 톡
n=int(SR*0.09); t=np.arange(n)/SR
card=np.sin(2*np.pi*(520*np.exp(-18*t))*t)*np.exp(-45*t)+0.25*np.random.default_rng(1).standard_normal(n)*np.exp(-160*t)
save('sfx_card',card,0.35)
# 수가 통함: 두 음이 올라가는 칼림바
save('sfx_ok',mix([(0,bell(659.25,0.35,9)),(0.09,bell(987.77,0.45,8))],0.6),0.45)
# 수가 통하지 않음: 낮고 무른 두 음이 내려감
save('sfx_bad',mix([(0,bell(233.08,0.25,12)),(0.10,bell(196.0,0.35,10))],0.5),0.40)
# 판을 깸: 다장조 아르페지오
notes=[523.25,659.25,783.99,1046.5,1318.5]
save('sfx_clear',mix([(i*0.11,bell(f,1.2,3.5,1-0.08*i)) for i,f in enumerate(notes)],1.9),0.5)
