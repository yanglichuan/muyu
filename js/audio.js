export function createAudio() {
  let ctx = null;
  let noise = null;

  function context() {
    if (ctx) return ctx;
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return null;
    ctx = new AudioCtx();
    const length = Math.max(1, Math.floor(ctx.sampleRate * 0.08));
    noise = ctx.createBuffer(1, length, ctx.sampleRate);
    const data = noise.getChannelData(0);
    for (let i = 0; i < length; i += 1) data[i] = Math.random() * 2 - 1;
    return ctx;
  }

  function tone(c, { freq, vol, attack, duration, type = "sine", slide }) {
    const t = c.currentTime;
    const osc = c.createOscillator();
    const gain = c.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(Math.max(40, freq), t);
    if (slide) osc.frequency.exponentialRampToValueAtTime(Math.max(40, slide), t + duration);
    gain.gain.setValueAtTime(0.0001, t);
    gain.gain.exponentialRampToValueAtTime(Math.max(0.0001, vol), t + attack);
    gain.gain.exponentialRampToValueAtTime(0.0001, t + duration);
    osc.connect(gain).connect(c.destination);
    osc.start(t);
    osc.stop(t + duration + 0.02);
  }

  return {
    resume() {
      const c = context();
      if (c && c.state === "suspended") c.resume();
    },
    playKnock(preset, volume, { crit = false, milestone = false } = {}) {
      try {
        const vol = Number(volume);
        if (!Number.isFinite(vol) || vol <= 0.001) return;
        const c = context();
        if (!c || !noise) return;
        const t = c.currentTime;
        const pitch = (crit ? 1.16 : 1) * (0.97 + Math.random() * 0.06);
        tone(c, {
          freq: 146 * pitch,
          slide: 64,
          vol: vol * 0.5,
          attack: 0.006,
          duration: 0.18,
        });
        const src = c.createBufferSource();
        src.buffer = noise;
        const filter = c.createBiquadFilter();
        filter.type = "bandpass";
        filter.frequency.value = (preset === "ether" ? 880 : 460) * pitch;
        filter.Q.value = preset === "ether" ? 0.55 : 1.05;
        const gain = c.createGain();
        gain.gain.setValueAtTime(vol * (preset === "ether" ? 0.1 : 0.26), t);
        gain.gain.exponentialRampToValueAtTime(0.0001, t + 0.07);
        src.connect(filter).connect(gain).connect(c.destination);
        src.start(t);
        src.stop(t + 0.08);
        if (preset === "bell") {
          tone(c, { freq: 784, vol: vol * 0.1, attack: 0.012, duration: 0.42 });
        }
        if (preset === "ether") {
          tone(c, { freq: 392 * pitch, vol: vol * 0.08, attack: 0.02, duration: 0.36, type: "triangle" });
        }
        if (milestone) {
          tone(c, { freq: 523.25, vol: vol * 0.2, attack: 0.02, duration: 0.9 });
        }
      } catch {
        /* 声音失败时，敲击本身仍然算数 */
      }
    },
    playTick(kind, volume) {
      try {
        const vol = Number(volume);
        if (!Number.isFinite(vol) || vol <= 0.001) return;
        const c = context();
        if (!c) return;
        tone(c, {
          freq: kind === "count" ? 620 : 880,
          vol: vol * 0.12,
          attack: 0.004,
          duration: 0.07,
        });
      } catch {
        /* 节拍器是辅助，失败就只看圈 */
      }
    },
  };
}
