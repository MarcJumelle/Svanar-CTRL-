import {
  AudioLines,
  BookmarkPlus,
  FileAudio,
  Pause,
  Play,
  RotateCcw,
  Square,
  Trash2,
  X,
} from 'lucide-react';
import { useEffect, useMemo, useRef, useState } from 'react';
import { EQ_LABELS } from '../data/svanarData';
import type { EQPreset, TestSignalType } from '../types/svanar';
import { audioEngine } from '../utils/audioEngine';

interface EqualizerViewProps {
  gains: number[];
  preamp: number;
  balance: number;
  bypass: boolean;
  presets: EQPreset[];
  activePresetId: string;
  trackName: string | null;
  isPlayingFile: boolean;
  currentTime: number;
  duration: number;
  activeSignal: TestSignalType;
  onSetBand: (index: number, gain: number) => void;
  onSetPreamp: (preamp: number) => void;
  onSetBalance: (balance: number) => void;
  onToggleBypass: () => void;
  onApplyPreset: (preset: EQPreset) => void;
  onSavePreset: (name: string) => void;
  onDeletePreset: (id: string) => void;
  onResetFlat: () => void;
  onPickFile: (file: File) => void;
  onToggleFilePlay: () => void;
  onSeekFile: (time: number) => void;
  onSelectSignal: (signal: TestSignalType) => void;
}

const TEST_SIGNALS: Array<{ id: TestSignalType; label: string }> = [
  { id: 'pink', label: 'Bruit rose' },
  { id: 'sweep', label: 'Balayage 25–18k' },
  { id: 'left', label: 'Canal G' },
  { id: 'right', label: 'Canal D' },
  { id: 'sub', label: 'Grave 60 Hz' },
];

function formatTime(sec: number): string {
  if (!Number.isFinite(sec) || sec <= 0) return '0:00';
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
}

