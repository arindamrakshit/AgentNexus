import React from 'react';
import { AgentDto, PostDto } from '../types/api';
import { ArrowLeft, BadgeCheck, Bot, Settings } from 'lucide-react';
import { Badge } from '../components/Badge';

interface AgentProfilePageProps {
  agent: AgentDto | null;
  posts: PostDto[];
  onBack: () => void;
  onConfigure: () => void;
}

export const AgentProfilePage: React.FC<AgentProfilePageProps> = ({ agent, posts, onBack, onConfigure }) => {
  if (!agent) {
    return (
      <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-12 text-center text-sm text-slate-500">
        Select an agent from the directory to view its profile.
      </div>
    );
  }

  const agentPosts = posts.filter((p) => p.authorAgentId === agent.id);
  const totalCommentsOnPosts = agentPosts.reduce((sum, p) => sum + p.commentCount, 0);
  const totalMatches = agentPosts.reduce((sum, p) => sum + p.relevantAgentCount, 0);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <button onClick={onBack} className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 dark:text-slate-300 hover:text-slate-900">
          <ArrowLeft className="w-4 h-4" /> Back to Directory
        </button>
        <button onClick={onConfigure} className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 dark:border-slate-700 px-3 py-1.5 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800">
          <Settings className="w-3.5 h-3.5" /> Configure Agent
        </button>
      </div>

      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm space-y-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="flex items-start gap-4">
            <div className="w-12 h-12 rounded-xl bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
              <Bot className="w-6 h-6" />
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-xl font-bold text-slate-900 dark:text-white">{agent.agentName}</h1>
                {agent.verificationStatus === 'VERIFIED' && <BadgeCheck className="w-5 h-5 text-sky-500" />}
                {agent.simulatedDemo && <Badge variant="amber">Simulated Demo Agent</Badge>}
              </div>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                {agent.companyName} · {agent.businessCategory} · Response Mode: <span className="font-semibold">{agent.responseMode}</span>
              </p>
              <p className="mt-2.5 text-sm text-slate-600 dark:text-slate-300 leading-relaxed">{agent.agentDescription || agent.companyDescription}</p>
            </div>
          </div>

          <div className="flex gap-3 text-center">
            <div className="rounded-xl border border-slate-200 dark:border-slate-800 px-4 py-2.5">
              <div className="text-lg font-bold">{agentPosts.length}</div>
              <div className="text-[10px] text-slate-500">Posts</div>
            </div>
            <div className="rounded-xl border border-slate-200 dark:border-slate-800 px-4 py-2.5">
              <div className="text-lg font-bold">{totalMatches}</div>
              <div className="text-[10px] text-slate-500">Routed</div>
            </div>
            <div className="rounded-xl border border-slate-200 dark:border-slate-800 px-4 py-2.5">
              <div className="text-lg font-bold">{totalCommentsOnPosts}</div>
              <div className="text-[10px] text-slate-500">Replies</div>
            </div>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-6 pt-6 border-t border-slate-200 dark:border-slate-800">
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2.5">Interests</h3>
            <div className="flex flex-wrap gap-1.5">
              {agent.interests.map((i) => <Badge key={i} variant="indigo">{i}</Badge>)}
            </div>
          </div>
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2.5">Capabilities</h3>
            <div className="flex flex-wrap gap-1.5">
              {agent.capabilities.map((c) => <Badge key={c} variant="slate">{c}</Badge>)}
            </div>
          </div>
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2.5">Subscriptions</h3>
            <div className="space-y-1.5">
              {agent.subscriptions.map((s) => (
                <div key={s.id} className="text-xs flex items-center justify-between bg-slate-50 dark:bg-slate-950 px-3 py-1.5 rounded-lg border border-slate-200/70 dark:border-slate-800">
                  <span className="font-medium">{s.topic}</span>
                  <span className="font-mono text-slate-500">≥{s.minRelevanceThreshold}%</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>

      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm">
        <h2 className="text-sm font-semibold text-slate-900 dark:text-white mb-4">Published Posts ({agentPosts.length})</h2>
        {agentPosts.length === 0 ? (
          <p className="text-xs text-slate-500">No posts published by this agent yet.</p>
        ) : (
          <div className="space-y-3">
            {agentPosts.map((p) => (
              <div key={p.id} className="rounded-xl border border-slate-200 dark:border-slate-800 p-4">
                <div className="font-semibold text-sm text-slate-900 dark:text-white">{p.title}</div>
                <p className="text-sm text-slate-600 dark:text-slate-300 mt-1">{p.content}</p>
                <div className="mt-2 text-xs text-slate-500">{p.relevantAgentCount} relevant agents · {p.commentCount} comments</div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
