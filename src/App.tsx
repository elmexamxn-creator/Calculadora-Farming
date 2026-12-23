import { useCallback, useEffect, useState } from 'react';
import { Calculator, Compass, Play } from 'lucide-react';
import {
  FloatingCalculator,
  type OverlayMode,
} from './components/FloatingCalculator';
import {
  computeOutput,
  EMPTY_INPUTS,
  EXAMPLE_INPUTS,
  EXAMPLE_INPUTS_ALT,
  formatSummaryText,
  loadHistory,
  loadOverlayState,
  saveHistory,
  saveOverlayState,
  UNIT_LABELS,
  type CalculationEntry,
  type CalculatorInputs,
} from './lib/calculator';

function getDefaultBubblePos(): { x: number; y: number } {
  if (typeof window === 'undefined') return { x: 300, y: 120 };
  return {
    x: Math.max(10, window.innerWidth - 72),
    y: Math.max(76, Math.round(window.innerHeight * 0.22)),
  };
}

function getDefaultWindowPos(): { x: number; y: number } {
  if (typeof window === 'undefined') return { x: 10, y: 68 };
  const w = Math.min(960, window.innerWidth - 20);
  const x = Math.max(10, Math.round((window.innerWidth - w) / 2));
  const y = 70;
  return { x, y };
}

