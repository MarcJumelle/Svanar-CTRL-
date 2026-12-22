import {
  BatteryCharging,
  Bluetooth,
  Hand,
  Headphones,
  Pause,
  Play,
  RotateCcw,
  SlidersHorizontal,
  Volume2,
} from 'lucide-react';
import { LISTENING_MODES } from '../data/svanarData';
import type { BatterySession, BluetoothProbeState, ListeningMode, NavTab } from '../types/svanar';
import { audioEngine } from '../utils/audioEngine';

interface ControlViewProps {
  session: BatterySession;
  livePercent: number;
  remainingMinutes: number;
  probeState: BluetoothProbeState;
  activePresetName: string;
  eqBypass: boolean;
  onSelectMode: (mode: ListeningMode) => void;
  onToggleTracking: () => void;
  onSetBatteryPercent: (pct: number) => void;
  onRechargeFromCase: () => void;
  onResetCaseFull: () => void;
  onOpenBluetooth: () => void;
  onNavigate: (tab: NavTab) => void;
}

function formatDuration(minutes: number): string {
  const clamped = Math.max(0, Math.round(minutes));
  const h = Math.floor(clamped / 60);
  const m = clamped % 60;
  if (h === 0) return `${m} min`;
  return `${h} h ${m.toString().padStart(2, '0')}`;
}

