import type { EQPreset, GestureItem, ListeningMode } from '../types/svanar';

export const EQ_FREQUENCIES = [32, 64, 125, 250, 500, 1000, 2000, 4000, 8000, 16000] as const;

export const EQ_LABELS = ['32', '64', '125', '250', '500', '1k', '2k', '4k', '8k', '16k'] as const;

export interface ModeMeta {
  id: ListeningMode;
  label: string;
  shortLabel: string;
  maxHours: number;
  drainPerHourPct: number;
  summary: string;
  hardwareHint: string;
  acousticProfile: string;
}

export const LISTENING_MODES: Record<ListeningMode, ModeMeta> = {
  hifi: {
    id: 'hifi',
    label: 'Hi-Fi',
    shortLabel: 'Hi-Fi',
    maxHours: 4,
    drainPerHourPct: 100 / 4,
    summary: 'DAC R2R Himalaya et amplification dédiée actifs à pleine puissance.',
    hardwareHint: 'Mode par défaut à la sortie du boîtier triangulaire.',
    acousticProfile: 'Fidélité maximale · Aucune atténuation numérique',
  },
  anc: {
    id: 'anc',
    label: 'ANC',
    shortLabel: 'ANC',
    maxHours: 6,
    drainPerHourPct: 100 / 6,
    summary: 'Réduction active du bruit ambiant jusqu’à 35 dB pour les transports.',
    hardwareHint: 'Appui long 3 s sur l’écouteur gauche (les deux portés).',
    acousticProfile: 'Atténuation jusqu’à −35 dB · Bas-médium isolé',
  },
  transparency: {
    id: 'transparency',
    label: 'Transparence',
    shortLabel: 'Transp.',
    maxHours: 7,
    drainPerHourPct: 100 / 7,
    summary: 'Laisse passer les voix et l’environnement sans retirer les écouteurs.',
    hardwareHint: 'Appui long 3 s sur l’écouteur gauche pour basculer.',
    acousticProfile: 'Captation ambiante naturelle · Autonomie étendue',
  },
};

export const BUILTIN_EQ_PRESETS: EQPreset[] = [
  {
    id: 'neutral',
    name: 'R2R Direct',
    description: 'Courbe plate, signature naturelle d’origine des Svanar.',
    gains: [0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
    preamp: 0,
  },
  {
    id: 'bass-warm',
    name: 'Basses chaudes',
    description: 'Renforce l’infra-grave et l’assise rythmique sans masquer les voix.',
    gains: [4.5, 4, 2.5, 0.5, -0.5, 0, 0.5, 1, 1, 0.5],
    preamp: -3,
  },
  {
    id: 'vocal-studio',
    name: 'Voix & Studio',
    description: 'Met en avant les médiums vocaux et l’intelligibilité acoustique.',
    gains: [-1.5, -1, 0, 1, 2.5, 3, 2, 1, 0, -0.5],
    preamp: -2,
  },
  {
    id: 'classical-stage',
    name: 'Scène classique',
    description: 'Aération dans le haut du spectre et grave ample et tenu.',
    gains: [2, 1.5, 0.5, -0.5, 0, 0.5, 1, 2, 2.5, 3],
    preamp: -2,
  },
  {
    id: 'treble-detail',
    name: 'Détails aigus',
    description: 'Précision accrue sur les transitoires et harmoniques fines.',
    gains: [0, 0, -0.5, -0.5, 0, 0.5, 1.5, 2.5, 3.5, 4],
    preamp: -2.5,
  },
  {
    id: 'anc-comp',
    name: 'Compens. ANC',
    description: 'Équilibre subtil pour compenser la réduction de bruit dans le métro.',
    gains: [3, 2.5, 1, 0, 0, 0.5, 1, 1.5, 1.5, 1],
    preamp: -2,
  },
];

export const SVANAR_GESTURES: GestureItem[] = [
  {
    id: 'both-tap1',
    side: 'both',
    gesture: 'tap1',
    gestureLabel: '1 toucher',
    action: 'Lecture / Pause',
    detail: 'Fonctionne indifféremment sur la façade tactile gauche ou droite.',
    context: 'media',
    chimeFreqs: [523],
  },
  {
    id: 'both-tap2',
    side: 'both',
    gesture: 'tap2',
    gestureLabel: '2 touchers',
    action: 'Piste précédente / Appel',
    detail: 'Revient au morceau précédent en écoute, ou décroche / raccroche un appel.',
    context: 'media',
    chimeFreqs: [440, 392],
  },
  {
    id: 'both-tap3',
    side: 'both',
    gesture: 'tap3',
    gestureLabel: '3 touchers',
    action: 'Piste suivante',
    detail: 'Passe au morceau suivant depuis l’écouteur gauche ou droit.',
    context: 'media',
    chimeFreqs: [440, 523, 659],
  },
  {
    id: 'left-hold3',
    side: 'left',
    gesture: 'hold3',
    gestureLabel: 'Appui long 3 s',
    action: 'Changer de mode',
    detail: 'Cycle entre Hi-Fi, ANC (−35 dB) et Transparence. Les deux écouteurs doivent être portés.',
    context: 'mode',
    chimeFreqs: [330, 494],
  },
  {
    id: 'right-hold3',
    side: 'right',
    gesture: 'hold3',
    gestureLabel: 'Appui long 3 s',
    action: 'Assistant vocal',
    detail: 'Active Siri ou l’Assistant Google de votre téléphone (ou rejette un appel entrant).',
    context: 'assistant',
    chimeFreqs: [587, 784],
  },
  {
    id: 'both-hold3-call',
    side: 'both',
    gesture: 'hold3',
    gestureLabel: 'Appui long 3 s (appel)',
    action: 'Rejeter l’appel',
    detail: 'Lors d’une sonnerie entrante, un maintien de 3 s sur un des deux écouteurs refuse l’appel.',
    context: 'call',
    chimeFreqs: [392, 294],
  },
];

export const SVANAR_SPECS: Array<{ label: string; value: string; note?: string }> = [
  { label: 'Réponse en fréquence', value: '10 Hz – 35 kHz' },
  { label: 'Transducteur', value: 'Dynamique Topology', note: 'Membrane à revêtement nanoparticulaire' },
  { label: 'Conversion', value: 'DAC R2R Himalaya', note: 'Architecture discrète intégrée' },
  { label: 'Bluetooth', value: 'Version 5.2', note: 'Portée nominale ~15 m' },
  { label: 'Codecs pris en charge', value: 'LDAC · AAC · SBC' },
  { label: 'Réduction active (ANC)', value: 'Jusqu’à 35 dB' },
  { label: 'Autonomie Hi-Fi', value: 'Jusqu’à 4 h' },
  { label: 'Autonomie ANC', value: 'Jusqu’à 6 h' },
  { label: 'Autonomie Transparence', value: 'Jusqu’à 7 h' },
  { label: 'Temps de charge', value: '1 h / 3 h', note: 'Écouteurs / boîtier triangulaire' },
  { label: 'Étanchéité', value: 'IPX5', note: 'Résiste à la sueur et aux éclaboussures' },
  { label: 'Application officielle', value: 'Aucune (1re gén.)', note: 'Pilotage matériel via zones tactiles' },
];
