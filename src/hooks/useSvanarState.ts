import { useCallback, useEffect, useState } from 'react';
import { BUILTIN_EQ_PRESETS, LISTENING_MODES } from '../data/svanarData';
import type { BatterySession, EQPreset, ListeningMode } from '../types/svanar';

const STORAGE_KEY = 'svanar_control_state_v1';

interface StoredState {
  session: BatterySession;
  eqGains: number[];
  eqPreamp: number;
  eqBalance: number;
  eqBypass: boolean;
  activePresetId: string;
  customPresets: EQPreset[];
  gestureAudioEnabled: boolean;
}

const getTodayKey = () => new Date().toISOString().slice(0, 10);

const defaultState = (): StoredState => ({
  session: {
    mode: 'hifi',
    anchorPercent: 100,
    anchorTimestamp: Date.now(),
    isTracking: false,
    caseChargesRemaining: 3,
    sessionMinutesToday: 0,
    lastActiveDate: getTodayKey(),
  },
  eqGains: Array(10).fill(0),
  eqPreamp: 0,
  eqBalance: 0,
  eqBypass: false,
  activePresetId: 'neutral',
  customPresets: [],
  gestureAudioEnabled: true,
});

function loadState(): StoredState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return defaultState();
    const parsed = JSON.parse(raw) as Partial<StoredState>;
    const fallback = defaultState();
    const today = getTodayKey();
    const session = {
      ...fallback.session,
      ...(parsed.session ?? {}),
    };
    if (session.lastActiveDate !== today) {
      session.sessionMinutesToday = 0;
      session.lastActiveDate = today;
    }
    return {
      session,
      eqGains: Array.isArray(parsed.eqGains) && parsed.eqGains.length === 10 ? parsed.eqGains : fallback.eqGains,
      eqPreamp: typeof parsed.eqPreamp === 'number' ? parsed.eqPreamp : 0,
      eqBalance: typeof parsed.eqBalance === 'number' ? parsed.eqBalance : 0,
      eqBypass: Boolean(parsed.eqBypass),
      activePresetId: typeof parsed.activePresetId === 'string' ? parsed.activePresetId : 'neutral',
      customPresets: Array.isArray(parsed.customPresets) ? parsed.customPresets : [],
      gestureAudioEnabled: typeof parsed.gestureAudioEnabled === 'boolean' ? parsed.gestureAudioEnabled : true,
    };
  } catch {
    return defaultState();
  }
}

export function computeLivePercent(session: BatterySession, now: number): number {
  if (!session.isTracking) return Math.max(0, Math.min(100, session.anchorPercent));
  const elapsedHours = Math.max(0, (now - session.anchorTimestamp) / 3600000);
  const drained = elapsedHours * LISTENING_MODES[session.mode].drainPerHourPct;
  return Math.max(0, Math.min(100, session.anchorPercent - drained));
}

