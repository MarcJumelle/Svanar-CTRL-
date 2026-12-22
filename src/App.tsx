import { BookOpen, Hand, Headphones, SlidersHorizontal, WifiOff } from 'lucide-react';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { BluetoothModal } from './components/BluetoothModal';
import { ControlView } from './components/ControlView';
import { EqualizerView } from './components/EqualizerView';
import { GesturesView } from './components/GesturesView';
import { PWAInstallButton } from './components/PWAInstallSheet';
import { SpecsView } from './components/SpecsView';
import { useOnlineStatus } from './hooks/usePWAInstall';
import { useSvanarState } from './hooks/useSvanarState';
import type { BluetoothProbeState, NavTab, TestSignalType } from './types/svanar';
import { audioEngine } from './utils/audioEngine';

const NAV_ITEMS: Array<{ id: NavTab; label: string; icon: typeof Headphones }> = [
  { id: 'control', label: 'Contrôle', icon: Headphones },
  { id: 'eq', label: 'Égaliseur', icon: SlidersHorizontal },
  { id: 'gestures', label: 'Gestes', icon: Hand },
  { id: 'specs', label: 'Specs', icon: BookOpen },
];

export default function App() {
  const [activeTab, setActiveTab] = useState<NavTab>('control');
  const [btModalOpen, setBtModalOpen] = useState(false);
  const [probeState, setProbeState] = useState<BluetoothProbeState>({ status: 'idle' });

  // Local audio player state lifted to App so music continues across tabs
  const audioRef = useRef<HTMLAudioElement>(null);
  const objectUrlRef = useRef<string | null>(null);
  const [trackName, setTrackName] = useState<string | null>(null);
  const [isPlayingFile, setIsPlayingFile] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [activeSignal, setActiveSignal] = useState<TestSignalType>('none');

  const isOnline = useOnlineStatus();
  const svanar = useSvanarState();

  // Keep Web Audio EQ synced with React state
  useEffect(() => {
    audioEngine.setEQ(
      svanar.state.eqGains,
      svanar.state.eqPreamp,
      svanar.state.eqBalance,
      svanar.state.eqBypass
    );
  }, [
    svanar.state.eqGains,
    svanar.state.eqPreamp,
    svanar.state.eqBalance,
    svanar.state.eqBypass,
  ]);

  useEffect(() => {
    return () => {
      audioEngine.stopTestSignal();
      if (objectUrlRef.current) URL.revokeObjectURL(objectUrlRef.current);
    };
  }, []);

  const activePresetName = useMemo(() => {
    const match = svanar.allPresets.find((p) => p.id === svanar.state.activePresetId);
    return match ? match.name : 'Personnalisé';
  }, [svanar.allPresets, svanar.state.activePresetId]);

  const handlePickFile = useCallback((file: File) => {
    const el = audioRef.current;
    if (!el) return;

    audioEngine.stopTestSignal();
    setActiveSignal('none');

    if (objectUrlRef.current) {
      URL.revokeObjectURL(objectUrlRef.current);
    }
    const url = URL.createObjectURL(file);
    objectUrlRef.current = url;

    audioEngine.attachMediaElement(el);
    el.src = url;
    setTrackName(file.name.replace(/\.[^.]+$/, ''));
    setCurrentTime(0);

    el.play()
      .then(() => {
        setIsPlayingFile(true);
        if ('mediaSession' in navigator) {
          navigator.mediaSession.metadata = new MediaMetadata({
            title: file.name.replace(/\.[^.]+$/, ''),
            artist: 'Svanar Control EQ',
            album: 'Lecture locale',
          });
          navigator.mediaSession.setActionHandler('play', () => void el.play());
          navigator.mediaSession.setActionHandler('pause', () => el.pause());
        }
      })
      .catch(() => setIsPlayingFile(false));
  }, []);

  const handleToggleFilePlay = useCallback(() => {
    const el = audioRef.current;
    if (!el || !trackName) return;
    audioEngine.stopTestSignal();
    setActiveSignal('none');
    audioEngine.resume();
    if (el.paused) {
      void el.play();
    } else {
      el.pause();
    }
  }, [trackName]);

  const handleSeekFile = useCallback((time: number) => {
    const el = audioRef.current;
    if (!el) return;
    el.currentTime = time;
    setCurrentTime(time);
  }, []);

  const handleSelectSignal = useCallback((signal: TestSignalType) => {
    if (signal !== 'none' && audioRef.current && !audioRef.current.paused) {
      audioRef.current.pause();
    }
    setActiveSignal(signal);
    audioEngine.playTestSignal(signal);
  }, []);

  const handleBluetoothProbe = useCallback(async () => {
    const nav = navigator as Navigator & {
      bluetooth?: {
        requestDevice: (opts: {
          acceptAllDevices?: boolean;
          optionalServices?: Array<number | string>;
        }) => Promise<{
          name?: string;
          gatt?: {
            connect: () => Promise<{
              getPrimaryService: (svc: number | string) => Promise<{
                getCharacteristic: (ch: number | string) => Promise<{
                  readValue: () => Promise<DataView>;
                }>;
              }>;
            }>;
          };
        }>;
      };
    };

    if (!nav.bluetooth) {
      setProbeState({
        status: 'unsupported',
        message:
          'Web Bluetooth n’est pas disponible sur ce navigateur (ex. Safari iOS ou fenêtre intégrée). Utilisez Android Chrome pour sonder un périphérique BLE, ou continuez en suivi local.',
      });
      return;
    }

    setProbeState({ status: 'connecting' });
    try {
      const device = await nav.bluetooth.requestDevice({
        acceptAllDevices: true,
        optionalServices: [0x180f, 0x180a],
      });
      let batteryLevel: number | null = null;
      if (device.gatt) {
        try {
          const server = await device.gatt.connect();
          const batteryService = await server.getPrimaryService(0x180f);
          const char = await batteryService.getCharacteristic(0x2a19);
          const val = await char.readValue();
          batteryLevel = val.getUint8(0);
        } catch {
          batteryLevel = null;
        }
      }
      setProbeState({
        status: 'connected',
        deviceName: device.name || 'Périphérique Bluetooth',
        batteryLevel,
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : '';
      const cancelled = message.toLowerCase().includes('cancel');
      setProbeState({
        status: cancelled ? 'cancelled' : 'error',
        message: cancelled
          ? 'Sélection annulée.'
          : 'Impossible d’ouvrir la recherche BLE depuis ce contexte. Vos écouteurs restent pleinement utilisables via le Bluetooth système du téléphone.',
      });
    }
  }, []);

  const handleResetFlat = useCallback(() => {
    svanar.applyPreset({
      id: 'neutral',
      name: 'R2R Direct',
      description: '',
      gains: Array(10).fill(0),
      preamp: 0,
    });
  }, [svanar]);

  return (
    <div className="min-h-screen bg-[#0E0F11] text-[#F4F2EE] flex flex-col">
      {/* Persistent hidden audio element so playback survives tab switches */}
      <audio
        ref={audioRef}
        onTimeUpdate={(e) => setCurrentTime(e.currentTarget.currentTime)}
        onLoadedMetadata={(e) => setDuration(e.currentTarget.duration)}
        onPlay={() => setIsPlayingFile(true)}
        onPause={() => setIsPlayingFile(false)}
        onEnded={() => setIsPlayingFile(false)}
      />

      {/* Compact single-row Top Bar (<= 52px mobile, 3-zone desktop) */}
      <header className="sticky top-0 z-30 h-14 pt-safe bg-[#0E0F11]/90 backdrop-blur-md border-b border-white/8">
        <div className="mx-auto h-full max-w-6xl px-4 sm:px-6 flex items-center justify-between gap-6">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setActiveTab('control');
            }}
            className="font-display text-lg font-semibold tracking-tight text-[#F4F2EE] whitespace-nowrap shrink-0"
          >
            Svanar
          </a>

          <nav
            aria-label="Navigation principale"
            className="hidden lg:flex items-center gap-7 text-sm font-medium"
          >
            {NAV_ITEMS.map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setActiveTab(item.id)}
                  className={`py-1.5 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                    active
                      ? 'border-[#D4A85C] text-[#F4F2EE]'
                      : 'border-transparent text-[#9BA0A8] hover:text-[#F4F2EE]'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          <div className="flex items-center gap-2 shrink-0">
            <PWAInstallButton compact />
            <button
              type="button"
              onClick={() => setBtModalOpen(true)}
              className="min-h-[38px] px-3.5 rounded-lg bg-[#D4A85C] text-[#0E0F11] text-xs font-semibold hover:bg-[#E2BE7D] transition-colors whitespace-nowrap shrink-0"
            >
              Bluetooth
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main id="top" className="flex-1 mx-auto w-full max-w-6xl px-4 sm:px-6 pt-5 pb-24 lg:pb-12">
        {!isOnline && (
          <div className="mb-4 rounded-xl bg-[#16181B] border border-[#D4A85C]/30 px-4 py-2.5 flex items-center gap-2 text-xs text-[#E2BE7D]">
            <WifiOff className="h-3.5 w-3.5 shrink-0" />
            <span>Hors ligne — vos réglages EQ et votre session restent disponibles localement.</span>
          </div>
        )}

        {activeTab === 'control' && (
          <ControlView
            session={svanar.state.session}
            livePercent={svanar.livePercent}
            remainingMinutes={svanar.remainingMinutes}
            probeState={probeState}
            activePresetName={activePresetName}
            eqBypass={svanar.state.eqBypass}
            onSelectMode={svanar.setMode}
            onToggleTracking={svanar.toggleTracking}
            onSetBatteryPercent={svanar.setBatteryPercent}
            onRechargeFromCase={svanar.rechargeFromCase}
            onResetCaseFull={svanar.resetCaseFull}
            onOpenBluetooth={() => setBtModalOpen(true)}
            onNavigate={setActiveTab}
          />
        )}

        {activeTab === 'eq' && (
          <EqualizerView
            gains={svanar.state.eqGains}
            preamp={svanar.state.eqPreamp}
            balance={svanar.state.eqBalance}
            bypass={svanar.state.eqBypass}
            presets={svanar.allPresets}
            activePresetId={svanar.state.activePresetId}
            trackName={trackName}
            isPlayingFile={isPlayingFile}
            currentTime={currentTime}
            duration={duration}
            activeSignal={activeSignal}
            onSetBand={svanar.setEqBand}
            onSetPreamp={svanar.setEqPreamp}
            onSetBalance={svanar.setEqBalance}
            onToggleBypass={() => svanar.setEqBypass(!svanar.state.eqBypass)}
            onApplyPreset={svanar.applyPreset}
            onSavePreset={svanar.saveCustomPreset}
            onDeletePreset={svanar.deleteCustomPreset}
            onResetFlat={handleResetFlat}
            onPickFile={handlePickFile}
            onToggleFilePlay={handleToggleFilePlay}
            onSeekFile={handleSeekFile}
            onSelectSignal={handleSelectSignal}
          />
        )}

        {activeTab === 'gestures' && (
          <GesturesView
            gestureAudioEnabled={svanar.state.gestureAudioEnabled}
            onToggleGestureAudio={svanar.setGestureAudioEnabled}
          />
        )}

        {activeTab === 'specs' && (
          <SpecsView
            gestureAudioEnabled={svanar.state.gestureAudioEnabled}
            onToggleGestureAudio={svanar.setGestureAudioEnabled}
            onResetAllData={svanar.resetAllData}
          />
        )}
      </main>

      {/* Mobile Bottom Thumb-Zone Navigation (64px + top 56px = 120px <= 15% of mobile viewport) */}
      <nav
        aria-label="Navigation mobile"
        className="lg:hidden fixed bottom-0 left-0 right-0 z-40 bg-[#0E0F11]/95 backdrop-blur-md border-t border-white/8 pb-safe"
      >
        <div className="grid grid-cols-4 h-16 items-center">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveTab(item.id)}
                className={`min-h-[48px] flex flex-col items-center justify-center gap-1 transition-colors ${
                  active ? 'text-[#D4A85C]' : 'text-[#9BA0A8]'
                }`}
              >
                <Icon className="h-5 w-5" strokeWidth={active ? 2.2 : 1.75} />
                <span className="text-[11px] font-medium tracking-tight leading-none">
                  {item.label}
                </span>
              </button>
            );
          })}
        </div>
      </nav>

      <BluetoothModal
        isOpen={btModalOpen}
        onClose={() => setBtModalOpen(false)}
        probeState={probeState}
        onProbe={() => void handleBluetoothProbe()}
        onApplyBattery={svanar.setBatteryPercent}
      />
    </div>
  );
}
