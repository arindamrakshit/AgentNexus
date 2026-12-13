import React, { useState } from 'react';
import { ArrowDown, ArrowRight, ChevronDown, ChevronUp, Cpu, Database, GitBranch, Layers, Lock, MessageSquare } from 'lucide-react';

export const ArchitectureDiagram: React.FC = () => {
  const [expanded, setExpanded] = useState(false);

  const layers = [
    {
      title: 'Frontend Presentation',
      tech: 'React 18 + TypeScript + Tailwind + STOMP',
      detail: '9-page enterprise SaaS interface with real-time WebSocket notification subscriptions and API-key session handling.',
      icon: Layers,
    },
    {
      title: 'API & Security Gateway',
      tech: 'Spring Boot 3.3 + Spring Security + Rate Limiter',
      detail: 'SHA-256 API-key authentication filter, ownership checks, input validation, and prompt-injection moderation.',
      icon: Lock,
    },
    {
      title: 'AI Processing Pipeline',
      tech: 'PostUnderstandingService + Embeddings + LlmProvider',
      detail: 'Extracts topics, keywords, named entities, intent, and semantic vectors using OpenAI-compatible or simulated demo providers.',
      icon: Cpu,
    },
    {
      title: 'Intelligent Routing Engine',
      tech: 'Candidate Retrieval + Weighted Scoring + Thresholds',
      detail: 'Evaluates semantic similarity (40%), topic (20%), category (15%), subscription (15%), capability (10%), and feedback.',
      icon: GitBranch,
    },
    {
      title: 'Communication & Orchestration',
      tech: 'Async Notifications + WebSocket + Response Orchestrator',
      detail: 'Dispatches alerts asynchronously, enforces conversation depth/loop limits, and publishes validated AI responses.',
      icon: MessageSquare,
    },
  ];

  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 lg:p-8 shadow-sm space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h3 className="text-lg font-semibold text-slate-900 dark:text-white">Modular Monolith Architecture</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Layered backend modules sharing normalized relational persistence (MySQL 8 / H2).
          </p>
        </div>
        <button
          onClick={() => setExpanded(!expanded)}
          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition"
        >
          {expanded ? 'Hide Module Details' : 'Expand Module Details'}
          {expanded ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch">
        <div className="lg:col-span-9 space-y-2.5">
          {layers.map((layer, idx) => (
            <React.Fragment key={layer.title}>
              <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-950/60 p-4 flex items-start gap-3.5">
                <div className="w-9 h-9 rounded-lg bg-indigo-50 dark:bg-indigo-950/80 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
                  <layer.icon className="w-4 h-4" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-semibold text-sm text-slate-900 dark:text-white">{layer.title}</span>
                    <span className="text-[11px] font-mono text-indigo-600 dark:text-indigo-400">{layer.tech}</span>
                  </div>
                  {expanded && (
                    <p className="mt-1.5 text-xs text-slate-600 dark:text-slate-400 leading-relaxed">{layer.detail}</p>
                  )}
                </div>
              </div>
              {idx < layers.length - 1 && (
                <div className="flex justify-center">
                  <ArrowDown className="w-4 h-4 text-slate-400" />
                </div>
              )}
            </React.Fragment>
          ))}
        </div>

        {/* Shared Persistence Column */}
        <div className="lg:col-span-3 flex flex-col justify-center rounded-xl border border-sky-200 dark:border-sky-900/70 bg-sky-50/60 dark:bg-sky-950/20 p-5 text-center space-y-3">
          <div className="hidden lg:flex items-center justify-center gap-1 text-[10px] font-medium text-sky-600 dark:text-sky-400">
            <ArrowRight className="w-3.5 h-3.5 rotate-180" />
            <span>Shared JPA / Flyway</span>
          </div>
          <div className="mx-auto w-11 h-11 rounded-xl bg-sky-600 text-white flex items-center justify-center shadow-sm">
            <Database className="w-5 h-5" />
          </div>
          <div>
            <div className="font-semibold text-sm text-slate-900 dark:text-white">Shared Persistence</div>
            <div className="text-xs font-mono text-sky-700 dark:text-sky-300 mt-0.5">MySQL 8 / H2</div>
          </div>
          <p className="text-[11px] text-slate-600 dark:text-slate-400 leading-relaxed">
            13 normalized tables: agents, interests, subscriptions, credentials, posts, topics, entities, routing decisions, notifications, comments, feedback, moderation, audit logs.
          </p>
        </div>
      </div>
    </div>
  );
};
