import { ChevronDown, Volume2, VolumeX } from 'lucide-react';
import { useState } from 'react';
import { SVANAR_GESTURES } from '../data/svanarData';
import type { GestureItem } from '../types/svanar';
import { audioEngine } from '../utils/audioEngine';

interface GesturesViewProps {
  gestureAudioEnabled: boolean;
  onToggleGestureAudio: (enabled: boolean) => void;
}

type EarbudSide = 'left' | 'right';
type GestureType = 'tap1' | 'tap2' | 'tap3' | 'hold3';

const GESTURE_BUTTONS: Array<{ id: GestureType; label: string; sub: string }> = [
  { id: 'tap1', label: '1 toucher', sub: 'Pression courte' },
  { id: 'tap2', label: '2 touchers', sub: 'Double tap' },
  { id: 'tap3', label: '3 touchers', sub: 'Triple tap' },
  { id: 'hold3', label: 'Maintien 3 s', sub: 'Appui prolongé' },
];

const TIPS = [
  {
    id: 'mode-requirement',
    title: 'Le changement de mode ne répond pas',
    body: 'Sur la 1re génération, les deux écouteurs doivent impérativement être sortis du boîtier et portés simultanément pour que l’appui long de 3 s sur l’écouteur gauche active Hi-Fi, ANC ou Transparence.',
  },
  {
    id: 'reset-pairing',
    title: 'Réinitialiser l’appairage Bluetooth',
    body: 'Replacez les deux écouteurs dans le boîtier triangulaire ouvert, puis maintenez le bouton du boîtier enfoncé pendant environ 10 secondes jusqu’au clignotement du témoin lumineux. Oubliez ensuite « HIFIMAN Svanar Wireless » sur votre téléphone avant de réappairer.',
  },
  {
    id: 'seal-bass',
    title: 'Optimiser la réduction ANC et les basses',
    body: 'Une bonne étanchéité passive est essentielle sur les transducteurs Topology. Si le grave paraît léger ou si l’ANC laisse passer les bruits graves, testez une taille d’embout légèrement supérieure et vérifiez l’équilibre via le signal Grave 60 Hz de l’onglet Égaliseur.',
  },
];

function findGesture(side: EarbudSide, gesture: GestureType): GestureItem | undefined {
  return (
    SVANAR_GESTURES.find((g) => g.side === side && g.gesture === gesture && g.context !== 'call') ??
    SVANAR_GESTURES.find((g) => g.side === 'both' && g.gesture === gesture && g.context !== 'call')
  );
}

