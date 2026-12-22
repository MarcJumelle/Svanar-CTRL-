import { RotateCcw, Smartphone, Volume2 } from 'lucide-react';
import { useState } from 'react';
import { SVANAR_SPECS } from '../data/svanarData';
import { PWAInstallButton } from './PWAInstallSheet';

interface SpecsViewProps {
  gestureAudioEnabled: boolean;
  onToggleGestureAudio: (enabled: boolean) => void;
  onResetAllData: () => void;
}

export function SpecsView({
  gestureAudioEnabled,
  onToggleGestureAudio,
  onResetAllData,
}: SpecsViewProps) {
  const [confirmReset, setConfirmReset] = useState(false);

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 lg:gap-6 items-start">
      {/* Architecture hero & notes */}
      <div className="lg:col-span-5 flex flex-col gap-5">
        <section className="overflow-hidden rounded-3xl bg-[#16181B] border border-white/8">
          <div className="relative h-[190px] sm:h-[210px] bg-[#0E0F11]">
            <img
              src="/src/assets/images/svanar_acoustic_driver_1797936087081.jpg"
              alt="Vue macro du transducteur Topology"
              referrerPolicy="no-referrer"
              className="h-full w-full object-cover object-center"
            />
            <div
              aria-hidden="true"
              className="absolute inset-0 bg-gradient-to-t from-[#16181B] via-[#16181B]/25 to-transparent"
            />
          </div>
          <div className="p-5 sm:p-6">
            <p className="text-xs font-medium text-[#E2BE7D]">
              Architecture acoustique
            </p>
            <h1 className="mt-1 text-xl font-semibold text-[#F4F2EE]">
              Diaphragme Topology & R2R
            </h1>
            <p className="mt-2.5 text-[13px] leading-relaxed text-[#C9CDD4]">
              La première génération des HIFIMAN Svanar Wireless embarque un DAC discret
              R2R Himalaya associé à un transducteur dynamique dont la membrane reçoit un
              dépôt nanoparticulaire géométrique pour limiter la distorsion et étendre la
              scène sonore jusqu’à 35 kHz.
            </p>
          </div>
        </section>

        {/* Preferences */}
        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6 space-y-5">
          <h2 className="text-base font-semibold text-[#F4F2EE]">
            Préférences du compagnon
          </h2>

          <div className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-3 min-w-0">
              <Volume2 className="h-4.5 w-4.5 text-[#D4A85C] shrink-0" />
              <div>
                <p className="text-sm font-medium text-[#F4F2EE]">
                  Retour sonore des gestes
                </p>
                <p className="text-xs text-[#9BA0A8]">
                  Bip discret dans le simulateur tactile
                </p>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={gestureAudioEnabled}
              onClick={() => onToggleGestureAudio(!gestureAudioEnabled)}
              className={`relative h-7 w-12 shrink-0 rounded-full transition-colors ${
                gestureAudioEnabled ? 'bg-[#D4A85C]' : 'bg-white/15'
              }`}
            >
              <span
                className={`block h-5 w-5 rounded-full bg-[#0E0F11] shadow transition-transform ${
                  gestureAudioEnabled ? 'translate-x-6' : 'translate-x-1'
                }`}
              />
            </button>
          </div>

          <div className="pt-4 border-t border-white/8">
            <div className="flex items-center gap-2.5 mb-3">
              <Smartphone className="h-4.5 w-4.5 text-[#D4A85C]" />
              <p className="text-sm font-medium text-[#F4F2EE]">
                Installer sur l’écran d’accueil
              </p>
            </div>
            <PWAInstallButton />
          </div>

          <div className="pt-4 border-t border-white/8">
            {!confirmReset ? (
              <button
                type="button"
                onClick={() => setConfirmReset(true)}
                className="min-h-[44px] w-full rounded-xl bg-white/5 text-xs font-medium text-[#C9CDD4] hover:text-[#E57A60] hover:bg-white/8 inline-flex items-center justify-center gap-2 transition-colors"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Réinitialiser l’autonomie et les profils
              </button>
            ) : (
              <div className="space-y-2.5">
                <p className="text-xs text-[#C9CDD4]">
                  Toutes vos préférences locales (préréglages EQ et session batterie) seront effacées.
                </p>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setConfirmReset(false)}
                    className="min-h-[44px] rounded-xl bg-white/8 text-xs font-medium text-[#F4F2EE]"
                  >
                    Annuler
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onResetAllData();
                      setConfirmReset(false);
                    }}
                    className="min-h-[44px] rounded-xl bg-[#E57A60] text-[#0E0F11] text-xs font-semibold"
                  >
                    Confirmer
                  </button>
                </div>
              </div>
            )}
          </div>
        </section>
      </div>

      {/* Specs table */}
      <div className="lg:col-span-7">
        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6">
          <h2 className="text-base font-semibold text-[#F4F2EE]">
            Fiche technique officielle
          </h2>
          <p className="mt-1 text-xs text-[#9BA0A8]">
            HIFIMAN Svanar Wireless · 1re génération
          </p>

          <dl className="mt-4 divide-y divide-white/8">
            {SVANAR_SPECS.map((spec) => (
              <div
                key={spec.label}
                className="py-3.5 flex flex-col sm:flex-row sm:items-baseline sm:justify-between gap-1 sm:gap-6"
              >
                <dt className="text-xs sm:text-[13px] text-[#9BA0A8]">
                  {spec.label}
                </dt>
                <dd className="sm:text-right">
                  <span className="font-mono text-[13px] font-medium text-[#F4F2EE] tabular-nums">
                    {spec.value}
                  </span>
                  {spec.note && (
                    <span className="block mt-0.5 text-[11px] text-[#9BA0A8]">
                      {spec.note}
                    </span>
                  )}
                </dd>
              </div>
            ))}
          </dl>
        </section>
      </div>
    </div>
  );
}