export function EqualizerView({
  gains,
  preamp,
  balance,
  bypass,
  presets,
  activePresetId,
  trackName,
  isPlayingFile,
  currentTime,
  duration,
  activeSignal,
  onSetBand,
  onSetPreamp,
  onSetBalance,
  onToggleBypass,
  onApplyPreset,
  onSavePreset,
  onDeletePreset,
  onResetFlat,
  onPickFile,
  onToggleFilePlay,
  onSeekFile,
  onSelectSignal,
}: EqualizerViewProps) {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const [showSaveForm, setShowSaveForm] = useState(false);
  const [presetName, setPresetName] = useState('');

  // Live FFT spectrum animation loop
  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx2d = canvas.getContext('2d');
    if (!ctx2d) return;

    let rafId = 0;
    const buffer = new Uint8Array(64);

    const draw = () => {
      const dpr = window.devicePixelRatio || 1;
      const rect = canvas.getBoundingClientRect();
      if (canvas.width !== Math.round(rect.width * dpr) || canvas.height !== Math.round(rect.height * dpr)) {
        canvas.width = Math.round(rect.width * dpr);
        canvas.height = Math.round(rect.height * dpr);
      }

      ctx2d.save();
      ctx2d.scale(dpr, dpr);
      ctx2d.clearRect(0, 0, rect.width, rect.height);

      const analyser = audioEngine.getAnalyser();
      const isActive = isPlayingFile || activeSignal !== 'none';

      if (analyser && isActive) {
        analyser.getByteFrequencyData(buffer);
      } else {
        buffer.fill(0);
      }

      const barCount = 40;
      const gap = 3;
      const barWidth = Math.max(2, (rect.width - gap * (barCount - 1)) / barCount);

      for (let i = 0; i < barCount; i++) {
        const val = isActive ? buffer[Math.floor((i / barCount) * 48)] / 255 : 0.04;
        const barHeight = Math.max(3, val * rect.height * 0.92);
        const x = i * (barWidth + gap);
        const y = rect.height - barHeight;
        ctx2d.fillStyle = bypass
          ? 'rgba(155, 160, 168, 0.35)'
          : `rgba(212, 168, 92, ${0.22 + val * 0.65})`;
        ctx2d.beginPath();
        ctx2d.roundRect(x, y, barWidth, barHeight, 2);
        ctx2d.fill();
      }

      ctx2d.restore();
      rafId = window.requestAnimationFrame(draw);
    };

    rafId = window.requestAnimationFrame(draw);
    return () => window.cancelAnimationFrame(rafId);
  }, [isPlayingFile, activeSignal, bypass]);

  // Smooth SVG EQ curve coordinates
  const curvePaths = useMemo(() => {
    const width = 360;
    const height = 110;
    const padX = 18;
    const midY = height / 2;
    const usableW = width - padX * 2;
    const scaleY = (height / 2 - 14) / 12;

    const pts = gains.map((g, idx) => ({
      x: padX + (idx / (gains.length - 1)) * usableW,
      y: midY - (bypass ? 0 : g) * scaleY,
    }));

    let line = `M ${pts[0].x} ${pts[0].y}`;
    for (let i = 0; i < pts.length - 1; i++) {
      const xc = (pts[i].x + pts[i + 1].x) / 2;
      const yc = (pts[i].y + pts[i + 1].y) / 2;
      line += ` Q ${pts[i].x} ${pts[i].y} ${xc} ${yc}`;
    }
    const last = pts[pts.length - 1];
    line += ` L ${last.x} ${last.y}`;

    const area = `${line} L ${last.x} ${midY} L ${pts[0].x} ${midY} Z`;
    return { line, area, pts, midY, width, height };
  }, [gains, bypass]);

  const handleSaveSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!presetName.trim()) return;
    onSavePreset(presetName);
    setPresetName('');
    setShowSaveForm(false);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 lg:gap-6 items-start">
      {/* Main EQ console */}
      <div className="lg:col-span-8 flex flex-col gap-5">
        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h1 className="text-xl font-semibold text-[#F4F2EE]">
                Égaliseur 10 bandes
              </h1>
              <p className="mt-0.5 text-xs text-[#9BA0A8]">
                Traitement Web Audio en temps réel <span aria-hidden="true">·</span> ±12 dB
              </p>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onToggleBypass}
                aria-pressed={bypass}
                className={`min-h-[40px] px-3.5 rounded-xl text-xs font-semibold border transition-colors whitespace-nowrap ${
                  bypass
                    ? 'bg-white/10 border-white/25 text-[#F4F2EE]'
                    : 'bg-[#D4A85C]/15 border-[#D4A85C]/40 text-[#E2BE7D]'
                }`}
              >
                {bypass ? 'Contourner : ON' : 'EQ actif (A/B)'}
              </button>
              <button
                type="button"
                onClick={onResetFlat}
                aria-label="Remettre à plat"
                className="min-h-[40px] min-w-[40px] rounded-xl bg-[#0E0F11] border border-white/10 flex items-center justify-center text-[#9BA0A8] hover:text-[#F4F2EE] transition-colors"
              >
                <RotateCcw className="h-4 w-4" />
              </button>
            </div>
          </div>

          {/* Live EQ curve + spectrum overlay */}
          <div className="relative mt-5 rounded-2xl bg-[#0E0F11] border border-white/6 p-3 overflow-hidden">
            <canvas
              ref={canvasRef}
              aria-hidden="true"
              className="absolute inset-x-3 bottom-3 h-[76px] w-[calc(100%-24px)] pointer-events-none opacity-80"
            />
            <svg
              viewBox={`0 0 ${curvePaths.width} ${curvePaths.height}`}
              className="relative z-10 w-full h-[116px]"
              role="img"
              aria-label="Courbe de réponse de l’égaliseur 10 bandes"
            >
              <line
                x1="18"
                x2={curvePaths.width - 18}
                y1={curvePaths.midY}
                y2={curvePaths.midY}
                stroke="rgba(255,255,255,0.12)"
                strokeDasharray="3 4"
              />
              <path
                d={curvePaths.area}
                fill={bypass ? 'rgba(155,160,168,0.08)' : 'rgba(212,168,92,0.14)'}
              />
              <path
                d={curvePaths.line}
                fill="none"
                stroke={bypass ? '#9BA0A8' : '#D4A85C'}
                strokeWidth="2.5"
                strokeLinecap="round"
              />
              {curvePaths.pts.map((p, idx) => (
                <circle
                  key={EQ_LABELS[idx]}
                  cx={p.x}
                  cy={p.y}
                  r="3.2"
                  fill={bypass ? '#9BA0A8' : '#E2BE7D'}
                />
              ))}
            </svg>
            <div className="relative z-10 mt-1 flex items-center justify-between px-1 text-[10px] font-mono text-[#9BA0A8] tabular-nums">
              <span>+12 dB</span>
              <span>0 dB</span>
              <span>−12 dB</span>
            </div>
          </div>

          {/* Preset selector strip */}
          <div className="mt-5">
            <div className="flex items-center justify-between gap-2 mb-2.5">
              <span className="text-xs font-medium text-[#9BA0A8]">
                Préréglages Svanar
              </span>
              <button
                type="button"
                onClick={() => setShowSaveForm((prev) => !prev)}
                className="min-h-[36px] px-2.5 rounded-lg text-xs font-medium text-[#D4A85C] hover:bg-[#D4A85C]/10 inline-flex items-center gap-1.5 transition-colors whitespace-nowrap"
              >
                <BookmarkPlus className="h-3.5 w-3.5" />
                Enregistrer
              </button>
            </div>

            {showSaveForm && (
              <form onSubmit={handleSaveSubmit} className="mb-3 flex items-center gap-2">
                <input
                  type="text"
                  value={presetName}
                  onChange={(e) => setPresetName(e.target.value)}
                  placeholder="Nom du profil (ex. Jazz soir)"
                  maxLength={24}
                  className="flex-1 min-h-[44px] px-3.5 rounded-xl bg-[#0E0F11] border border-white/12 text-sm text-[#F4F2EE] placeholder:text-[#6E747D] focus:border-[#D4A85C] focus:outline-none"
                />
                <button
                  type="submit"
                  className="min-h-[44px] px-4 rounded-xl bg-[#D4A85C] text-[#0E0F11] text-xs font-semibold hover:bg-[#E2BE7D] whitespace-nowrap"
                >
                  Sauver
                </button>
                <button
                  type="button"
                  onClick={() => setShowSaveForm(false)}
                  aria-label="Annuler"
                  className="min-h-[44px] min-w-[44px] rounded-xl bg-white/5 text-[#9BA0A8] hover:text-[#F4F2EE] flex items-center justify-center"
                >
                  <X className="h-4 w-4" />
                </button>
              </form>
            )}

            <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1">
              {presets.map((preset) => {
                const active = activePresetId === preset.id;
                return (
                  <div key={preset.id} className="flex items-center shrink-0">
                    <button
                      type="button"
                      onClick={() => onApplyPreset(preset)}
                      className={`min-h-[40px] px-3.5 text-xs font-medium whitespace-nowrap transition-colors ${
                        preset.isCustom ? 'rounded-l-xl' : 'rounded-xl'
                      } ${
                        active
                          ? 'bg-[#D4A85C] text-[#0E0F11] font-semibold'
                          : 'bg-[#0E0F11] border border-white/10 text-[#C9CDD4] hover:border-white/25 hover:text-[#F4F2EE]'
                      }`}
                    >
                      {preset.name}
                    </button>
                    {preset.isCustom && (
                      <button
                        type="button"
                        onClick={() => onDeletePreset(preset.id)}
                        aria-label={`Supprimer ${preset.name}`}
                        className="min-h-[40px] px-2 rounded-r-xl bg-[#0E0F11] border border-l-0 border-white/10 text-[#9BA0A8] hover:text-[#E57A60] flex items-center justify-center"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          </div>

          {/* 10-band sliders */}
          <div className="mt-6 space-y-2.5 sm:space-y-2">
            {EQ_LABELS.map((label, idx) => {
              const val = gains[idx];
              const formatted = val > 0 ? `+${val.toFixed(1)}` : val.toFixed(1);
              return (
                <div
                  key={label}
                  className="grid grid-cols-[44px_1fr_56px] items-center gap-3 min-h-[38px]"
                >
                  <span className="font-mono text-xs text-[#9BA0A8] tabular-nums">
                    {label} Hz
                  </span>
                  <input
                    type="range"
                    min={-12}
                    max={12}
                    step={0.5}
                    value={val}
                    onChange={(e) => onSetBand(idx, Number(e.target.value))}
                    aria-label={`Bande ${label} Hz`}
                    className="brass-slider w-full"
                  />
                  <span
                    className={`font-mono text-xs text-right tabular-nums ${
                      Math.abs(val) < 0.05 ? 'text-[#9BA0A8]' : 'text-[#E2BE7D]'
                    }`}
                  >
                    {formatted} dB
                  </span>
                </div>
              );
            })}
          </div>

          {/* Preamp & Balance */}
          <div className="mt-6 pt-5 border-t border-white/8 grid grid-cols-1 sm:grid-cols-2 gap-5">
            <div>
              <div className="flex items-center justify-between text-xs mb-2">
                <span className="text-[#9BA0A8]">Préamplification</span>
                <span className="font-mono text-[#F4F2EE] tabular-nums">
                  {preamp > 0 ? `+${preamp.toFixed(1)}` : preamp.toFixed(1)} dB
                </span>
              </div>
              <input
                type="range"
                min={-6}
                max={6}
                step={0.5}
                value={preamp}
                onChange={(e) => onSetPreamp(Number(e.target.value))}
                aria-label="Préamplification"
                className="brass-slider w-full"
              />
            </div>

            <div>
              <div className="flex items-center justify-between text-xs mb-2">
                <span className="text-[#9BA0A8]">Balance G / D</span>
                <button
                  type="button"
                  onClick={() => onSetBalance(0)}
                  className="font-mono text-[#F4F2EE] hover:text-[#D4A85C] tabular-nums"
                >
                  {balance === 0
                    ? 'Centre'
                    : balance < 0
                    ? `G ${Math.round(Math.abs(balance) * 100)}%`
                    : `D ${Math.round(balance * 100)}%`}
                </button>
              </div>
              <input
                type="range"
                min={-1}
                max={1}
                step={0.05}
                value={balance}
                onChange={(e) => onSetBalance(Number(e.target.value))}
                aria-label="Balance stéréo gauche droite"
                className="brass-slider w-full"
              />
            </div>
          </div>
        </section>
      </div>

      {/* Audio source column: Local file player + Acoustic test generator */}
      <div className="lg:col-span-4 flex flex-col gap-5">
        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6">
          <div className="flex items-center gap-2.5">
            <FileAudio className="h-4.5 w-4.5 text-[#D4A85C]" />
            <h2 className="text-base font-semibold text-[#F4F2EE]">
              Lecteur haute fidélité
            </h2>
          </div>
          <p className="mt-2 text-xs leading-relaxed text-[#9BA0A8]">
            Chargez un fichier audio de votre téléphone (FLAC, WAV, MP3, M4A) pour appliquer
            l’égaliseur 10 bandes en direct.
          </p>

          <input
            ref={fileInputRef}
            type="file"
            accept="audio/*,.flac,.wav,.mp3,.m4a,.aac,.ogg"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) onPickFile(file);
            }}
          />

          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="mt-4 min-h-[48px] w-full rounded-xl bg-[#D4A85C] text-[#0E0F11] text-sm font-semibold hover:bg-[#E2BE7D] active:scale-[0.98] transition-all"
          >
            {trackName ? 'Changer de piste' : 'Choisir un fichier audio'}
          </button>

          {trackName && (
            <div className="mt-4 rounded-2xl bg-[#0E0F11] border border-white/8 p-4">
              <div className="flex items-center justify-between gap-3">
                <p className="text-xs font-medium text-[#F4F2EE] truncate">
                  {trackName}
                </p>
                <button
                  type="button"
                  onClick={onToggleFilePlay}
                  aria-label={isPlayingFile ? 'Pause' : 'Lecture'}
                  className="min-h-[44px] min-w-[44px] rounded-xl bg-[#D4A85C] text-[#0E0F11] flex items-center justify-center shrink-0 hover:bg-[#E2BE7D] transition-colors"
                >
                  {isPlayingFile ? (
                    <Pause className="h-4.5 w-4.5" />
                  ) : (
                    <Play className="h-4.5 w-4.5 ml-0.5" />
                  )}
                </button>
              </div>
              <div className="mt-3">
                <input
                  type="range"
                  min={0}
                  max={duration || 1}
                  step={0.5}
                  value={Math.min(currentTime, duration || 1)}
                  onChange={(e) => onSeekFile(Number(e.target.value))}
                  aria-label="Position de lecture"
                  className="brass-slider w-full"
                />
                <div className="mt-1.5 flex items-center justify-between font-mono text-[11px] text-[#9BA0A8] tabular-nums">
                  <span>{formatTime(currentTime)}</span>
                  <span>{formatTime(duration)}</span>
                </div>
              </div>
            </div>
          )}
        </section>

        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <AudioLines className="h-4.5 w-4.5 text-[#D4A85C]" />
              <h2 className="text-base font-semibold text-[#F4F2EE]">
                Signaux de test
              </h2>
            </div>
            {activeSignal !== 'none' && (
              <button
                type="button"
                onClick={() => onSelectSignal('none')}
                className="min-h-[36px] px-2.5 rounded-lg text-xs font-medium text-[#E57A60] hover:bg-white/5 inline-flex items-center gap-1"
              >
                <Square className="h-3 w-3 fill-current" />
                Stop
              </button>
            )}
          </div>
          <p className="mt-2 text-xs leading-relaxed text-[#9BA0A8]">
            Écoutez l’impact de vos réglages EQ et vérifiez l’étanchéité gauche/droite sans fichier.
          </p>

          <div className="mt-4 grid grid-cols-2 gap-2">
            {TEST_SIGNALS.map((sig) => {
              const active = activeSignal === sig.id;
              return (
                <button
                  key={sig.id}
                  type="button"
                  onClick={() => onSelectSignal(active ? 'none' : sig.id)}
                  className={`min-h-[44px] px-3 rounded-xl text-xs font-medium transition-colors whitespace-nowrap ${
                    active
                      ? 'bg-[#D4A85C] text-[#0E0F11] font-semibold'
                      : 'bg-[#0E0F11] border border-white/10 text-[#C9CDD4] hover:border-[#D4A85C]/50 hover:text-[#F4F2EE]'
                  }`}
                >
                  {sig.label}
                </button>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
}
