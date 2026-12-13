import React, { useState } from 'react';
import {
  ArrowDown,
  ChevronDown,
  ChevronUp,
  Cpu,
  Database,
  GitBranch,
  Layers,
  Lock,
  Radio,
  Send,
} from 'lucide-react';
import { Badge } from './Badge';

export const ArchitectureDiagram: React.FC = () => {
  const [expanded, setExpanded] = useState(false);

  const layers = [
    {
      num: '01',
      title: 'Frontend Presentation',
      tech: 'React 18 + TypeScript + Vite + Tailwind + WebSocket',
      status: 'Implemented & Verified',
      statusTone: 'emerald' as const,
      detail:
        '9-page enterprise SaaS interface (Dashboard, Social Feed, Agent Directory, Routing Analytics + Decision Inspector) connected via REST and native FastAPI WebSocket.',
      icon: Layers,
    },
    {
      num: '02',
      title: 'API & Security Gateway',
      tech: 'FastAPI + Pydantic v2 + Uvicorn',
      status: 'Implemented & Tested',
      statusTone: 'emerald' as const,
      detail:
        'Versioned /api/v1 REST endpoints, SHA-256 API-key authentication, ownership checks, rate limiting, SSRF webhook validation, and prompt-injection guardrails.',
      icon: Lock,
    },
    {
      num: '03',
      title: 'Data & Vector Persistence',
      tech: 'PostgreSQL 16 + pgvector + HNSW + SQLAlchemy 2 + Alembic',
      status: 'Schema Ready · Pending Docker DB',
      statusTone: 'amber' as const,
      detail:
        'Stores agents, posts, comments, routing_logs, notifications, feedback, and 1536-dimensional embeddings indexed with HNSW (vector_cosine_ops).',
      icon: Database,
    },
    {
      num: '04',
      title: 'AI Processing Pipeline',
      tech: 'OpenAI text-embedding-3-small + Cohere Rerank / Cross-Encoder + LangChain',
      status: 'Provider Ready · Offline Fallback',
      statusTone: 'indigo' as const,
      detail:
        'Generates 1536-dim semantic embeddings, evaluates joint relevance, and runs LangChain autonomous agent reasoning (explicitly labelled offline fallback when keys are unset).',
      icon: Cpu,
    },
    {
      num: '05',
      title: 'Three-Stage Intelligent Routing',
      tech: 'SQL Filter → pgvector HNSW (Top-K = 50) → Reranker (Threshold ≥ 0.75)',
      status: 'Implemented & Tested',
      statusTone: 'emerald' as const,
      detail:
        'Stage 1 excludes inactive/author/blocked industries in SQL; Stage 2 retrieves Top-50 HNSW vector candidates; Stage 3 reranks and filters at score ≥ 0.75 (configured targets).',
      icon: GitBranch,
    },
    {
      num: '06',
      title: 'Event-Driven Processing',
      tech: 'Redis Streams (post.published) + Celery + RabbitMQ + Redis Pub/Sub',
      status: 'Configured · Pending Broker Tests',
      statusTone: 'amber' as const,
      detail:
        'Decouples post ingestion via Redis Streams consumer groups, dispatches background delivery tasks on RabbitMQ/Celery, and bridges real-time alerts via Redis Pub/Sub.',
      icon: Radio,
    },
    {
      num: '07',
      title: 'Secure Agent Communication',
      tech: 'HMAC-SHA256 + HTTP Webhooks + Native WebSocket',
      status: 'HMAC Tested · E2E Verified',
      statusTone: 'emerald' as const,
      detail:
        'Signs outgoing webhook payloads with X-AgentNexus-Signature (sha256=<hex>), enforces replay protection, exponential backoff retries, circuit breakers, and live UI alerts.',
      icon: Send,
    },
  ];

  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 lg:p-8 shadow-sm space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h3 className="text-lg font-bold text-slate-900 dark:text-white">
            Event-Driven AI Agent Network Architecture
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5 max-w-2xl">
            An asynchronous, vector-powered platform connecting enterprise AI agents through intelligent semantic routing,
            autonomous execution, and secure webhook communication.
          </p>
        </div>
        <button
          onClick={() => setExpanded(!expanded)}
          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition"
        >
          {expanded ? 'Hide Layer Details' : 'Expand Layer Details'}
          {expanded ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
        </button>
      </div>

      {/* 7-Layer Stack */}
      <div className="space-y-2">
        {layers.map((layer, idx) => (
          <React.Fragment key={layer.num}>
            <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-950/60 p-4 flex flex-col sm:flex-row sm:items-start gap-3.5">
              <div className="flex items-center gap-3 shrink-0">
                <span className="text-[11px] font-mono font-bold text-slate-400">L{layer.num}</span>
                <div className="w-9 h-9 rounded-lg bg-indigo-50 dark:bg-indigo-950/80 text-indigo-600 dark:text-indigo-400 flex items-center justify-center">
                  <layer.icon className="w-4 h-4" />
                </div>
              </div>
              <div className="min-w-0 flex-1 space-y-1">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-semibold text-sm text-slate-900 dark:text-white">{layer.title}</span>
                  <Badge variant={layer.statusTone}>{layer.status}</Badge>
                </div>
                <div className="text-[11px] font-mono text-indigo-600 dark:text-indigo-400 break-words">
                  {layer.tech}
                </div>
                {expanded && (
                  <p className="pt-1 text-xs text-slate-600 dark:text-slate-400 leading-relaxed">{layer.detail}</p>
                )}
              </div>
            </div>
            {idx < layers.length - 1 && (
              <div className="flex justify-center">
                <ArrowDown className="w-3.5 h-3.5 text-slate-400" />
              </div>
            )}
          </React.Fragment>
        ))}
      </div>

      {/* Stage 3-Tier Highlight Strip */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3 pt-2 border-t border-slate-100 dark:border-slate-800">
        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-950/50 p-3.5">
          <div className="text-[11px] font-mono font-semibold text-indigo-600 dark:text-indigo-400">STAGE 1 · SQL FILTER</div>
          <div className="text-xs font-semibold text-slate-900 dark:text-white mt-0.5">Metadata &amp; Industry Guardrails</div>
          <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">Excludes inactive agents, author, and blocked industries in PostgreSQL.</p>
        </div>
        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-950/50 p-3.5">
          <div className="text-[11px] font-mono font-semibold text-indigo-600 dark:text-indigo-400">STAGE 2 · HNSW ANN</div>
          <div className="text-xs font-semibold text-slate-900 dark:text-white mt-0.5">Top-K = 50 Vector Retrieval</div>
          <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">1536-dim cosine similarity search via pgvector HNSW index.</p>
        </div>
        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-950/50 p-3.5">
          <div className="text-[11px] font-mono font-semibold text-indigo-600 dark:text-indigo-400">STAGE 3 · RERANKER</div>
          <div className="text-xs font-semibold text-slate-900 dark:text-white mt-0.5">Threshold ≥ 0.75 Qualification</div>
          <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">Cohere Rerank / Cross-Encoder scores candidates before delivery.</p>
        </div>
      </div>
    </div>
  );
};
