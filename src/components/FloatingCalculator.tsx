import { useCallback, useEffect, useRef, useState } from 'react';
import {
  BarChart3,
  Calculator,
  Check,
  ChevronRight,
  Clock,
  Copy,
  Eraser,
  Maximize2,
  Minimize2,
  Minus,
  Shield,
  Sparkle,
  Swords,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import type { CalculationEntry, CalculatorInputs } from '../lib/calculator';
import { UnitDropdown } from './UnitDropdown';

export type OverlayMode = 'bubble' | 'open' | 'closed';

interface FloatingCalculatorProps {
  mode: OverlayMode;
  onModeChange: (mode: OverlayMode) => void;
  inputs: CalculatorInputs;
  onInputsChange: (next: CalculatorInputs) => void;
  resultText: string | null;
  summaryText: string | null;
  errorText: string | null;
  history: CalculationEntry[];
  onLoadEntry: (entry: CalculationEntry) => void;
  onClearHistory: () => void;
  onCalculate: () => void;
  onClear: () => void;
  bubblePos: { x: number; y: number };
  onBubblePosChange: (pos: { x: number; y: number }) => void;
  windowPos: { x: number; y: number };
  onWindowPosChange: (pos: { x: number; y: number }) => void;
  opacity: number;
}

const BUBBLE_SIZE = 56;
const EDGE_MARGIN = 10;

function clamp(val: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, val));
}