export function ControlView({
  session,
  livePercent,
  remainingMinutes,
  probeState,
  activePresetName,
  eqBypass,
  onSelectMode,
  onToggleTracking,
  onSetBatteryPercent,
  onRechargeFromCase,
  onResetCaseFull,
  onOpenBluetooth,
  onNavigate,
}: ControlViewProps) {
  const modeMeta = LISTENING_MODES[session.mode];
  const roundedPct = Math.round(livePercent);
  const radius = 54;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference - (roundedPct / 100) * circumference;

  const isLow = roundedPct <= 20;
  const gaugeStroke = isLow ? '#E57A60' : '#D4A85C';

  const quickChannelPing = (side: 'left' | 'right') => {
    audioEngine.playTestSignal(side);
    window.setTimeout(() => audioEngine.stopTestSignal(), 700);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 lg:gap-6 items-stretch">
      {/* Primary visual card + mode selector */}
      <div className="lg:col-span-7 flex flex-col gap-5">
        <section className="relative overflow-hidden rounded-3xl bg-[#16181B] border border-white/8 min-h-[260px] sm:min-h-[300px] flex flex-col justify-end">
          <img
            src="/src/assets/images/svanar_earbuds_hero_1797936085469.jpg"
            alt="Écouteurs HIFIMAN Svanar Wireless et boîtier triangulaire"
            referrerPolicy="no-referrer"
            className="absolute inset-0 h-full w-full object-cover object-center"
          />
          <div
            aria-hidden="true"
            className="absolute inset-0 bg-gradient-to-t from-[#0E0F11] via-[#0E0F11]/60 to-[#0E0F11]/15"
          />

          <div className="relative z-10 p-5 sm:p-7 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
            <div>
              <p className="text-xs text-[#E2BE7D] font-medium tracking-wide">
                HIFIMAN · 1re génération
              </p>
              <h1 className="mt-1 text-2xl sm:text-3xl font-semibold tracking-tight text-[#F4F2EE]">
                Svanar Wireless
              </h1>
              <p className="mt-1.5 text-xs text-[#C9CDD4]">
                DAC R2R Himalaya <span aria-hidden="true">·</span> LDAC / AAC / SBC{' '}
                <span aria-hidden="true">·</span>{' '}
                {probeState.status === 'connected' && probeState.deviceName
                  ? probeState.deviceName
                  : 'Suivi local'}
              </p>
            </div>

            <button
              type="button"
              onClick={onOpenBluetooth}
              className="min-h-[44px] px-4 inline-flex items-center justify-center gap-2 self-start sm:self-auto rounded-xl bg-[#0E0F11]/75 backdrop-blur-md border border-white/15 text-xs font-semibold text-[#F4F2EE] hover:border-[#D4A85C]/60 hover:text-[#E2BE7D] transition-colors whitespace-nowrap shrink-0"
            >
              <Bluetooth className="h-4 w-4 text-[#D4A85C]" />
              {probeState.status === 'connected' ? 'Connecté (BLE)' : 'Liaison Bluetooth'}
            </button>
          </div>
        </section>

        {/* Listening mode segmented control */}
        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6">
          <div className="flex items-baseline justify-between gap-3">
            <h2 className="text-base font-semibold text-[#F4F2EE]">
              Mode d’écoute actif
            </h2>
            <span className="text-xs font-mono text-[#9BA0A8] tabular-nums whitespace-nowrap">
              {modeMeta.maxHours} h max
            </span>
          </div>

          <div
            className="mt-4 grid grid-cols-3 gap-1.5 p-1 rounded-2xl bg-[#0E0F11] border border-white/6"
            role="tablist"
            aria-label="Mode d’écoute"
          >
            {(['hifi', 'anc', 'transparency'] as ListeningMode[]).map((modeId) => {
              const meta = LISTENING_MODES[modeId];
              const active = session.mode === modeId;
              return (
                <button
                  key={modeId}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => onSelectMode(modeId)}
                  className={`min-h-[48px] px-2 rounded-xl text-[13px] font-semibold transition-all whitespace-nowrap ${
                    active
                      ? 'bg-[#D4A85C] text-[#0E0F11] shadow-sm'
                      : 'text-[#C9CDD4] hover:text-[#F4F2EE] hover:bg-white/5'
                  }`}
                >
                  <span className="sm:hidden">{meta.shortLabel}</span>
                  <span className="hidden sm:inline">{meta.label}</span>
                </button>
              );
            })}
          </div>

          <div className="mt-4 flex flex-col gap-1.5">
            <p className="text-[13px] leading-relaxed text-[#F4F2EE]">
              {modeMeta.summary}
            </p>
            <p className="text-xs text-[#9BA0A8]">
              {modeMeta.acousticProfile} <span aria-hidden="true">·</span> {modeMeta.hardwareHint}
            </p>
          </div>
        </section>

        {/* Quick actions row */}
        <section className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <button
            type="button"
            onClick={() => onNavigate('eq')}
            className="min-h-[72px] p-4 rounded-2xl bg-[#16181B] border border-white/8 hover:border-[#D4A85C]/40 flex items-center justify-between gap-3 text-left transition-colors"
          >
            <div className="flex items-center gap-3 min-w-0">
              <div className="h-10 w-10 rounded-xl bg-[#0E0F11] border border-white/8 flex items-center justify-center shrink-0">
                <SlidersHorizontal className="h-4.5 w-4.5 text-[#D4A85C]" />
              </div>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#F4F2EE] truncate">
                  Égaliseur 10 bandes
                </p>
                <p className="text-xs text-[#9BA0A8] truncate">
                  {eqBypass ? 'Contourné (A/B)' : activePresetName}
                </p>
              </div>
            </div>
            <span className="text-xs text-[#D4A85C] font-medium whitespace-nowrap">Ouvrir</span>
          </button>

          <button
            type="button"
            onClick={() => onNavigate('gestures')}
            className="min-h-[72px] p-4 rounded-2xl bg-[#16181B] border border-white/8 hover:border-[#D4A85C]/40 flex items-center justify-between gap-3 text-left transition-colors"
          >
            <div className="flex items-center gap-3 min-w-0">
              <div className="h-10 w-10 rounded-xl bg-[#0E0F11] border border-white/8 flex items-center justify-center shrink-0">
                <Hand className="h-4.5 w-4.5 text-[#D4A85C]" />
              </div>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#F4F2EE] truncate">
                  Gestes tactiles
                </p>
                <p className="text-xs text-[#9BA0A8] truncate">
                  G 3 s : modes · D 3 s : assistant
                </p>
              </div>
            </div>
            <span className="text-xs text-[#D4A85C] font-medium whitespace-nowrap">Guide</span>
          </button>
        </section>
      </div>

      {/* Battery & session tracker column */}
      <div className="lg:col-span-5 flex flex-col gap-5">
        <section className="flex-1 rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6 flex flex-col justify-between">
          <div>
            <div className="flex items-baseline justify-between gap-3">
              <h2 className="text-base font-semibold text-[#F4F2EE]">
                Autonomie estimée
              </h2>
              <span className="text-xs text-[#9BA0A8] tabular-nums">
                {session.isTracking ? 'Chrono actif' : 'En pause'}
              </span>
            </div>

            <div className="mt-6 flex items-center justify-center gap-6 sm:gap-8">
              <div className="relative h-[132px] w-[132px] shrink-0">
                <svg className="h-full w-full -rotate-90" viewBox="0 0 132 132">
                  <circle
                    cx="66"
                    cy="66"
                    r={radius}
                    fill="none"
                    stroke="rgba(255,255,255,0.08)"
                    strokeWidth="9"
                  />
                  <circle
                    cx="66"
                    cy="66"
                    r={radius}
                    fill="none"
                    stroke={gaugeStroke}
                    strokeWidth="9"
                    strokeLinecap="round"
                    strokeDasharray={circumference}
                    strokeDashoffset={dashOffset}
                    className="transition-all duration-300"
                  />
                </svg>
                <div className="absolute inset-0 flex flex-col items-center justify-center">
                  <span className="font-mono text-2xl font-semibold text-[#F4F2EE] tabular-nums">
                    {roundedPct}%
                  </span>
                  <span className="mt-0.5 text-[11px] text-[#9BA0A8]">
                    {modeMeta.shortLabel}
                  </span>
                </div>
              </div>

              <div className="min-w-0 space-y-3">
                <div>
                  <p className="text-xs text-[#9BA0A8]">Temps restant</p>
                  <p className="mt-0.5 font-mono text-xl font-semibold text-[#F4F2EE] tabular-nums">
                    {formatDuration(remainingMinutes)}
                  </p>
                </div>
                <div>
                  <p className="text-xs text-[#9BA0A8]">Écoute aujourd’hui</p>
                  <p className="mt-0.5 font-mono text-sm font-medium text-[#C9CDD4] tabular-nums">
                    {formatDuration(session.sessionMinutesToday)}
                  </p>
                </div>
              </div>
            </div>

            <div className="mt-6">
              <div className="flex items-center justify-between text-xs text-[#9BA0A8] mb-2">
                <span>Ajuster le niveau de départ</span>
                <span className="font-mono tabular-nums text-[#F4F2EE]">{roundedPct} %</span>
              </div>
              <input
                type="range"
                min={0}
                max={100}
                step={5}
                value={roundedPct}
                onChange={(e) => onSetBatteryPercent(Number(e.target.value))}
                aria-label="Ajuster le niveau de batterie estimé"
                className="brass-slider w-full"
              />
            </div>

            <div className="mt-5 grid grid-cols-2 gap-2.5">
              <button
                type="button"
                onClick={onToggleTracking}
                className={`min-h-[48px] px-3 rounded-xl text-sm font-semibold flex items-center justify-center gap-2 transition-all active:scale-[0.98] ${
                  session.isTracking
                    ? 'bg-white/10 text-[#F4F2EE] hover:bg-white/15'
                    : 'bg-[#D4A85C] text-[#0E0F11] hover:bg-[#E2BE7D]'
                }`}
              >
                {session.isTracking ? (
                  <>
                    <Pause className="h-4 w-4" />
                    <span>Pause</span>
                  </>
                ) : (
                  <>
                    <Play className="h-4 w-4" />
                    <span>Démarrer</span>
                  </>
                )}
              </button>

              <button
                type="button"
                onClick={onRechargeFromCase}
                className="min-h-[48px] px-3 rounded-xl bg-[#0E0F11] border border-white/10 text-sm font-medium text-[#F4F2EE] hover:border-[#D4A85C]/50 flex items-center justify-center gap-2 transition-colors whitespace-nowrap"
              >
                <BatteryCharging className="h-4 w-4 text-[#D4A85C]" />
                <span>Recharger</span>
              </button>
            </div>
          </div>

          {/* Case cycle indicator */}
          <div className="mt-6 pt-5 border-t border-white/8">
            <div className="flex items-center justify-between gap-2">
              <div>
                <p className="text-[13px] font-medium text-[#F4F2EE]">
                  Boîtier triangulaire
                </p>
                <p className="mt-0.5 text-xs text-[#9BA0A8] tabular-nums">
                  {session.caseChargesRemaining} charge{session.caseChargesRemaining > 1 ? 's' : ''} restante{session.caseChargesRemaining > 1 ? 's' : ''} sur 3
                </p>
              </div>
              <button
                type="button"
                onClick={onResetCaseFull}
                className="min-h-[40px] px-3 rounded-lg text-xs font-medium text-[#9BA0A8] hover:text-[#F4F2EE] hover:bg-white/5 inline-flex items-center gap-1.5 transition-colors whitespace-nowrap"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Boîtier plein
              </button>
            </div>

            <div className="mt-3 grid grid-cols-3 gap-2" aria-label="Cycles de charge du boîtier">
              {[0, 1, 2].map((idx) => (
                <div
                  key={idx}
                  className={`h-2 rounded-full transition-colors ${
                    idx < session.caseChargesRemaining ? 'bg-[#D4A85C]' : 'bg-white/10'
                  }`}
                />
              ))}
            </div>
          </div>
        </section>

        {/* Quick L/R stereo check */}
        <section className="rounded-2xl bg-[#16181B] border border-white/8 p-4 flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <Headphones className="h-4.5 w-4.5 text-[#D4A85C] shrink-0" />
            <div className="min-w-0">
              <p className="text-[13px] font-semibold text-[#F4F2EE] truncate">
                Test stéréo rapide
              </p>
              <p className="text-xs text-[#9BA0A8] truncate">
                Bip audio 440 / 523 Hz
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={() => quickChannelPing('left')}
              className="min-h-[44px] min-w-[48px] px-3 rounded-xl bg-[#0E0F11] border border-white/10 text-xs font-semibold text-[#F4F2EE] hover:border-[#D4A85C]/60 inline-flex items-center justify-center gap-1 transition-colors"
            >
              <Volume2 className="h-3.5 w-3.5 text-[#D4A85C]" />
              G
            </button>
            <button
              type="button"
              onClick={() => quickChannelPing('right')}
              className="min-h-[44px] min-w-[48px] px-3 rounded-xl bg-[#0E0F11] border border-white/10 text-xs font-semibold text-[#F4F2EE] hover:border-[#D4A85C]/60 inline-flex items-center justify-center gap-1 transition-colors"
            >
              <Volume2 className="h-3.5 w-3.5 text-[#D4A85C]" />
              D
            </button>
          </div>
        </section>
      </div>
    </div>
  );
}