export function GesturesView({
  gestureAudioEnabled,
  onToggleGestureAudio,
}: GesturesViewProps) {
  const [side, setSide] = useState<EarbudSide>('left');
  const [selectedGesture, setSelectedGesture] = useState<GestureType>('hold3');
  const [openTip, setOpenTip] = useState<string | null>('mode-requirement');

  const activeResult = findGesture(side, selectedGesture);

  const handleTestGesture = (g: GestureType) => {
    setSelectedGesture(g);
    const match = findGesture(side, g);
    if (gestureAudioEnabled && match) {
      audioEngine.playGestureChime(match.chimeFreqs);
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 lg:gap-6 items-start">
      {/* Interactive simulator */}
      <div className="lg:col-span-6 flex flex-col gap-5">
        <section className="rounded-3xl bg-[#16181B] border border-white/8 overflow-hidden">
          <div className="relative h-[190px] sm:h-[220px] bg-[#0E0F11]">
            <img
              src="/src/assets/images/svanar_earbud_detail_1797936087329.jpg"
              alt="Détail de la zone tactile d’un écouteur Svanar Wireless"
              referrerPolicy="no-referrer"
              className="h-full w-full object-cover object-center"
            />
            <div
              aria-hidden="true"
              className="absolute inset-0 bg-gradient-to-t from-[#16181B] via-[#16181B]/30 to-transparent"
            />
            <div className="absolute bottom-4 left-5 right-5 flex items-end justify-between gap-3">
              <div>
                <h1 className="text-xl font-semibold text-[#F4F2EE]">
                  Commandes tactiles
                </h1>
                <p className="mt-0.5 text-xs text-[#C9CDD4]">
                  Simulateur de gestes officiels (1re gén.)
                </p>
              </div>
              <button
                type="button"
                onClick={() => onToggleGestureAudio(!gestureAudioEnabled)}
                aria-label={gestureAudioEnabled ? 'Désactiver le bip' : 'Activer le bip'}
                className="min-h-[40px] min-w-[40px] rounded-xl bg-[#0E0F11]/80 border border-white/15 flex items-center justify-center text-[#D4A85C] hover:border-[#D4A85C]/60 transition-colors"
              >
                {gestureAudioEnabled ? (
                  <Volume2 className="h-4 w-4" />
                ) : (
                  <VolumeX className="h-4 w-4 text-[#9BA0A8]" />
                )}
              </button>
            </div>
          </div>

          <div className="p-5 sm:p-6">
            {/* Side switcher */}
            <div className="grid grid-cols-2 gap-1.5 p-1 rounded-2xl bg-[#0E0F11] border border-white/6">
              {(['left', 'right'] as EarbudSide[]).map((s) => {
                const active = side === s;
                return (
                  <button
                    key={s}
                    type="button"
                    onClick={() => setSide(s)}
                    className={`min-h-[44px] rounded-xl text-xs font-semibold transition-all ${
                      active
                        ? 'bg-[#D4A85C] text-[#0E0F11]'
                        : 'text-[#C9CDD4] hover:text-[#F4F2EE]'
                    }`}
                  >
                    {s === 'left' ? 'Écouteur gauche (G)' : 'Écouteur droit (D)'}
                  </button>
                );
              })}
            </div>

            {/* Gesture buttons */}
            <div className="mt-4 grid grid-cols-2 gap-2.5">
              {GESTURE_BUTTONS.map((btn) => {
                const active = selectedGesture === btn.id;
                return (
                  <button
                    key={btn.id}
                    type="button"
                    onClick={() => handleTestGesture(btn.id)}
                    className={`min-h-[64px] p-3.5 rounded-2xl text-left border transition-all active:scale-[0.98] ${
                      active
                        ? 'bg-[#D4A85C]/12 border-[#D4A85C]/50'
                        : 'bg-[#0E0F11] border-white/8 hover:border-white/20'
                    }`}
                  >
                    <p className={`text-sm font-semibold ${active ? 'text-[#E2BE7D]' : 'text-[#F4F2EE]'}`}>
                      {btn.label}
                    </p>
                    <p className="mt-0.5 text-[11px] text-[#9BA0A8]">{btn.sub}</p>
                  </button>
                );
              })}
            </div>

            {/* Result display */}
            {activeResult && (
              <div className="mt-5 rounded-2xl bg-[#0E0F11] border border-white/8 p-4">
                <p className="text-xs text-[#D4A85C] font-medium">
                  {side === 'left' ? 'Gauche' : 'Droit'} · {activeResult.gestureLabel}
                </p>
                <p className="mt-1 text-base font-semibold text-[#F4F2EE]">
                  {activeResult.action}
                </p>
                <p className="mt-1.5 text-[13px] leading-relaxed text-[#C9CDD4]">
                  {activeResult.detail}
                </p>
              </div>
            )}
          </div>
        </section>
      </div>

      {/* Reference list & troubleshooting */}
      <div className="lg:col-span-6 flex flex-col gap-5">
        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6">
          <h2 className="text-base font-semibold text-[#F4F2EE]">
            Aide-mémoire complet
          </h2>
          <div className="mt-3 divide-y divide-white/8">
            {SVANAR_GESTURES.map((g) => (
              <div key={g.id} className="py-3.5 first:pt-1 last:pb-1 flex items-start justify-between gap-4">
                <div className="min-w-0">
                  <p className="text-sm font-medium text-[#F4F2EE]">{g.action}</p>
                  <p className="mt-0.5 text-xs leading-relaxed text-[#9BA0A8]">
                    {g.detail}
                  </p>
                </div>
                <div className="text-right shrink-0">
                  <p className="text-xs font-mono text-[#E2BE7D] whitespace-nowrap">
                    {g.gestureLabel}
                  </p>
                  <p className="mt-0.5 text-[11px] text-[#9BA0A8]">
                    {g.side === 'both' ? 'G ou D' : g.side === 'left' ? 'Gauche' : 'Droit'}
                  </p>
                </div>
              </div>
            ))}
          </div>
        </section>

        <section className="rounded-3xl bg-[#16181B] border border-white/8 p-5 sm:p-6">
          <h2 className="text-base font-semibold text-[#F4F2EE]">
            Dépannage rapide
          </h2>
          <div className="mt-3 divide-y divide-white/8">
            {TIPS.map((tip) => {
              const isOpen = openTip === tip.id;
              return (
                <div key={tip.id} className="py-1">
                  <button
                    type="button"
                    onClick={() => setOpenTip(isOpen ? null : tip.id)}
                    aria-expanded={isOpen}
                    className="min-h-[52px] w-full flex items-center justify-between gap-3 text-left"
                  >
                    <span className="text-[13px] font-medium text-[#F4F2EE]">
                      {tip.title}
                    </span>
                    <ChevronDown
                      className={`h-4 w-4 text-[#9BA0A8] shrink-0 transition-transform ${
                        isOpen ? 'rotate-180 text-[#D4A85C]' : ''
                      }`}
                    />
                  </button>
                  {isOpen && (
                    <p className="pb-3.5 text-xs leading-relaxed text-[#C9CDD4]">
                      {tip.body}
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
}