export function FloatingCalculator({
  mode,
  onModeChange,
  inputs,
  onInputsChange,
  resultText,
  summaryText,
  errorText,
  history,
  onLoadEntry,
  onClearHistory,
  onCalculate,
  onClear,
  bubblePos,
  onBubblePosChange,
  windowPos,
  onWindowPosChange,
  opacity,
}: FloatingCalculatorProps) {
  const [copied, setCopied] = useState(false);
  const [expandedWidth, setExpandedWidth] = useState(false);
  const [historyOpen, setHistoryOpen] = useState(false);
  const windowRef = useRef<HTMLDivElement | null>(null);
  const copyTimerRef = useRef<number | null>(null);

  const dragStateRef = useRef<{
    target: 'bubble' | 'window';
    pointerId: number;
    startX: number;
    startY: number;
    originX: number;
    originY: number;
    moved: boolean;
  } | null>(null);

  const [draggingTarget, setDraggingTarget] = useState<'bubble' | 'window' | null>(null);

  const getClampedBubblePos = useCallback((x: number, y: number) => {
    const maxX = Math.max(EDGE_MARGIN, window.innerWidth - BUBBLE_SIZE - EDGE_MARGIN);
    const maxY = Math.max(EDGE_MARGIN, window.innerHeight - BUBBLE_SIZE - EDGE_MARGIN);
    return {
      x: clamp(x, EDGE_MARGIN, maxX),
      y: clamp(y, EDGE_MARGIN, maxY),
    };
  }, []);

  const getClampedWindowPos = useCallback((x: number, y: number) => {
    const rect = windowRef.current?.getBoundingClientRect();
    const w = rect?.width || Math.min(960, window.innerWidth - EDGE_MARGIN * 2);
    const h = rect?.height || Math.min(260, window.innerHeight - EDGE_MARGIN * 2);
    const maxX = Math.max(EDGE_MARGIN, window.innerWidth - w - EDGE_MARGIN);
    const maxY = Math.max(EDGE_MARGIN, window.innerHeight - h - EDGE_MARGIN);
    return {
      x: clamp(x, EDGE_MARGIN, maxX),
      y: clamp(y, EDGE_MARGIN, maxY),
    };
  }, []);

  useEffect(() => {
    const handleResize = () => {
      const nextBubble = getClampedBubblePos(bubblePos.x, bubblePos.y);
      if (nextBubble.x !== bubblePos.x || nextBubble.y !== bubblePos.y) {
        onBubblePosChange(nextBubble);
      }
      const nextWin = getClampedWindowPos(windowPos.x, windowPos.y);
      if (nextWin.x !== windowPos.x || nextWin.y !== windowPos.y) {
        onWindowPosChange(nextWin);
      }
    };
    window.addEventListener('resize', handleResize);
    return () => window.removeEventListener('resize', handleResize);
  }, [bubblePos, windowPos, getClampedBubblePos, getClampedWindowPos, onBubblePosChange, onWindowPosChange]);

  useEffect(() => {
    if (mode !== 'open') return;
    const frame = window.requestAnimationFrame(() => {
      const clamped = getClampedWindowPos(windowPos.x, windowPos.y);
      if (clamped.x !== windowPos.x || clamped.y !== windowPos.y) {
        onWindowPosChange(clamped);
      }
    });
    return () => window.cancelAnimationFrame(frame);
  }, [mode, expandedWidth, historyOpen, windowPos.x, windowPos.y, getClampedWindowPos, onWindowPosChange]);

  useEffect(() => {
    return () => {
      if (copyTimerRef.current) window.clearTimeout(copyTimerRef.current);
    };
  }, []);

  const handleBubblePointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    e.currentTarget.setPointerCapture(e.pointerId);
    dragStateRef.current = {
      target: 'bubble',
      pointerId: e.pointerId,
      startX: e.clientX,
      startY: e.clientY,
      originX: bubblePos.x,
      originY: bubblePos.y,
      moved: false,
    };
    setDraggingTarget('bubble');
  };

  const handleBubblePointerMove = (e: React.PointerEvent<HTMLButtonElement>) => {
    const state = dragStateRef.current;
    if (!state || state.target !== 'bubble' || state.pointerId !== e.pointerId) return;
    const dx = e.clientX - state.startX;
    const dy = e.clientY - state.startY;
    if (!state.moved && Math.hypot(dx, dy) >= 6) {
      state.moved = true;
    }
    if (state.moved) {
      onBubblePosChange(getClampedBubblePos(state.originX + dx, state.originY + dy));
    }
  };

  const handleBubblePointerUp = (e: React.PointerEvent<HTMLButtonElement>) => {
    const state = dragStateRef.current;
    if (!state || state.target !== 'bubble' || state.pointerId !== e.pointerId) return;
    if (e.currentTarget.hasPointerCapture(e.pointerId)) {
      e.currentTarget.releasePointerCapture(e.pointerId);
    }
    const wasTap = !state.moved;
    dragStateRef.current = null;
    setDraggingTarget(null);
    if (wasTap) {
      onModeChange('open');
    }
  };

  const handleWindowDragStart = (e: React.PointerEvent<HTMLDivElement>) => {
    if ((e.target as HTMLElement).closest('button')) return;
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    e.currentTarget.setPointerCapture(e.pointerId);
    dragStateRef.current = {
      target: 'window',
      pointerId: e.pointerId,
      startX: e.clientX,
      startY: e.clientY,
      originX: windowPos.x,
      originY: windowPos.y,
      moved: false,
    };
    setDraggingTarget('window');
  };

  const handleWindowDragMove = (e: React.PointerEvent<HTMLDivElement>) => {
    const state = dragStateRef.current;
    if (!state || state.target !== 'window' || state.pointerId !== e.pointerId) return;
    const dx = e.clientX - state.startX;
    const dy = e.clientY - state.startY;
    onWindowPosChange(getClampedWindowPos(state.originX + dx, state.originY + dy));
  };

  const handleWindowDragEnd = (e: React.PointerEvent<HTMLDivElement>) => {
    const state = dragStateRef.current;
    if (!state || state.target !== 'window' || state.pointerId !== e.pointerId) return;
    if (e.currentTarget.hasPointerCapture(e.pointerId)) {
      e.currentTarget.releasePointerCapture(e.pointerId);
    }
    dragStateRef.current = null;
    setDraggingTarget(null);
  };

  const handleToggleExpand = () => {
    setExpandedWidth((prev) => {
      const next = !prev;
      if (next) {
        onWindowPosChange({ x: EDGE_MARGIN, y: windowPos.y });
      }
      return next;
    });
  };

  const handleCopy = async () => {
    if (!resultText) return;
    try {
      await navigator.clipboard.writeText(resultText);
      setCopied(true);
      if (copyTimerRef.current) window.clearTimeout(copyTimerRef.current);
      copyTimerRef.current = window.setTimeout(() => setCopied(false), 1600);
    } catch {
      // Ignore if clipboard blocked
    }
  };

  const handleFormSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onCalculate();
  };

  if (mode === 'closed') {
    return null;
  }

  if (mode === 'bubble') {
    return (
      <button
        type="button"
        aria-label="Abrir calculadora de tropas"
        title="Toca para abrir · Arrastra para mover"
        onPointerDown={handleBubblePointerDown}
        onPointerMove={handleBubblePointerMove}
        onPointerUp={handleBubblePointerUp}
        onPointerCancel={handleBubblePointerUp}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onModeChange('open');
          }
        }}
        style={{
          transform: `translate3d(${bubblePos.x}px, ${bubblePos.y}px, 0)`,
          width: BUBBLE_SIZE,
          height: BUBBLE_SIZE,
        }}
        className={`fixed top-0 left-0 z-50 flex items-center justify-center rounded-full bg-[#12100E] border-2 border-amber-500/75 text-[#F6C83A] shadow-[0_12px_32px_rgba(0,0,0,0.9),0_0_18px_rgba(245,158,11,0.22)] touch-none select-none cursor-grab active:cursor-grabbing focus-visible:outline-2 focus-visible:outline-amber-400 focus-visible:outline-offset-2 transition-[border-color,background-color] duration-150 hover:bg-[#1B1612] hover:border-amber-400 ${
          draggingTarget === 'bubble' ? 'scale-105 border-amber-400' : ''
        }`}
      >
        <Calculator className="w-6 h-6" strokeWidth={2.2} />
      </button>
    );
  }

  return (
    <div
      ref={windowRef}
      role="dialog"
      aria-label="Calculadora de Tropas"
      style={{
        transform: `translate3d(${windowPos.x}px, ${windowPos.y}px, 0)`,
        opacity,
      }}
      className={`fixed top-0 left-0 z-50 max-h-[calc(100dvh-20px)] overflow-y-auto rounded-2xl bg-[#0D0D0F] border border-amber-500/30 shadow-[0_24px_64px_rgba(0,0,0,0.92),0_0_28px_rgba(234,118,22,0.14)] backdrop-blur-md ${
        expandedWidth
          ? 'w-[calc(100vw-20px)]'
          : 'w-[min(960px,calc(100vw-20px))]'
      } ${draggingTarget === 'window' ? 'select-none' : ''}`}
    >
      {/* Subtle top-edge warm orange glow hairline (matches photo) */}
      <div className="pointer-events-none absolute inset-x-0 top-0 h-px bg-gradient-to-r from-transparent via-amber-400/75 to-transparent" />
      <div className="pointer-events-none absolute left-1/2 -translate-x-1/2 top-0 w-72 h-14 bg-amber-500/10 blur-2xl rounded-full" />

      {/* Header & centered gray drag handle bar */}
      <div
        onPointerDown={handleWindowDragStart}
        onPointerMove={handleWindowDragMove}
        onPointerUp={handleWindowDragEnd}
        onPointerCancel={handleWindowDragEnd}
        className="relative px-4 pt-2 pb-2.5 border-b border-zinc-800/80 touch-none select-none cursor-grab active:cursor-grabbing"
      >
        {/* Top center tiny gray drag pill */}
        <div className="flex justify-center mb-1.5">
          <div className="w-11 h-1 rounded-full bg-zinc-500/75" aria-hidden="true" />
        </div>

        <div className="flex items-center justify-between gap-3">
          {/* Left: yellow calculator icon box + 2-line title */}
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-9 h-9 rounded-lg bg-gradient-to-b from-[#2A1F14] to-[#17120E] border border-amber-500/40 shadow-[0_0_14px_rgba(245,158,11,0.2)] flex items-center justify-center text-[#F6C235] shrink-0">
              <Calculator className="w-5 h-5" strokeWidth={2.2} />
            </div>
            <div className="min-w-0 leading-tight">
              <h2
                className="text-[17px] font-bold tracking-tight text-white truncate"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Calculadora de Tropas
              </h2>
              <p className="text-xs text-zinc-400 truncate mt-0.5">Potencia y daño</p>
            </div>
          </div>

          {/* Right: minimize to bubble, circular X, and expand ⛶ */}
          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={() => onModeChange('bubble')}
              aria-label="Minimizar a burbuja"
              title="Minimizar a burbuja"
              className="w-8 h-8 rounded-full flex items-center justify-center text-zinc-400 hover:bg-zinc-800 hover:text-amber-300 transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-400"
            >
              <Minus className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={() => onModeChange('closed')}
              aria-label="Cerrar calculadora"
              title="Cerrar"
              className="w-8 h-8 rounded-full bg-zinc-800/80 border border-zinc-700/60 flex items-center justify-center text-zinc-200 hover:bg-zinc-700 hover:text-white transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-400"
            >
              <X className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={handleToggleExpand}
              aria-label={expandedWidth ? 'Contraer ancho' : 'Expandir ancho'}
              title={expandedWidth ? 'Contraer ancho' : 'Expandir ancho'}
              className="w-8 h-8 rounded-lg flex items-center justify-center text-zinc-400 hover:bg-zinc-800 hover:text-zinc-100 transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-400"
            >
              {expandedWidth ? (
                <Minimize2 className="w-4 h-4" />
              ) : (
                <Maximize2 className="w-4 h-4" />
              )}
            </button>
          </div>
        </div>
      </div>

      {/* Main 2-row body */}
      <form onSubmit={handleFormSubmit} className="relative">
        {/* FILA 1: 4 fields + golden-orange Calcular button */}
        <div className="px-4 py-3.5 border-b border-zinc-800/80">
          <div className="grid grid-cols-2 sm:grid-cols-[1.18fr_0.96fr_0.96fr_1.15fr_auto] gap-3 items-end">
            {/* 1. Tropas */}
            <div className="space-y-1.5 min-w-0">
              <label
                htmlFor="calc-tropas"
                className="flex items-center gap-1.5 text-[13px] font-medium text-zinc-200 whitespace-nowrap"
              >
                <Users className="w-4 h-4 text-[#F59E0B] shrink-0" strokeWidth={2.2} />
                <span>Tropas</span>
              </label>
              <div className="flex h-12 items-center rounded-xl bg-[#0F0F12] border border-zinc-700/80 focus-within:border-orange-500/85 focus-within:shadow-[0_0_16px_rgba(249,115,22,0.28)] transition-all overflow-hidden">
                <input
                  id="calc-tropas"
                  type="text"
                  inputMode="decimal"
                  autoComplete="off"
                  value={inputs.tropas}
                  onChange={(e) => onInputsChange({ ...inputs, tropas: e.target.value })}
                  placeholder="569"
                  className="w-full min-w-0 bg-transparent px-3.5 font-sans text-xl font-bold tabular-nums text-white placeholder:text-zinc-600 focus:outline-none"
                />
                <UnitDropdown
                  value={inputs.tropasUnit}
                  onChange={(tropasUnit) => onInputsChange({ ...inputs, tropasUnit })}
                  ariaLabel="Unidad de Tropas"
                />
              </div>
            </div>

            {/* 2. Delantero % */}
            <div className="space-y-1.5 min-w-0">
              <label
                htmlFor="calc-delantero"
                className="flex items-center gap-1.5 text-[13px] font-medium text-zinc-200 whitespace-nowrap"
              >
                <Swords className="w-4 h-4 text-[#F59E0B] shrink-0" strokeWidth={2.2} />
                <span>Delantero %</span>
              </label>
              <div className="flex h-12 items-center rounded-xl bg-[#0F0F12] border border-zinc-700/80 focus-within:border-orange-500/85 focus-within:shadow-[0_0_16px_rgba(249,115,22,0.28)] transition-all overflow-hidden">
                <input
                  id="calc-delantero"
                  type="text"
                  inputMode="decimal"
                  autoComplete="off"
                  value={inputs.delantero}
                  onChange={(e) => onInputsChange({ ...inputs, delantero: e.target.value })}
                  placeholder="225"
                  className="w-full min-w-0 bg-transparent px-3.5 font-sans text-xl font-bold tabular-nums text-white placeholder:text-zinc-600 focus:outline-none"
                />
                <span className="pr-3.5 font-sans text-lg font-medium text-zinc-400 shrink-0">
                  %
                </span>
              </div>
            </div>

            {/* 3. Defensa % */}
            <div className="space-y-1.5 min-w-0">
              <label
                htmlFor="calc-defensa"
                className="flex items-center gap-1.5 text-[13px] font-medium text-zinc-200 whitespace-nowrap"
              >
                <Shield className="w-4 h-4 text-[#F59E0B] shrink-0" strokeWidth={2.2} />
                <span>Defensa %</span>
              </label>
              <div className="flex h-12 items-center rounded-xl bg-[#0F0F12] border border-zinc-700/80 focus-within:border-orange-500/85 focus-within:shadow-[0_0_16px_rgba(249,115,22,0.28)] transition-all overflow-hidden">
                <input
                  id="calc-defensa"
                  type="text"
                  inputMode="decimal"
                  autoComplete="off"
                  value={inputs.defensa}
                  onChange={(e) => onInputsChange({ ...inputs, defensa: e.target.value })}
                  placeholder="238"
                  className="w-full min-w-0 bg-transparent px-3.5 font-sans text-xl font-bold tabular-nums text-white placeholder:text-zinc-600 focus:outline-none"
                />
                <span className="pr-3.5 font-sans text-lg font-medium text-zinc-400 shrink-0">
                  %
                </span>
              </div>
            </div>

            {/* 4. Extra */}
            <div className="space-y-1.5 min-w-0">
              <label
                htmlFor="calc-extra"
                className="flex items-center gap-1.5 text-[13px] font-medium text-zinc-200 whitespace-nowrap"
              >
                <Sparkle className="w-4 h-4 text-[#F59E0B] fill-[#F59E0B]/40 shrink-0" strokeWidth={2} />
                <span>Extra</span>
              </label>
              <div className="flex h-12 items-center rounded-xl bg-[#0F0F12] border border-zinc-700/80 focus-within:border-orange-500/85 focus-within:shadow-[0_0_16px_rgba(249,115,22,0.28)] transition-all overflow-hidden">
                <input
                  id="calc-extra"
                  type="text"
                  inputMode="decimal"
                  autoComplete="off"
                  value={inputs.extra}
                  onChange={(e) => onInputsChange({ ...inputs, extra: e.target.value })}
                  placeholder="50"
                  className="w-full min-w-0 bg-transparent px-3.5 font-sans text-xl font-bold tabular-nums text-white placeholder:text-zinc-600 focus:outline-none"
                />
                <UnitDropdown
                  value={inputs.extraUnit}
                  onChange={(extraUnit) => onInputsChange({ ...inputs, extraUnit })}
                  ariaLabel="Unidad de Extra"
                />
              </div>
            </div>

            {/* 5. Botón Calcular (yellow-orange gradient, black bold text, same height as inputs) */}
            <button
              type="submit"
              className="col-span-2 sm:col-span-1 h-12 px-6 rounded-xl bg-gradient-to-b from-[#FFD447] via-[#FFB627] to-[#F5930A] hover:from-[#FFDD66] hover:to-[#FF9E1A] active:scale-[0.98] border border-amber-200/70 shadow-[0_0_24px_rgba(245,158,11,0.34)] text-zinc-950 font-bold text-[15px] inline-flex items-center justify-center gap-2 transition-all whitespace-nowrap shrink-0 cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-200"
            >
              <Calculator className="w-[18px] h-[18px] shrink-0" strokeWidth={2.3} />
              <span>Calcular</span>
            </button>
          </div>

          {errorText && (
            <p
              role="alert"
              className="mt-2.5 rounded-lg bg-red-950/55 border border-red-800/70 px-3 py-1.5 text-xs text-red-200"
            >
              {errorText}
            </p>
          )}
        </div>

        {/* FILA 2: Resultado left + 3 buttons right */}
        <div className="px-4 py-3 flex flex-wrap items-center justify-between gap-4">
          {/* Left: label + large golden yellow result + small gray summary */}
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 text-xs font-medium text-zinc-300">
              <BarChart3 className="w-3.5 h-3.5 text-[#F5B935] shrink-0" strokeWidth={2.3} />
              <span>Resultado</span>
            </div>
            <div
              data-testid="calc-result"
              className={`font-sans text-[36px] sm:text-[42px] font-extrabold tracking-tight tabular-nums leading-[1.05] mt-1 ${
                resultText ? 'text-[#F6C83A]' : 'text-zinc-600'
              }`}
              style={{ fontFamily: 'var(--font-display)' }}
            >
              {resultText ?? '—'}
            </div>
            <p className="text-xs text-zinc-400 tabular-nums mt-1 truncate">
              {summaryText ?? 'Ingresa datos y pulsa Calcular'}
            </p>
          </div>

          {/* Right: [Copiar] (gray border, white text) [Limpiar] (reddish border, light pink text) [Historial >] (yellow text only, no background) */}
          <div className="flex items-center gap-2.5 shrink-0 flex-wrap">
            <button
              type="button"
              onClick={handleCopy}
              disabled={!resultText}
              className="h-11 px-4 rounded-xl bg-[#121215] hover:bg-zinc-800 disabled:opacity-45 disabled:hover:bg-[#121215] border border-zinc-600/80 text-white text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap cursor-pointer disabled:cursor-not-allowed focus-visible:outline-2 focus-visible:outline-amber-400"
            >
              {copied ? (
                <>
                  <Check className="w-4 h-4 text-[#F6C83A] shrink-0" />
                  <span>Copiado</span>
                </>
              ) : (
                <>
                  <Copy className="w-4 h-4 shrink-0" />
                  <span>Copiar</span>
                </>
              )}
            </button>

            <button
              type="button"
              onClick={onClear}
              className="h-11 px-4 rounded-xl bg-[#1A1010] hover:bg-[#251515] border border-[#8C463B]/75 text-[#F0B4A6] text-sm font-medium inline-flex items-center gap-2 transition-colors whitespace-nowrap cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-400"
            >
              <Eraser className="w-4 h-4 text-[#E39A8B] shrink-0" />
              <span>Limpiar</span>
            </button>

            <button
              type="button"
              onClick={() => setHistoryOpen((prev) => !prev)}
              aria-expanded={historyOpen}
              className="h-11 px-2 text-[#E8C05A] hover:text-[#FFD666] text-sm font-medium inline-flex items-center gap-1.5 transition-colors whitespace-nowrap cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-400 rounded-lg"
            >
              <Clock className="w-4 h-4 shrink-0" />
              <span>Historial</span>
              <ChevronRight
                className={`w-4 h-4 shrink-0 transition-transform duration-150 ${
                  historyOpen ? 'rotate-90' : ''
                }`}
              />
            </button>
          </div>
        </div>

        {/* Inline expandable history drawer directly below Row 2 */}
        {historyOpen && (
          <div className="mx-4 mb-3.5 rounded-xl bg-[#111114] border border-zinc-800 overflow-hidden">
            <div className="flex items-center justify-between gap-2 px-3.5 py-2 border-b border-zinc-800/80">
              <span className="text-xs font-medium text-zinc-300">
                Cálculos recientes ({history.length})
              </span>
              {history.length > 0 && (
                <button
                  type="button"
                  onClick={onClearHistory}
                  className="text-xs font-medium text-zinc-400 hover:text-amber-300 inline-flex items-center gap-1 px-2 py-1 rounded hover:bg-zinc-800 transition-colors cursor-pointer"
                >
                  <Trash2 className="w-3 h-3" />
                  <span>Borrar</span>
                </button>
              )}
            </div>

            {history.length === 0 ? (
              <p className="px-3.5 py-3 text-xs text-zinc-500 text-center">
                Aún no hay cálculos guardados.
              </p>
            ) : (
              <div className="max-h-40 overflow-y-auto divide-y divide-zinc-800/70">
                {history.map((entry) => (
                  <button
                    key={entry.id}
                    type="button"
                    onClick={() => onLoadEntry(entry)}
                    className="w-full px-3.5 py-2 flex items-center justify-between gap-3 text-left hover:bg-[#19191E] transition-colors cursor-pointer"
                  >
                    <span className="text-xs text-zinc-300 tabular-nums truncate">
                      {entry.tropasDisplay} tropas · {entry.delantero} Del. · {entry.defensa} Def.
                      {entry.extraDisplay !== '0' ? ` · +${entry.extraDisplay}` : ''}
                    </span>
                    <span className="font-mono text-sm font-bold tabular-nums text-[#F6C83A] whitespace-nowrap shrink-0">
                      {entry.resultText}
                    </span>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}
      </form>
    </div>
  );
}
