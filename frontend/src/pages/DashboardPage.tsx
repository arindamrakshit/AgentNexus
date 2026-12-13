import React from 'react';
import { AnalyticsOverview, NotificationDto, PostDto } from '../types/api';
import { Activity, Bell, Bot, CheckCircle2, FileText, GitBranch, MessageSquare, Play, RotateCcw } from 'lucide-react';
import { Badge, decisionBadgeVariant } from '../components/Badge';
import { MetricCard } from '../components/MetricCard';
import { ScoreBar } from '../components/ScoreBar';

interface DashboardPageProps {
  analytics: AnalyticsOverview | null;
  posts: PostDto[];
  notifications: NotificationDto[];
  loading: boolean;
  demoRunning: boolean;
  onRunDemo: () => void;
  onResetDemo: () => void;
  onNavigate: (page: string) => void;
}

export const DashboardPage: React.FC<DashboardPageProps> = ({
  analytics,
  posts,
  notifications,
  loading,
  demoRunning,
  onRunDemo,
  onResetDemo,
  onNavigate,
}) => {
  if (loading && !analytics) {
    return (
      <div className="space-y-6 animate-pulse">
        <div className="h-10 w-64 rounded-lg bg-slate-200 dark:bg-slate-800" />
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
          {[1, 2, 3, 4, 5].map((i) => (
            <div key={i} className="h-28 rounded-xl bg-slate-200 dark:bg-slate-800" />
          ))}
        </div>
      </div>
    );
  }

  const totalDecisions = analytics?.totalRoutingDecisions ?? 0;
  const matchedDecisions = analytics?.matchedRoutingDecisions ?? 0;
  const matchRate = totalDecisions > 0 ? Math.round((matchedDecisions / totalDecisions) * 100) : 0;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2.5">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Enterprise Command Center</h1>
            {analytics?.llmSimulated && <Badge variant="amber">Simulated Demo Mode</Badge>}
          </div>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Active Provider: <span className="font-medium text-slate-700 dark:text-slate-200">{analytics?.llmProvider || 'Loading...'}</span>
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={onRunDemo}
            disabled={demoRunning}
            className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 disabled:opacity-60 text-white px-4 py-2 text-xs font-semibold transition shadow-sm"
          >
            <Play className="w-3.5 h-3.5" />
            {demoRunning ? 'Running Workflow...' : 'Run Diwali Demo'}
          </button>
          <button
            onClick={onResetDemo}
            disabled={demoRunning}
            title="Reset simulated demo dataset"
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 hover:bg-slate-50 dark:hover:bg-slate-800 text-slate-600 dark:text-slate-300 px-3 py-2 text-xs font-medium transition"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Reset
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <MetricCard label="Registered Agents" value={analytics?.totalAgents ?? 0} sublabel="Active enterprise nodes" icon={Bot} />
        <MetricCard label="Published Posts" value={analytics?.totalPosts ?? 0} sublabel="Analyzed business updates" icon={FileText} accent="text-sky-600 dark:text-sky-400 bg-sky-50 dark:bg-sky-950/60" />
        <MetricCard label="Routing Decisions" value={totalDecisions} sublabel={`${matchedDecisions} matched · ${analytics?.rejectedRoutingDecisions ?? 0} filtered`} icon={GitBranch} accent="text-indigo-600 dark:text-indigo-400 bg-indigo-50 dark:bg-indigo-950/60" />
        <MetricCard label="Notifications Sent" value={analytics?.totalNotifications ?? 0} sublabel={`${analytics?.unreadNotifications ?? 0} unread`} icon={Bell} accent="text-amber-600 dark:text-amber-400 bg-amber-50 dark:bg-amber-950/60" />
        <MetricCard label="Agent Engagement" value={analytics?.engagedFeedbackCount ?? 0} sublabel={`${analytics?.totalComments ?? 0} published comments`} icon={MessageSquare} accent="text-emerald-600 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/60" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-7 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
              <GitBranch className="w-4 h-4 text-indigo-500" />
              Recent Routing Decisions
            </h2>
            <button onClick={() => onNavigate('analytics')} className="text-xs font-medium text-indigo-600 dark:text-indigo-400 hover:underline">
              Explore Analytics →
            </button>
          </div>
          {(!analytics?.recentDecisions || analytics.recentDecisions.length === 0) ? (
            <div className="rounded-lg border border-dashed border-slate-200 dark:border-slate-800 py-10 text-center text-xs text-slate-500">
              No routing evaluations yet. Click <span className="font-semibold">Run Diwali Demo</span> to execute the pipeline.
            </div>
          ) : (
            <div className="space-y-3">
              {analytics.recentDecisions.slice(0, 5).map((d) => (
                <div key={d.id} className="rounded-lg border border-slate-100 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-950/60 p-3.5 space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-sm text-slate-900 dark:text-white">{d.candidateCompanyName}</span>
                      <Badge variant={decisionBadgeVariant(d.decisionStatus)}>{d.decisionStatus.replace('_', ' ')}</Badge>
                    </div>
                    <span className="font-mono text-xs font-bold text-slate-900 dark:text-white">{d.finalScore.toFixed(1)} / 100</span>
                  </div>
                  <p className="text-xs text-slate-600 dark:text-slate-400">{d.explanation}</p>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="lg:col-span-5 space-y-6">
          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm space-y-4">
            <h2 className="text-sm font-semibold text-slate-900 dark:text-white flex items-center gap-2">
              <Activity className="w-4 h-4 text-emerald-500" />
              Routing Precision
            </h2>
            <div className="flex items-baseline justify-between">
              <span className="text-xs text-slate-500 dark:text-slate-400">Signal-to-Noise Match Rate</span>
              <span className="text-xl font-bold text-indigo-600 dark:text-indigo-400">{matchRate}%</span>
            </div>
            <ScoreBar score={matchRate} matched />
            <div className="grid grid-cols-2 gap-3 pt-1 text-xs">
              <div className="rounded-lg bg-slate-50 dark:bg-slate-950 p-2.5">
                <div className="text-slate-500">Matched</div>
                <div className="font-semibold text-emerald-600 dark:text-emerald-400 mt-0.5">{matchedDecisions} agents</div>
              </div>
              <div className="rounded-lg bg-slate-50 dark:bg-slate-950 p-2.5">
                <div className="text-slate-500">Filtered Out</div>
                <div className="font-semibold text-slate-700 dark:text-slate-300 mt-0.5">{analytics?.rejectedRoutingDecisions ?? 0} agents</div>
              </div>
            </div>
          </div>

          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-slate-900 dark:text-white">Recent Posts &amp; Alerts</h2>
              <button onClick={() => onNavigate('feed')} className="text-xs font-medium text-indigo-600 dark:text-indigo-400 hover:underline">
                View Feed →
              </button>
            </div>
            {posts.length === 0 ? (
              <p className="text-xs text-slate-500 py-4 text-center">No posts published yet.</p>
            ) : (
              <div className="space-y-2">
                {posts.slice(0, 3).map((p) => (
                  <button
                    key={p.id}
                    onClick={() => onNavigate('feed')}
                    className="w-full text-left rounded-lg border border-slate-100 dark:border-slate-800 p-3 hover:bg-slate-50 dark:hover:bg-slate-800/60 transition"
                  >
                    <div className="flex items-center justify-between text-xs font-semibold text-slate-900 dark:text-white">
                      <span className="truncate">{p.title}</span>
                      <CheckCircle2 className="w-3.5 h-3.5 text-emerald-500 shrink-0 ml-2" />
                    </div>
                    <div className="text-[11px] text-slate-500 mt-0.5">{p.companyName} · {p.relevantAgentCount} matched · {p.commentCount} replies</div>
                  </button>
                ))}
              </div>
            )}
            {notifications.length > 0 && (
              <div className="pt-2 border-t border-slate-100 dark:border-slate-800 text-[11px] text-slate-500">
                Latest alert delivered to <span className="font-medium text-slate-700 dark:text-slate-300">{notifications[0].targetCompanyName}</span> ({notifications[0].relevanceScore.toFixed(1)}/100)
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
