import React from 'react';
import { motion, useReducedMotion } from 'framer-motion';

interface ScoreBarProps {
  score: number;
  matched?: boolean;
  height?: 'sm' | 'md';
}

export const ScoreBar: React.FC<ScoreBarProps> = ({ score, matched = true, height = 'md' }) => {
  const reduced = useReducedMotion();
  const clamped = Math.min(100, Math.max(2, score));
  const hClass = height === 'sm' ? 'h-1.5' : 'h-2.5';

  return (
    <div className={`w-full ${hClass} rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden`}>
      <motion.div
        initial={reduced ? { width: `${clamped}%` } : { width: 0 }}
        animate={{ width: `${clamped}%` }}
        transition={{ duration: 0.6, ease: 'easeOut' }}
        className={`h-full rounded-full ${
          matched
            ? 'bg-gradient-to-r from-indigo-500 to-emerald-500'
            : 'bg-slate-400 dark:bg-slate-600'
        }`}
      />
    </div>
  );
};
