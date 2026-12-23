export type UnitKey = 'U' | 'K' | 'M' | 'G' | 'T';

export const UNITS: readonly UnitKey[] = ['U', 'K', 'M', 'G', 'T'] as const;

export const UNIT_MULTIPLIERS: Record<UnitKey, number> = {
  U: 1,
  K: 1_000,
  M: 1_000_000,
  G: 1_000_000_000,
  T: 1_000_000_000_000,
};

export const UNIT_LABELS: ReadonlyArray<{
  unit: UnitKey;
  label: string;
  valueText: string;
}> = [
  { unit: 'U', label: 'Unidades', valueText: '1' },
  { unit: 'K', label: 'Miles', valueText: '1,000' },
  { unit: 'M', label: 'Millones', valueText: '1,000,000' },
  { unit: 'G', label: 'Mil millones', valueText: '1,000,000,000' },
  { unit: 'T', label: 'Billones', valueText: '1,000,000,000,000' },
];

export interface CalculatorInputs {
  tropas: string;
  tropasUnit: UnitKey;
  delantero: string;
  defensa: string;
  extra: string;
  extraUnit: UnitKey;
}

export interface CalculationEntry {
  id: string;
  tropasDisplay: string;
  delantero: string;
  defensa: string;
  extraDisplay: string;
  resultText: string;
  inputs: CalculatorInputs;
  createdAt: number;
}

export type ValidationResult =
  | { ok: true; resultText: string; tropasDisplay: string; extraDisplay: string }
  | { ok: false; error: string };

/** Parses a decimal string accepting either dot or comma as decimal separator. */
export function parseDecimal(raw: string): number {
  const cleaned = raw.trim().replace(/\s+/g, '').replace(',', '.');
  if (cleaned === '') return NaN;
  return Number(cleaned);
}

/**
 * Formats an absolute value into U, K, M, G, or T (1 to 999 range where possible),
 * truncating to 2 decimal places with a tiny floating-point epsilon so exact values
 * like 168.05M and 48M stay clean and 4.85769...G displays as 4.85G.
 */
export function formatCompactUnit(rawValue: number): string {
  if (!Number.isFinite(rawValue) || rawValue <= 0) {
    return '0U';
  }

  const EPS = 1e-9;
  let chosenUnit: UnitKey = 'U';

  for (let i = UNITS.length - 1; i >= 0; i--) {
    const unit = UNITS[i];
    if (rawValue + EPS >= UNIT_MULTIPLIERS[unit]) {
      chosenUnit = unit;
      break;
    }
  }

  const scaled = rawValue / UNIT_MULTIPLIERS[chosenUnit];
  const truncated = Math.floor((scaled + EPS) * 100) / 100;
  const formattedNumber = truncated.toFixed(2).replace(/\.?0+$/, '');

  return `${formattedNumber}${chosenUnit}`;
}

/** Formats user input value + unit cleanly for display (e.g. "5G", "50M"). */
export function formatInputUnit(raw: string, unit: UnitKey): string {
  const trimmed = raw.trim().replace(',', '.');
  if (!trimmed) return '';
  const n = Number(trimmed);
  if (!Number.isFinite(n)) return `${trimmed}${unit}`;
  const clean = n.toString();
  return `${clean}${unit}`;
}