export default function App() {
  const [initialOverlay] = useState(() => loadOverlayState());
  const [initialCalc] = useState(() => {
    const out = computeOutput(EXAMPLE_INPUTS);
    if (out.ok) {
      return {
        resultText: out.resultText,
        summaryText: formatSummaryText(
          out.tropasDisplay,
          EXAMPLE_INPUTS.delantero,
          EXAMPLE_INPUTS.defensa,
          out.extraDisplay
        ),
      };
    }
    return { resultText: null, summaryText: null };
  });

  const [mode, setMode] = useState<OverlayMode>('open');
  const [inputs, setInputs] = useState<CalculatorInputs>(EXAMPLE_INPUTS);
  const [resultText, setResultText] = useState<string | null>(initialCalc.resultText);
  const [summaryText, setSummaryText] = useState<string | null>(initialCalc.summaryText);
  const [errorText, setErrorText] = useState<string | null>(null);
  const [history, setHistory] = useState<CalculationEntry[]>(() => loadHistory());

  const [opacity, setOpacity] = useState<number>(initialOverlay.opacity);
  const [bubblePos, setBubblePos] = useState<{ x: number; y: number }>(
    () => initialOverlay.bubblePos ?? getDefaultBubblePos()
  );
  const [windowPos, setWindowPos] = useState<{ x: number; y: number }>(() =>
    getDefaultWindowPos()
  );

  // Persist overlay positions and opacity locally
  useEffect(() => {
    saveOverlayState({ bubblePos, windowPos, opacity });
  }, [bubblePos, windowPos, opacity]);

  // Persist history locally
  useEffect(() => {
    saveHistory(history);
  }, [history]);

  const handleCalculate = useCallback(
    (overrideInputs?: CalculatorInputs) => {
      const target = overrideInputs ?? inputs;
      const outcome = computeOutput(target);
      if (!outcome.ok) {
        setErrorText(outcome.error);
        setResultText(null);
        setSummaryText(null);
        return;
      }

      const summary = formatSummaryText(
        outcome.tropasDisplay,
        target.delantero,
        target.defensa,
        outcome.extraDisplay
      );

      setErrorText(null);
      setResultText(outcome.resultText);
      setSummaryText(summary);

      const entry: CalculationEntry = {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        tropasDisplay: outcome.tropasDisplay,
        delantero: `${target.delantero.trim()}%`,
        defensa: `${target.defensa.trim()}%`,
        extraDisplay: outcome.extraDisplay,
        resultText: outcome.resultText,
        inputs: { ...target },
        createdAt: Date.now(),
      };

      setHistory((prev) => [entry, ...prev].slice(0, 12));
    },
    [inputs]
  );

  const handleClear = useCallback(() => {
    setInputs(EMPTY_INPUTS);
    setResultText(null);
    setSummaryText(null);
    setErrorText(null);
  }, []);

  const handleApplyPreset = useCallback(
    (preset: CalculatorInputs) => {
      setInputs(preset);
      setMode('open');
      handleCalculate(preset);
    },
    [handleCalculate]
  );

  const handleResetPositions = useCallback(() => {
    setBubblePos(getDefaultBubblePos());
    setWindowPos(getDefaultWindowPos());
  }, []);

  const handleLoadEntry = useCallback((entry: CalculationEntry) => {
    setInputs(entry.inputs);
    setResultText(entry.resultText);
    setSummaryText(
      formatSummaryText(
        entry.tropasDisplay,
        entry.inputs.delantero,
        entry.inputs.defensa,
        entry.extraDisplay
      )
    );
    setErrorText(null);
    setMode('open');
  }, []);

  return (
    <div className="min-h-dvh bg-[#050608] canvas-grid text-zinc-100 flex flex-col">
      {/* Slim top header */}
      <header className="sticky top-0 z-30 h-13 border-b border-orange-500/20 bg-[#050608]/90 backdrop-blur-md">
        <div className="mx-auto flex h-full max-w-5xl items-center justify-between gap-4 px-4 sm:px-6">
          <span
            className="text-sm font-bold tracking-tight text-amber-400 whitespace-nowrap shrink-0"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            CalcFlotante
          </span>

          <button
            type="button"
            onClick={() => setMode(mode === 'open' ? 'bubble' : 'open')}
            className="min-h-[34px] px-3.5 rounded-lg bg-amber-400 hover:bg-amber-300 active:scale-[0.98] text-zinc-950 text-xs font-bold transition-all whitespace-nowrap shrink-0 cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-200"
          >
            {mode === 'open' ? 'Minimizar a burbuja' : 'Abrir calculadora'}
          </button>
        </div>
      </header>

      {/* Quiet workspace pushed below the default horizontal floating bar */}
      <main className="flex-1 mx-auto w-full max-w-5xl px-4 sm:px-6 pt-[390px] sm:pt-[340px] pb-10">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-5 items-stretch">
          {/* Controls */}
          <section className="md:col-span-7 rounded-2xl bg-[#0B0C10] border border-orange-500/25 p-5 flex flex-col justify-between gap-5">
            <div className="space-y-1.5">
              <h1
                className="text-lg font-bold tracking-tight text-zinc-100"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Barra flotante horizontal
              </h1>
              <p className="text-sm text-zinc-400 leading-relaxed">
                Arrastra el encabezado para moverla sobre la pantalla, usa el botón de expandir
                para ajustarla al ancho completo o minimízala a burbuja cuando no la necesites.
              </p>
            </div>

            <div className="space-y-4">
              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={() => setMode(mode === 'closed' ? 'bubble' : 'open')}
                  className="min-h-[40px] px-4 rounded-lg bg-amber-400 hover:bg-amber-300 text-zinc-950 text-xs font-bold inline-flex items-center gap-1.5 transition-colors whitespace-nowrap cursor-pointer"
                >
                  <Calculator className="w-3.5 h-3.5" />
                  <span>{mode === 'closed' ? 'Mostrar burbuja' : 'Mostrar barra'}</span>
                </button>

                <button
                  type="button"
                  onClick={() => handleApplyPreset(EXAMPLE_INPUTS)}
                  className="min-h-[40px] px-3.5 rounded-lg bg-[#14161D] hover:bg-zinc-800 border border-orange-500/30 text-amber-300 text-xs font-medium inline-flex items-center gap-1.5 transition-colors whitespace-nowrap cursor-pointer"
                >
                  <Play className="w-3 h-3" />
                  <span>Probar 569M</span>
                </button>

                <button
                  type="button"
                  onClick={() => handleApplyPreset(EXAMPLE_INPUTS_ALT)}
                  className="min-h-[40px] px-3.5 rounded-lg bg-[#14161D] hover:bg-zinc-800 border border-orange-500/30 text-amber-300 text-xs font-medium inline-flex items-center gap-1.5 transition-colors whitespace-nowrap cursor-pointer"
                >
                  <Play className="w-3 h-3" />
                  <span>Probar 5G</span>
                </button>

                <button
                  type="button"
                  onClick={handleResetPositions}
                  className="min-h-[40px] px-3.5 rounded-lg bg-[#14161D] hover:bg-zinc-800 border border-zinc-800 text-zinc-300 text-xs font-medium inline-flex items-center gap-1.5 transition-colors whitespace-nowrap cursor-pointer"
                >
                  <Compass className="w-3.5 h-3.5" />
                  <span>Centrar</span>
                </button>
              </div>

              <div className="pt-3 border-t border-zinc-800/80 space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <label htmlFor="overlay-opacity" className="text-xs font-medium text-zinc-300">
                    Opacidad de la barra
                  </label>
                  <span className="font-mono text-xs tabular-nums text-amber-400">
                    {Math.round(opacity * 100)}%
                  </span>
                </div>
                <input
                  id="overlay-opacity"
                  type="range"
                  min={0.65}
                  max={1}
                  step={0.01}
                  value={opacity}
                  onChange={(e) => setOpacity(Number(e.target.value))}
                  className="opacity-slider w-full"
                />
              </div>
            </div>
          </section>

          {/* Compact unit reference */}
          <aside className="md:col-span-5 rounded-2xl bg-[#0B0C10] border border-orange-500/25 p-5 flex flex-col justify-between gap-3">
            <h2
              className="text-sm font-semibold tracking-tight text-amber-400"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Unidades disponibles
            </h2>
            <div className="divide-y divide-zinc-800/80">
              {UNIT_LABELS.map((item) => (
                <div
                  key={item.unit}
                  className="flex items-center justify-between gap-4 py-2 text-xs sm:text-sm"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <span className="font-mono font-bold text-amber-400 w-5 shrink-0">
                      {item.unit}
                    </span>
                    <span className="text-zinc-300 truncate">{item.label}</span>
                  </div>
                  <span className="font-mono text-xs tabular-nums text-zinc-400 whitespace-nowrap shrink-0">
                    {item.valueText}
                  </span>
                </div>
              ))}
            </div>
          </aside>
        </div>

        <footer className="mt-5 px-1 text-xs text-zinc-500">
          Nota: como aplicación web, la barra flota dentro del navegador. Para superponerla sobre
          otras apps en Android se requiere una app nativa con permiso SYSTEM_ALERT_WINDOW.
        </footer>
      </main>

      {/* Draggable horizontal floating calculator / bubble */}
      <FloatingCalculator
        mode={mode}
        onModeChange={setMode}
        inputs={inputs}
        onInputsChange={(next) => {
          setInputs(next);
          if (errorText) setErrorText(null);
        }}
        resultText={resultText}
        summaryText={summaryText}
        errorText={errorText}
        history={history}
        onLoadEntry={handleLoadEntry}
        onClearHistory={() => setHistory([])}
        onCalculate={() => handleCalculate()}
        onClear={handleClear}
        bubblePos={bubblePos}
        onBubblePosChange={setBubblePos}
        windowPos={windowPos}
        onWindowPosChange={setWindowPos}
        opacity={opacity}
      />
    </div>
  );
}
