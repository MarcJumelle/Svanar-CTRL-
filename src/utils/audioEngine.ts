import { EQ_FREQUENCIES } from '../data/svanarData';
import type { TestSignalType } from '../types/svanar';

class SvanarAudioEngine {
  private ctx: AudioContext | null = null;
  private filters: BiquadFilterNode[] = [];
  private preampNode: GainNode | null = null;
  private pannerNode: StereoPannerNode | null = null;
  private analyser: AnalyserNode | null = null;
  private mediaElement: HTMLAudioElement | null = null;
  private mediaSource: MediaElementAudioSourceNode | null = null;
  private signalNodes: { stop: () => void } | null = null;

  private currentGains: number[] = Array(10).fill(0);
  private currentPreampDb = 0;
  private currentBalance = 0;
  private currentBypass = false;

  private ensureContext(): AudioContext {
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      this.ctx = new AudioCtx();

      this.preampNode = this.ctx.createGain();
      this.pannerNode = this.ctx.createStereoPanner();
      this.analyser = this.ctx.createAnalyser();
      this.analyser.fftSize = 1024;
      this.analyser.smoothingTimeConstant = 0.82;

      this.filters = EQ_FREQUENCIES.map((freq, index) => {
        const filter = this.ctx!.createBiquadFilter();
        filter.frequency.value = freq;
        if (index === 0) {
          filter.type = 'lowshelf';
        } else if (index === EQ_FREQUENCIES.length - 1) {
          filter.type = 'highshelf';
        } else {
          filter.type = 'peaking';
          filter.Q.value = 1.4;
        }
        filter.gain.value = 0;
        return filter;
      });

      // Chain: preamp -> filter[0..9] -> panner -> analyser -> destination
      let prev: AudioNode = this.preampNode;
      for (const filter of this.filters) {
        prev.connect(filter);
        prev = filter;
      }
      prev.connect(this.pannerNode);
      this.pannerNode.connect(this.analyser);
      this.analyser.connect(this.ctx.destination);

      this.applySettings();
    }

