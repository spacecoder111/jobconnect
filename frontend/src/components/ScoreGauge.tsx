import React from 'react';
import { getScoreColor } from '../utils/format';

interface Props {
  score: number;
  size?: number;
  label?: string;
}

export const ScoreGauge: React.FC<Props> = ({ score, size = 128, label }) => {
  const safeScore = Math.max(0, Math.min(100, Math.round(score)));
  const strokeWidth = Math.max(8, size * 0.085);
  const radius = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference - (safeScore / 100) * circumference;
  const palette = getScoreColor(safeScore);

  return (
    <div className="flex flex-col items-center">
      <div className="relative" style={{ width: size, height: size }}>
        <svg className="-rotate-90" width={size} height={size}>
          <circle
            cx={size / 2}
            cy={size / 2}
            r={radius}
            stroke="#e2e8f0"
            strokeWidth={strokeWidth}
            fill="transparent"
          />
          <circle
            cx={size / 2}
            cy={size / 2}
            r={radius}
            stroke={palette.stroke}
            strokeWidth={strokeWidth}
            strokeLinecap="round"
            strokeDasharray={circumference}
            strokeDashoffset={offset}
            fill="transparent"
            className="transition-all duration-700 ease-out"
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <span className="text-2xl font-extrabold tabular-nums text-slate-900" style={{ fontSize: size * 0.24 }}>
            {safeScore}
          </span>
          <span className="text-[10px] font-semibold uppercase tracking-wide text-slate-500">/ 100</span>
        </div>
      </div>
      <span className={`mt-2 rounded-full border px-2.5 py-0.5 text-xs font-bold ${palette.bg} ${palette.text} ${palette.border}`}>
        {label || palette.label}
      </span>
    </div>
  );
};