/** Runs validation and returns the formatted final output only. */
export function computeOutput(inputs: CalculatorInputs): ValidationResult {
  const tropasVal = parseDecimal(inputs.tropas);
  if (!Number.isFinite(tropasVal) || tropasVal < 1 || tropasVal > 999) {
    return {
      ok: false,
      error: 'Ingresa Tropas entre 1 y 999.',
    };
  }

  const delanteroVal = parseDecimal(inputs.delantero);
  if (!Number.isFinite(delanteroVal) || delanteroVal < 0) {
    return {
      ok: false,
      error: 'Ingresa un porcentaje válido en Delantero.',
    };
  }

  const defensaVal = parseDecimal(inputs.defensa);
  if (!Number.isFinite(defensaVal) || defensaVal < 0) {
    return {
      ok: false,
      error: 'Ingresa un porcentaje válido en Defensa.',
    };
  }

  let extraReal = 0;
  let extraDisplay = '0';
  if (inputs.extra.trim() !== '') {
    const extraVal = parseDecimal(inputs.extra);
    if (!Number.isFinite(extraVal) || extraVal < 0 || extraVal > 999) {
      return {
        ok: false,
        error: 'Extra debe estar entre 1 y 999 (o vacío).',
      };
    }
    if (extraVal > 0 && extraVal < 1) {
      return {
        ok: false,
        error: 'Extra debe ser entre 1 y 999 (o dejarse vacío).',
      };
    }
    extraReal = extraVal * UNIT_MULTIPLIERS[inputs.extraUnit];
    extraDisplay = extraVal === 0 ? '0' : formatInputUnit(inputs.extra, inputs.extraUnit);
  }

  const tropasReal = tropasVal * UNIT_MULTIPLIERS[inputs.tropasUnit];
  const atkFactor = 1 + delanteroVal / 100;
  const defFactor = 1 + defensaVal / 100;

  if (defFactor <= 0) {
    return {
      ok: false,
      error: 'El valor de Defensa no es válido.',
    };
  }

  const rawResult = (tropasReal * atkFactor) / defFactor + extraReal;
  const resultText = formatCompactUnit(rawResult);

  return {
    ok: true,
    resultText,
    tropasDisplay: formatInputUnit(inputs.tropas, inputs.tropasUnit),
    extraDisplay,
  };
}

export function formatSummaryText(
  tropasDisplay: string,
  delantero: string,
  defensa: string,
  extraDisplay: string
): string {
  const parts = [
    `${tropasDisplay} tropas`,
    `${delantero.trim()}% Del.`,
    `${defensa.trim()}% Def.`,
  ];
  if (extraDisplay && extraDisplay !== '0') {
    parts.push(`+${extraDisplay}`);
  }
  return parts.join(' · ');
}

export const EMPTY_INPUTS: CalculatorInputs = {
  tropas: '',
  tropasUnit: 'M',
  delantero: '',
  defensa: '',
  extra: '',
  extraUnit: 'M',
};

export const EXAMPLE_INPUTS: CalculatorInputs = {
  tropas: '569',
  tropasUnit: 'M',
  delantero: '225',
  defensa: '238',
  extra: '50',
  extraUnit: 'M',
};

export const EXAMPLE_INPUTS_ALT: CalculatorInputs = {
  tropas: '5',
  tropasUnit: 'G',
  delantero: '225',
  defensa: '238',
  extra: '50',
  extraUnit: 'M',
};

const STORAGE_KEY_HISTORY = 'calc_flotante_history_v1';
const STORAGE_KEY_STATE = 'calc_flotante_state_v1';

export interface PersistedOverlayState {
  bubblePos?: { x: number; y: number };
  windowPos?: { x: number; y: number };
  opacity: number;
}

export function loadHistory(): CalculationEntry[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY_HISTORY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.slice(0, 12) : [];
  } catch {
    return [];
  }
}

export function saveHistory(items: CalculationEntry[]): void {
  try {
    localStorage.setItem(STORAGE_KEY_HISTORY, JSON.stringify(items.slice(0, 12)));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadOverlayState(): PersistedOverlayState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY_STATE);
    if (!raw) return { opacity: 0.96 };
    const parsed = JSON.parse(raw) as Partial<PersistedOverlayState>;
    const opacity =
      typeof parsed.opacity === 'number' && parsed.opacity >= 0.6 && parsed.opacity <= 1
        ? parsed.opacity
        : 0.96;
    return {
      bubblePos: parsed.bubblePos,
      windowPos: parsed.windowPos,
      opacity,
    };
  } catch {
    return { opacity: 0.96 };
  }
}

export function saveOverlayState(state: PersistedOverlayState): void {
  try {
    localStorage.setItem(STORAGE_KEY_STATE, JSON.stringify(state));
  } catch {
    // Ignore storage quota errors
  }
}