    if (this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  public attachMediaElement(el: HTMLAudioElement) {
    if (this.mediaElement === el && this.mediaSource) return;
    const ctx = this.ensureContext();
    this.mediaElement = el;
    if (!this.mediaSource && this.preampNode) {
      this.mediaSource = ctx.createMediaElementSource(el);
      this.mediaSource.connect(this.preampNode);
    }
  }

  public setEQ(gains: number[], preampDb: number, balance: number, bypass: boolean) {
    this.currentGains = [...gains];
    this.currentPreampDb = preampDb;
    this.currentBalance = balance;
    this.currentBypass = bypass;
    if (this.ctx) {
      this.applySettings();
    }
  }

  private applySettings() {
    if (!this.ctx || !this.preampNode || !this.pannerNode) return;
    const now = this.ctx.currentTime;

    const effectivePreamp = this.currentBypass ? 1 : Math.pow(10, this.currentPreampDb / 20);
    this.preampNode.gain.setTargetAtTime(effectivePreamp, now, 0.02);

    this.filters.forEach((filter, idx) => {
      const targetGain = this.currentBypass ? 0 : (this.currentGains[idx] ?? 0);
      filter.gain.setTargetAtTime(targetGain, now, 0.02);
    });

    this.pannerNode.pan.setTargetAtTime(this.currentBalance, now, 0.02);
  }

  public getAnalyser(): AnalyserNode | null {
    return this.analyser;
  }

  public resume() {
    const ctx = this.ensureContext();
    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
  }

  public stopTestSignal() {
    if (this.signalNodes) {
      this.signalNodes.stop();
      this.signalNodes = null;
    }
  }

  public playTestSignal(type: TestSignalType) {
    this.stopTestSignal();
    if (type === 'none') return;

    const ctx = this.ensureContext();
    if (!this.preampNode) return;

    const gainNode = ctx.createGain();
    gainNode.gain.value = 0.001;
    gainNode.gain.linearRampToValueAtTime(0.22, ctx.currentTime + 0.06);

    if (type === 'pink') {
      const bufferSize = ctx.sampleRate * 3;
      const buffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate);
      const data = buffer.getChannelData(0);
      let b0 = 0, b1 = 0, b2 = 0, b3 = 0, b4 = 0, b5 = 0, b6 = 0;
      for (let i = 0; i < bufferSize; i++) {
        const white = Math.random() * 2 - 1;
        b0 = 0.99886 * b0 + white * 0.0555179;
        b1 = 0.99332 * b1 + white * 0.0750759;
        b2 = 0.96900 * b2 + white * 0.1538520;
        b3 = 0.86650 * b3 + white * 0.3104856;
        b4 = 0.55000 * b4 + white * 0.5329522;
        b5 = -0.7616 * b5 - white * 0.0168980;
        data[i] = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.055;
        b6 = white * 0.115926;
      }
      const src = ctx.createBufferSource();
      src.buffer = buffer;
      src.loop = true;
      src.connect(gainNode);
      gainNode.connect(this.preampNode);
      src.start();
      this.signalNodes = {
        stop: () => {
          try {
            gainNode.gain.linearRampToValueAtTime(0.0001, ctx.currentTime + 0.05);
            src.stop(ctx.currentTime + 0.08);
          } catch {
            // already stopped
          }
          setTimeout(() => gainNode.disconnect(), 120);
        },
      };
      return;
    }

    if (type === 'sweep') {
      const osc = ctx.createOscillator();
      osc.type = 'sine';
      let cancelled = false;
      const runSweep = () => {
        if (cancelled) return;
        const start = ctx.currentTime;
        osc.frequency.cancelScheduledValues(start);
        osc.frequency.setValueAtTime(25, start);
        osc.frequency.exponentialRampToValueAtTime(18000, start + 6);
      };
      runSweep();
      const interval = window.setInterval(runSweep, 6200);
      osc.connect(gainNode);
      gainNode.connect(this.preampNode);
      osc.start();
      this.signalNodes = {
        stop: () => {
          cancelled = true;
          window.clearInterval(interval);
          try {
            gainNode.gain.linearRampToValueAtTime(0.0001, ctx.currentTime + 0.05);
            osc.stop(ctx.currentTime + 0.08);
          } catch {
            // already stopped
          }
          setTimeout(() => gainNode.disconnect(), 120);
        },
      };
      return;
    }

    if (type === 'left' || type === 'right') {
      const osc = ctx.createOscillator();
      const panner = ctx.createStereoPanner();
      osc.type = 'sine';
      osc.frequency.value = type === 'left' ? 440 : 523.25;
      panner.pan.value = type === 'left' ? -1 : 1;
      osc.connect(panner);
      panner.connect(gainNode);
      gainNode.connect(this.analyser ?? ctx.destination);
      osc.start();
      this.signalNodes = {
        stop: () => {
          try {
            gainNode.gain.linearRampToValueAtTime(0.0001, ctx.currentTime + 0.05);
            osc.stop(ctx.currentTime + 0.08);
          } catch {
            // already stopped
          }
          setTimeout(() => {
            panner.disconnect();
            gainNode.disconnect();
          }, 120);
        },
      };
      return;
    }

    if (type === 'sub') {
      const osc = ctx.createOscillator();
      osc.type = 'sine';
      osc.frequency.value = 60;
      osc.connect(gainNode);
      gainNode.connect(this.preampNode);
      osc.start();
      this.signalNodes = {
        stop: () => {
          try {
            gainNode.gain.linearRampToValueAtTime(0.0001, ctx.currentTime + 0.05);
            osc.stop(ctx.currentTime + 0.08);
          } catch {
            // already stopped
          }
          setTimeout(() => gainNode.disconnect(), 120);
        },
      };
    }
  }

  public playGestureChime(freqs: number[]) {
    try {
      const ctx = this.ensureContext();
      freqs.forEach((freq, idx) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'triangle';
        osc.frequency.value = freq;
        const start = ctx.currentTime + idx * 0.11;
        gain.gain.setValueAtTime(0.001, start);
        gain.gain.exponentialRampToValueAtTime(0.08, start + 0.015);
        gain.gain.exponentialRampToValueAtTime(0.0001, start + 0.1);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(start);
        osc.stop(start + 0.12);
      });
    } catch {
      // Ignore if audio context cannot start
    }
  }
}

export const audioEngine = new SvanarAudioEngine();
