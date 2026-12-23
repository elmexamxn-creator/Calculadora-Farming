import { ChevronDown } from 'lucide-react';
import { UNITS, type UnitKey } from '../lib/calculator';

interface UnitDropdownProps {
  value: UnitKey;
  onChange: (unit: UnitKey) => void;
  ariaLabel: string;
}

export function UnitDropdown({ value, onChange, ariaLabel }: UnitDropdownProps) {
  return (
    <div className="relative flex items-center shrink-0 mr-1.5 my-1.5">
      <select
        aria-label={ariaLabel}
        value={value}
        onChange={(e) => onChange(e.target.value as UnitKey)}
        className="h-9 min-w-[52px] appearance-none rounded-lg bg-gradient-to-b from-[#2B2016] to-[#1A140F] border border-amber-500/30 pl-3 pr-7 font-sans text-sm font-bold text-[#F5B935] hover:border-amber-400/55 hover:text-[#FFD166] focus:outline-none focus:border-amber-400 cursor-pointer transition-colors"
      >
        {UNITS.map((unit) => (
          <option key={unit} value={unit} className="bg-[#121110] text-zinc-100">
            {unit}
          </option>
        ))}
      </select>
      <ChevronDown
        className="pointer-events-none absolute right-2 w-3.5 h-3.5 text-zinc-300"
        strokeWidth={2.2}
      />
    </div>
  );
}
