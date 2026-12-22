export type ListeningMode = 'hifi' | 'anc' | 'transparency';

export type NavTab = 'control' | 'eq' | 'gestures' | 'specs';

export type TestSignalType = 'none' | 'pink' | 'sweep' | 'left' | 'right' | 'sub';

export interface EQPreset {
  id: string;
  name: string;
  description: string;
  gains: number[]; // 10 bands: 32, 64, 125, 250, 500, 1k, 2k, 4k, 8k, 16k
  preamp: number;
  isCustom?: boolean;
}

export interface BatterySession {
  mode: ListeningMode;
  /** Remaining earbud charge in percent (0..100) at last anchor point */
  anchorPercent: number;
  /** Epoch ms when anchorPercent was last updated while session is active */
  anchorTimestamp: number;
  /** Whether countdown session timer is currently running */
  isTracking: boolean;
  /** Remaining full charge cycles inside the triangular charging case (0..3) */
  caseChargesRemaining: number;
  /** Total cumulative listening minutes logged today */
  sessionMinutesToday: number;
  /** YYYY-MM-DD key for daily counter reset */
  lastActiveDate: string;
}

export interface GestureItem {
  id: string;
  side: 'both' | 'left' | 'right';
  gesture: 'tap1' | 'tap2' | 'tap3' | 'hold3';
  gestureLabel: string;
  action: string;
  detail: string;
  context: 'media' | 'mode' | 'call' | 'assistant';
  chimeFreqs: number[];
}

export interface BluetoothProbeState {
  status: 'idle' | 'unsupported' | 'connecting' | 'connected' | 'cancelled' | 'error';
  deviceName?: string;
  batteryLevel?: number | null;
  message?: string;
}
