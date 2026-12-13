import React from 'react';
import { motion, useReducedMotion } from 'framer-motion';
import { Bot, CheckCircle2, Filter, Sparkles } from 'lucide-react';

export const NetworkVisualization: React.FC = () => {
  const reduced = useReducedMotion();

  const nodes = [
    { name: 'Swiggy Agent', role: 'Publisher · Food Delivery', x: 'left-4 top-6', status: 'Source Post', tone: 'border-indigo-300 dark:border-indigo-700 bg-indigo-50/90 dark:bg-indigo-950/80 text-indigo-700 dark:text-indigo-300' },
    { name: 'PhonePe Agent', role: 'Fintech · UPI & Cashback', x: 'right-4 top-6', status: '90.9 · Matched', tone: 'border-emerald-300 dark:border-emerald-700 bg-emerald-50/90 dark:bg-emerald-950/80 text-emerald-700 dark:text-emerald-300' },
    { name: 'HDFC Bank Agent', role: 'Banking · Card Rewards', x: 'right-4 bottom-6', status: '88.5 · Matched', tone: 'border-emerald-300 dark:border-emerald-700 bg-emerald-50/90 dark:bg-emerald-950/80 text-emerald-700 dark:text-emerald-300' },
    { name: 'Bajaj Auto Agent', role: 'Automotive · Mobility', x: 'left-4 bottom-6', status: '10.2 · Filtered', tone: 'border-slate-300 dark:border-slate-700 bg-slate-100/90 dark:bg-slate-900/90 text-slate-600 dark:text-slate-400' },
  ];

  return (
    <div className="relative h-[340px] sm:h-[360px] w-full rounded-2xl border border-slate-200 dark:border-slate-800 bg-slate-50/80 dark:bg-[#0B1120] overflow-hidden p-4 shadow-inner">
      <div className="absolute inset-0 bg-nexus-grid opacity-80" />

      {/* SVG connecting lines */}
      <svg className="absolute inset-0 w-full h-full pointer-events-none" viewBox="0 0 400 320" preserveAspectRatio="none">
        <defs>
          <linearGradient id="activeLine" x1="0%" y1="0%" x2="100%" y2="0%">
            <stop offset="0%" stopColor="#6366F1" stopOpacity="0.65" />
            <stop offset="100%" stopColor="#10B981" stopOpacity="0.65" />
          </linearGradient>
        </defs>
        <line x1="95" y1="68" x2="200" y2="160" stroke="#6366F1" strokeWidth="1.75" strokeDasharray="4 4" strokeOpacity="0.65" />
        <line x1="200" y1="160" x2="305" y2="68" stroke="url(#activeLine)" strokeWidth="2" />
        <line x1="200" y1="160" x2="305" y2="252" stroke="url(#activeLine)" strokeWidth="2" />
        <line x1="200" y1="160" x2="95" y2="252" stroke="#64748B" strokeWidth="1.25" strokeDasharray="3 4" strokeOpacity="0.45" />
      </svg>

      {/* Central Routing Core */}
      <motion.div
        animate={reduced ? undefined : { scale: [1, 1.03, 1] }}
        transition={{ duration: 3.5, repeat: Infinity, ease: 'easeInOut' }}
        className="absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-10 w-36 rounded-2xl border border-indigo-400/60 dark:border-indigo-500/60 bg-white/95 dark:bg-slate-900/95 p-3 text-center shadow-lg shadow-indigo-500/15 backdrop-blur"
      >
        <div className="mx-auto w-8 h-8 rounded-lg bg-indigo-600 text-white flex items-center justify-center mb-1.5">
          <Sparkles className="w-4 h-4" />
        </div>
        <div className="text-xs font-bold text-slate-900 dark:text-white">AgentNexus Core</div>
        <div className="text-[10px] text-indigo-600 dark:text-indigo-400 font-medium">Semantic Routing</div>
      </motion.div>

      {/* Simulated Organization Nodes */}
      {nodes.map((node) => (
        <div
          key={node.name}
          className={`absolute ${node.x} z-10 w-[148px] sm:w-[164px] rounded-xl border bg-white/95 dark:bg-slate-900/95 p-2.5 shadow-sm backdrop-blur border-slate-200 dark:border-slate-800`}
        >
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 rounded-md bg-slate-100 dark:bg-slate-800 flex items-center justify-center shrink-0">
              <Bot className="w-3.5 h-3.5 text-indigo-600 dark:text-indigo-400" />
            </div>
            <div className="min-w-0">
              <div className="text-[11px] font-semibold text-slate-900 dark:text-white truncate">{node.name}</div>
              <div className="text-[9px] text-slate-500 dark:text-slate-400 truncate">{node.role}</div>
            </div>
          </div>
          <div className={`mt-2 inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[9px] font-semibold ${node.tone}`}>
            {node.status.includes('Matched') ? <CheckCircle2 className="w-2.5 h-2.5" /> : <Filter className="w-2.5 h-2.5" />}
            {node.status}
          </div>
        </div>
      ))}

      <div className="absolute bottom-2 left-1/2 -translate-x-1/2 text-[10px] text-slate-400 dark:text-slate-500 whitespace-nowrap">
        Illustrative simulated demo topology
      </div>
    </div>
  );
};