export function useSvanarState() {
  const [state, setState] = useState<StoredState>(() => loadState());
  const [now, setNow] = useState<number>(() => Date.now());

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Storage quota full or unavailable
    }
  }, [state]);

  useEffect(() => {
    if (!state.session.isTracking) return;
    const id = window.setInterval(() => setNow(Date.now()), 15000);
    return () => window.clearInterval(id);
  }, [state.session.isTracking]);

  const livePercent = computeLivePercent(state.session, now);
  const currentModeMeta = LISTENING_MODES[state.session.mode];
  const remainingMinutes = Math.round((livePercent / 100) * currentModeMeta.maxHours * 60);

  const setMode = useCallback((mode: ListeningMode) => {
    const currentNow = Date.now();
    setState((prev) => {
      const pct = computeLivePercent(prev.session, currentNow);
      const addedMin = prev.session.isTracking
        ? Math.round((currentNow - prev.session.anchorTimestamp) / 60000)
        : 0;
      return {
        ...prev,
        session: {
          ...prev.session,
          mode,
          anchorPercent: pct,
          anchorTimestamp: currentNow,
          sessionMinutesToday: prev.session.sessionMinutesToday + Math.max(0, addedMin),
        },
      };
    });
    setNow(currentNow);
  }, []);

  const toggleTracking = useCallback(() => {
    const currentNow = Date.now();
    setState((prev) => {
      const pct = computeLivePercent(prev.session, currentNow);
      const wasTracking = prev.session.isTracking;
      const addedMin = wasTracking
        ? Math.round((currentNow - prev.session.anchorTimestamp) / 60000)
        : 0;
      return {
        ...prev,
        session: {
          ...prev.session,
          isTracking: !wasTracking,
          anchorPercent: pct,
          anchorTimestamp: currentNow,
          sessionMinutesToday: prev.session.sessionMinutesToday + Math.max(0, addedMin),
        },
      };
    });
    setNow(currentNow);
  }, []);

  const setBatteryPercent = useCallback((percent: number) => {
    const currentNow = Date.now();
    setState((prev) => ({
      ...prev,
      session: {
        ...prev.session,
        anchorPercent: Math.max(0, Math.min(100, percent)),
        anchorTimestamp: currentNow,
      },
    }));
    setNow(currentNow);
  }, []);

  const rechargeFromCase = useCallback(() => {
    const currentNow = Date.now();
    setState((prev) => ({
      ...prev,
      session: {
        ...prev.session,
        anchorPercent: 100,
        anchorTimestamp: currentNow,
        isTracking: false,
        caseChargesRemaining: Math.max(0, prev.session.caseChargesRemaining - 1),
      },
    }));
    setNow(currentNow);
  }, []);

  const resetCaseFull = useCallback(() => {
    const currentNow = Date.now();
    setState((prev) => ({
      ...prev,
      session: {
        ...prev.session,
        anchorPercent: 100,
        anchorTimestamp: currentNow,
        caseChargesRemaining: 3,
      },
    }));
    setNow(currentNow);
  }, []);

  const setEqBand = useCallback((index: number, gain: number) => {
    setState((prev) => {
      const next = [...prev.eqGains];
      next[index] = Math.max(-12, Math.min(12, gain));
      return {
        ...prev,
        eqGains: next,
        activePresetId: 'custom',
      };
    });
  }, []);

  const setEqPreamp = useCallback((preamp: number) => {
    setState((prev) => ({ ...prev, eqPreamp: Math.max(-6, Math.min(6, preamp)) }));
  }, []);

  const setEqBalance = useCallback((balance: number) => {
    setState((prev) => ({ ...prev, eqBalance: Math.max(-1, Math.min(1, balance)) }));
  }, []);

  const setEqBypass = useCallback((bypass: boolean) => {
    setState((prev) => ({ ...prev, eqBypass: bypass }));
  }, []);

  const applyPreset = useCallback((preset: EQPreset) => {
    setState((prev) => ({
      ...prev,
      eqGains: [...preset.gains],
      eqPreamp: preset.preamp,
      activePresetId: preset.id,
      eqBypass: false,
    }));
  }, []);

  const saveCustomPreset = useCallback((name: string) => {
    const trimmed = name.trim();
    if (!trimmed) return;
    setState((prev) => {
      const id = `custom-${Date.now()}`;
      const newPreset: EQPreset = {
        id,
        name: trimmed.slice(0, 24),
        description: 'Préréglage personnel enregistré.',
        gains: [...prev.eqGains],
        preamp: prev.eqPreamp,
        isCustom: true,
      };
      return {
        ...prev,
        customPresets: [newPreset, ...prev.customPresets].slice(0, 8),
        activePresetId: id,
      };
    });
  }, []);

  const deleteCustomPreset = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      customPresets: prev.customPresets.filter((p) => p.id !== id),
      activePresetId: prev.activePresetId === id ? 'custom' : prev.activePresetId,
    }));
  }, []);

  const setGestureAudioEnabled = useCallback((enabled: boolean) => {
    setState((prev) => ({ ...prev, gestureAudioEnabled: enabled }));
  }, []);

  const resetAllData = useCallback(() => {
    localStorage.removeItem(STORAGE_KEY);
    setState(defaultState());
    setNow(Date.now());
  }, []);

  const allPresets = [...BUILTIN_EQ_PRESETS, ...state.customPresets];

  return {
    state,
    livePercent,
    remainingMinutes,
    currentModeMeta,
    allPresets,
    setMode,
    toggleTracking,
    setBatteryPercent,
    rechargeFromCase,
    resetCaseFull,
    setEqBand,
    setEqPreamp,
    setEqBalance,
    setEqBypass,
    applyPreset,
    saveCustomPreset,
    deleteCustomPreset,
    setGestureAudioEnabled,
    resetAllData,
  };
}
