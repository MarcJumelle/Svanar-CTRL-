import { Download, Share, X } from 'lucide-react';
import { useState } from 'react';
import { usePWAInstall } from '../hooks/usePWAInstall';

interface PWAInstallButtonProps {
  compact?: boolean;
}

export function PWAInstallButton({ compact = false }: PWAInstallButtonProps) {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showIOSGuide, setShowIOSGuide] = useState(false);

  if (isInstalled) return null;

  if (!isInstallable && !isIOS) {
    if (compact) return null;
    return (
      <p className="text-xs text-[#9BA0A8]">
        Sur mobile, ouvrez le menu du navigateur et choisissez « Installer l’application » ou « Ajouter à l’écran d’accueil ».
      </p>
    );
  }

  return (
    <>
      <button
        type="button"
        onClick={() => (isInstallable ? void install() : setShowIOSGuide(true))}
        className={
          compact
            ? 'min-h-[40px] px-3 flex items-center gap-1.5 rounded-lg border border-white/12 text-xs font-medium text-[#F4F2EE] hover:bg-white/5 transition-colors whitespace-nowrap shrink-0'
            : 'min-h-[44px] px-4 flex items-center justify-center gap-2 rounded-xl bg-white/8 text-sm font-medium text-[#F4F2EE] hover:bg-white/12 transition-colors whitespace-nowrap'
        }
      >
        <Download className="h-3.5 w-3.5 text-[#D4A85C]" />
        <span>Installer</span>
      </button>

      {showIOSGuide && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/75 backdrop-blur-sm p-0 sm:p-4"
          role="dialog"
          aria-modal="true"
          onClick={() => setShowIOSGuide(false)}
        >
          <div
            className="w-full sm:max-w-sm rounded-t-3xl sm:rounded-2xl bg-[#16181B] border border-white/10 p-6 pb-8 sm:pb-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-4">
              <h3 className="text-base font-semibold text-[#F4F2EE]">
                Installer sur iPhone
              </h3>
              <button
                type="button"
                onClick={() => setShowIOSGuide(false)}
                aria-label="Fermer"
                className="min-h-[44px] min-w-[44px] -mr-2 -mt-2 flex items-center justify-center rounded-full text-[#9BA0A8] hover:text-[#F4F2EE]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <ol className="mt-4 space-y-3 text-[13px] leading-relaxed text-[#C9CDD4]">
              <li className="flex items-start gap-3">
                <span className="font-mono text-xs text-[#D4A85C] mt-0.5 tabular-nums">1.</span>
                <span>
                  Touchez le bouton <strong className="text-[#F4F2EE]">Partager</strong>{' '}
                  <Share className="inline h-3.5 w-3.5 text-[#D4A85C] -mt-0.5" /> dans la barre Safari.
                </span>
              </li>
              <li className="flex items-start gap-3">
                <span className="font-mono text-xs text-[#D4A85C] mt-0.5 tabular-nums">2.</span>
                <span>
                  Faites défiler vers le bas puis sélectionnez{' '}
                  <strong className="text-[#F4F2EE]">Sur l’écran d’accueil</strong>.
                </span>
              </li>
              <li className="flex items-start gap-3">
                <span className="font-mono text-xs text-[#D4A85C] mt-0.5 tabular-nums">3.</span>
                <span>
                  Validez <strong className="text-[#F4F2EE]">Ajouter</strong> pour lancer Svanar Control en plein écran.
                </span>
              </li>
            </ol>
            <button
              type="button"
              onClick={() => setShowIOSGuide(false)}
              className="mt-6 min-h-[44px] w-full rounded-xl bg-[#D4A85C] text-[#0E0F11] text-sm font-semibold hover:bg-[#E2BE7D] transition-colors"
            >
              Compris
            </button>
          </div>
        </div>
      )}
    </>
  );
}
