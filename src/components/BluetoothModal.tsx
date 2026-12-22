import { Bluetooth, CheckCircle2, Info, X } from 'lucide-react';
import type { BluetoothProbeState } from '../types/svanar';

interface BluetoothModalProps {
  isOpen: boolean;
  onClose: () => void;
  probeState: BluetoothProbeState;
  onProbe: () => void;
  onApplyBattery: (pct: number) => void;
}

export function BluetoothModal({
  isOpen,
  onClose,
  probeState,
  onProbe,
  onApplyBattery,
}: BluetoothModalProps) {
  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/75 backdrop-blur-sm p-0 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="bt-modal-title"
      onClick={onClose}
    >
      <div
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-[#16181B] border border-white/10 p-6 pb-8 sm:pb-6 shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mx-auto mb-4 h-1 w-10 rounded-full bg-white/15 sm:hidden" />

        <div className="flex items-start justify-between gap-4">
          <div>
            <h2 id="bt-modal-title" className="text-lg font-semibold text-[#F4F2EE]">
              Liaison Bluetooth
            </h2>
            <p className="mt-1 text-xs text-[#9BA0A8]">
              HIFIMAN Svanar Wireless · 1re génération
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Fermer"
            className="min-h-[44px] min-w-[44px] -mr-2 -mt-2 flex items-center justify-center rounded-full text-[#9BA0A8] hover:text-[#F4F2EE] hover:bg-white/5 transition-colors"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="mt-5 rounded-xl bg-[#0E0F11] border border-white/8 p-4">
          <div className="flex items-start gap-3">
            <Info className="h-4 w-4 text-[#D4A85C] shrink-0 mt-0.5" />
            <div className="text-[13px] leading-relaxed text-[#C9CDD4]">
              <p className="font-medium text-[#F4F2EE]">À savoir sur la 1re génération</p>
              <p className="mt-1.5">
                Les Svanar Wireless 1re gén. n’ont pas d’application constructeur ni de protocole BLE
                pour changer l’ANC depuis le navigateur. Le basculement Hi-Fi / ANC / Transparence
                s’effectue toujours par <strong className="text-[#F4F2EE]">appui long 3 s à gauche</strong>.
              </p>
              <p className="mt-2">
                L’égaliseur 10 bandes, le lecteur local et le suivi d’autonomie de cette app
                fonctionnent à 100 % en local avec vos écouteurs déjà appairés au téléphone.
              </p>
            </div>
          </div>
        </div>

        {probeState.status === 'connected' && (
          <div className="mt-4 rounded-xl bg-[#D4A85C]/10 border border-[#D4A85C]/30 p-4">
            <div className="flex items-center gap-2 text-sm font-medium text-[#E2BE7D]">
              <CheckCircle2 className="h-4 w-4 shrink-0" />
              <span>{probeState.deviceName || 'Périphérique BLE détecté'}</span>
            </div>
            {typeof probeState.batteryLevel === 'number' ? (
              <div className="mt-2 flex items-center justify-between gap-3">
                <span className="text-xs text-[#C9CDD4] tabular-nums">
                  Batterie signalée : {probeState.batteryLevel} %
                </span>
                <button
                  type="button"
                  onClick={() => {
                    onApplyBattery(probeState.batteryLevel!);
                    onClose();
                  }}
                  className="text-xs font-medium text-[#D4A85C] hover:text-[#E2BE7D] whitespace-nowrap"
                >
                  Appliquer au suivi
                </button>
              </div>
            ) : (
              <p className="mt-1.5 text-xs text-[#9BA0A8]">
                Ce périphérique n’expose pas le service batterie standard BLE (0x180F).
              </p>
            )}
          </div>
        )}

        {probeState.message && probeState.status !== 'connected' && (
          <p className="mt-4 text-xs leading-relaxed text-[#C9CDD4]">
            {probeState.message}
          </p>
        )}

        <div className="mt-6 flex flex-col gap-2.5">
          <button
            type="button"
            onClick={onProbe}
            disabled={probeState.status === 'connecting'}
            className="min-h-[48px] w-full flex items-center justify-center gap-2 rounded-xl bg-[#D4A85C] text-[#0E0F11] text-sm font-semibold hover:bg-[#E2BE7D] active:scale-[0.98] transition-all disabled:opacity-60"
          >
            <Bluetooth className="h-4 w-4" />
            {probeState.status === 'connecting'
              ? 'Recherche BLE en cours…'
              : 'Tester la détection Bluetooth (BLE)'}
          </button>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] w-full rounded-xl bg-white/5 text-[#F4F2EE] text-sm font-medium hover:bg-white/10 transition-colors"
          >
            Continuer avec le suivi manuel
          </button>
        </div>
      </div>
    </div>
  );
}
