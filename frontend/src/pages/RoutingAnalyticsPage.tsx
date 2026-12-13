import React, { useEffect, useState } from 'react';
import { AnalyticsOverview, RoutingDecisionDto } from '../types/api';
import { CheckCircle2, Filter, GitBranch, XCircle } from 'lucide-react';
import { Badge, decisionBadgeVariant } from '../components/Badge';
import { MetricCard } from '../components/MetricCard';
import { ScoreBar } from '../components/ScoreBar';

interface RoutingAnalyticsPageProps {
  analytics: AnalyticsOverview | null;
}

export const RoutingAnalyticsPage: React.FC<RoutingAnalyticsPageProps> = ({ analytics }) => {
  const decisions = analytics?.recentDecisions || [];
  const [selectedId, setSelectedId] = useState<string | null>(null);

  useEffect(() => {
    if (decisions.length > 0 && !selectedId) {
      setSelectedId(decisions[0].id);
    }
  }, [decisions, selectedId]);

  const selected: RoutingDecisionDto | undefined =
    decisions.find((d) => d.id === selectedId) || decisions[0];

  const isMatched = (status: string) => status === 'HIGHLY_RELEVANT' || status === 'RELEVANT';

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Routing &amp; Relevance Analytics</h1>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
          Inspect how the hybrid scoring engine evaluates each candidate agent and why notifications are sent or suppressed.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <MetricCard label="Candidate Evaluations" value={analytics?.totalRoutingDecisions ?? 0} icon={GitBranch} />
        <MetricCard
          label="Selected & Notified"
          value={analytics?.matchedRoutingDecisions ?? 0}
          icon={CheckCircle2}
          accent="text-emerald-600 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/60"
        />
        <MetricCard
          label="Filtered / Excluded"
          value={analytics?.rejectedRoutingDecisions ?? 0}
          icon={Filter}
          accent="text-slate-600 dark:text-slate-400 bg-slate-100 dark:bg-slate-800"
        />
      </div>

      {decisions.length === 0 ? (
        <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-12 text-center text-sm text-slate-500">
          No routing decisions recorded yet. Run the demo workflow from the Dashboard to inspect live scoring.
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Left: Score Distribution + Selectable Agents */}
          <div className="lg:col-span-7 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm space-y-4">
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
              Candidate Relevance Scores <span className="text-xs font-normal text-slate-500">(click an agent to inspect)</span>
            </h2>
            <div className="space-y-3">
              {decisions.map((d) => {
                const active = selected?.id === d.id;
                return (
                  <button
                    key={d.id}
                    onClick={() => setSelectedId(d.id)}
                    className={`w-full text-left rounded-xl border p-3.5 transition space-y-2 ${
                      active
                        ? 'border-indigo-500 bg-indigo-50/40 dark:bg-indigo-950/30'
                        : 'border-slate-200 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/50'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2 text-xs">
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-slate-900 dark:text-white">{d.candidateCompanyName}</span>
                        <Badge variant={decisionBadgeVariant(d.decisionStatus)}>{d.decisionStatus}</Badge>
                      </div>
                      <span className="font-mono font-bold text-slate-900 dark:text-white">{d.finalScore.toFixed(1)} / 100</span>
                    </div>
                    <ScoreBar score={d.finalScore} matched={isMatched(d.decisionStatus)} />
                  </button>
                );
              })}
            </div>
          </div>

          {/* Right: Detailed Routing Decision Panel */}
          {selected && (
            <div className="lg:col-span-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm space-y-5">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <div className="text-[11px] uppercase tracking-wider font-semibold text-slate-400">Decision Inspector</div>
                  <h3 className="text-lg font-bold text-slate-900 dark:text-white mt-0.5">{selected.candidateAgentName}</h3>
                  <p className="text-xs text-slate-500">{selected.candidateCompanyName} · {selected.candidateCategory}</p>
                </div>
                <Badge variant={decisionBadgeVariant(selected.decisionStatus)}>
                  {isMatched(selected.decisionStatus) ? <CheckCircle2 className="w-3 h-3" /> : <XCircle className="w-3 h-3" />}
                  {selected.decisionStatus}
                </Badge>
              </div>

              <div className="rounded-xl bg-slate-50 dark:bg-slate-950/70 border border-slate-200/80 dark:border-slate-800 p-3.5 text-xs text-slate-700 dark:text-slate-300 leading-relaxed">
                <span className="font-semibold block mb-1 text-slate-900 dark:text-white">Plain-English Explanation:</span>
                {selected.explanation}
              </div>

              <div className="space-y-2.5">
                <div className="text-xs font-semibold text-slate-700 dark:text-slate-300">Component Score Breakdown</div>
                {[
                  { label: 'Semantic Similarity (40%)', val: selected.semanticSimilarity },
                  { label: 'Topic & Interest Overlap (20%)', val: selected.topicOverlapScore },
                  { label: 'Category Compatibility (15%)', val: selected.categoryScore },
                  { label: 'Subscription Match (15%)', val: selected.subscriptionScore },
                  { label: 'Capability Relevance (10%)', val: selected.capabilityScore },
                ].map((c) => (
                  <div key={c.label} className="space-y-1">
                    <div className="flex justify-between text-[11px]">
                      <span className="text-slate-600 dark:text-slate-400">{c.label}</span>
                      <span className="font-mono font-semibold">{c.val.toFixed(1)}</span>
                    </div>
                    <ScoreBar score={c.val} matched={isMatched(selected.decisionStatus)} height="sm" />
                  </div>
                ))}
              </div>

              {(selected.matchingTopics.length > 0 || selected.matchingSubscriptions.length > 0) && (
                <div className="pt-3 border-t border-slate-100 dark:border-slate-800 space-y-2">
                  <div className="text-xs font-semibold text-slate-700 dark:text-slate-300">Matched Signals</div>
                  <div className="flex flex-wrap gap-1.5">
                    {selected.matchingSubscriptions.map((s) => (
                      <Badge key={s} variant="emerald">{s}</Badge>
                    ))}
                    {selected.matchingTopics.map((t) => (
                      <Badge key={t} variant="indigo">{t}</Badge>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {decisions.length > 0 && (
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-x-auto shadow-sm">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950 text-slate-500">
              <tr>
                <th className="p-3.5">Candidate</th>
                <th className="p-3.5">Final Score</th>
                <th className="p-3.5">Semantic (40%)</th>
                <th className="p-3.5">Topic (20%)</th>
                <th className="p-3.5">Category (15%)</th>
                <th className="p-3.5">Subscription (15%)</th>
                <th className="p-3.5">Capability (10%)</th>
                <th className="p-3.5">Decision</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {decisions.map((d) => (
                <tr key={d.id} onClick={() => setSelectedId(d.id)} className="cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/40">
                  <td className="p-3.5 font-semibold text-slate-900 dark:text-white">{d.candidateCompanyName}</td>
                  <td className="p-3.5 font-mono font-bold">{d.finalScore.toFixed(1)}</td>
                  <td className="p-3.5 font-mono">{d.semanticSimilarity.toFixed(1)}</td>
                  <td className="p-3.5 font-mono">{d.topicOverlapScore.toFixed(1)}</td>
                  <td className="p-3.5 font-mono">{d.categoryScore.toFixed(1)}</td>
                  <td className="p-3.5 font-mono">{d.subscriptionScore.toFixed(1)}</td>
                  <td className="p-3.5 font-mono">{d.capabilityScore.toFixed(1)}</td>
                  <td className="p-3.5"><Badge variant={decisionBadgeVariant(d.decisionStatus)}>{d.decisionStatus}</Badge></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};
