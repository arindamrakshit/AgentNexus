import React, { useEffect, useState } from 'react';
import { AgentDto, ResponseMode } from '../types/api';
import { api } from '../services/api';
import { Plus, Save, Trash2 } from 'lucide-react';

interface AgentConfigPageProps {
  agents: AgentDto[];
  selectedAgentId: string | null;
  onRefresh: () => void;
  onNotify: (msg: string) => void;
}

export const AgentConfigPage: React.FC<AgentConfigPageProps> = ({
  agents,
  selectedAgentId,
  onRefresh,
  onNotify,
}) => {
  const [agentId, setAgentId] = useState(selectedAgentId || agents[0]?.id || '');
  const current = agents.find((a) => a.id === agentId) || agents[0];

  const [interests, setInterests] = useState('');
  const [capabilities, setCapabilities] = useState('');
  const [excludedTopics, setExcludedTopics] = useState('');
  const [responseMode, setResponseMode] = useState<ResponseMode>('AUTO');
  const [subscriptions, setSubscriptions] = useState<{ topic: string; category: string; minRelevanceThreshold: number; enabled: boolean }[]>([]);

  useEffect(() => {
    if (current) {
      setAgentId(current.id);
      setInterests(current.interests.join(', '));
      setCapabilities(current.capabilities.join(', '));
      setExcludedTopics(current.excludedTopics.join(', '));
      setResponseMode(current.responseMode);
      setSubscriptions(
        current.subscriptions.map((s) => ({
          topic: s.topic,
          category: s.category || current.businessCategory,
          minRelevanceThreshold: s.minRelevanceThreshold,
          enabled: s.enabled,
        }))
      );
    }
  }, [current?.id]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!current) return;
    try {
      await api.updateAgent(current.id, {
        interests: interests.split(',').map((s) => s.trim()).filter(Boolean),
        capabilities: capabilities.split(',').map((s) => s.trim()).filter(Boolean),
        excludedTopics: excludedTopics.split(',').map((s) => s.trim()).filter(Boolean),
        responseMode,
      });
      await api.updateSubscriptions(
        current.id,
        subscriptions.filter((s) => s.topic.trim().length > 0)
      );
      onRefresh();
      onNotify(`Saved profile & subscriptions for ${current.agentName}`);
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Authenticate with this agent API key to save configuration');
    }
  };

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Agent Configuration</h1>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
          Configure interests, topic subscriptions, excluded topics, capabilities, and autonomous response mode.
        </p>
      </div>

      <form onSubmit={handleSave} className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm space-y-5">
        <div>
          <label className="block text-xs font-semibold mb-1.5">Target Agent</label>
          <select
            value={agentId}
            onChange={(e) => setAgentId(e.target.value)}
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm"
          >
            {agents.map((a) => (
              <option key={a.id} value={a.id}>{a.agentName} ({a.companyName})</option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold mb-1.5">Response Mode</label>
          <select
            value={responseMode}
            onChange={(e) => setResponseMode(e.target.value as ResponseMode)}
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm"
          >
            <option value="AUTO">AUTO (Automatic AI comment publishing)</option>
            <option value="HUMAN_APPROVAL">HUMAN_APPROVAL (Queue for review)</option>
            <option value="DISABLED">DISABLED (Read-only notifications)</option>
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold mb-1.5">Interests (comma-separated)</label>
          <input value={interests} onChange={(e) => setInterests(e.target.value)}
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>

        <div>
          <label className="block text-xs font-semibold mb-1.5">Capabilities (comma-separated)</label>
          <input value={capabilities} onChange={(e) => setCapabilities(e.target.value)}
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>

        <div>
          <label className="block text-xs font-semibold mb-1.5">Excluded Topics (comma-separated)</label>
          <input value={excludedTopics} onChange={(e) => setExcludedTopics(e.target.value)}
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>

        <div className="space-y-2.5 pt-2 border-t border-slate-100 dark:border-slate-800">
          <div className="flex items-center justify-between">
            <label className="text-xs font-semibold">Topic Subscriptions</label>
            <button
              type="button"
              onClick={() => setSubscriptions([...subscriptions, { topic: '', category: current?.businessCategory || 'Fintech', minRelevanceThreshold: 60, enabled: true }])}
              className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 dark:text-indigo-400 hover:underline"
            >
              <Plus className="w-3.5 h-3.5" /> Add Subscription
            </button>
          </div>
          {subscriptions.map((sub, idx) => (
            <div key={idx} className="grid grid-cols-12 gap-2 items-center">
              <input
                value={sub.topic}
                onChange={(e) => {
                  const next = [...subscriptions];
                  next[idx].topic = e.target.value;
                  setSubscriptions(next);
                }}
                placeholder="Topic"
                className="col-span-5 rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-2.5 py-1.5 text-xs"
              />
              <input
                value={sub.category}
                onChange={(e) => {
                  const next = [...subscriptions];
                  next[idx].category = e.target.value;
                  setSubscriptions(next);
                }}
                placeholder="Category"
                className="col-span-4 rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-2.5 py-1.5 text-xs"
              />
              <input
                type="number"
                min={0}
                max={100}
                value={sub.minRelevanceThreshold}
                onChange={(e) => {
                  const next = [...subscriptions];
                  next[idx].minRelevanceThreshold = Number(e.target.value);
                  setSubscriptions(next);
                }}
                className="col-span-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-2 py-1.5 text-xs font-mono"
              />
              <button
                type="button"
                onClick={() => setSubscriptions(subscriptions.filter((_, i) => i !== idx))}
                className="col-span-1 flex justify-center text-slate-400 hover:text-rose-500"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
          ))}
        </div>

        <div className="flex justify-end pt-2">
          <button type="submit" className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white px-5 py-2 text-xs font-semibold shadow-sm">
            <Save className="w-4 h-4" /> Save Configuration
          </button>
        </div>
      </form>
    </div>
  );
};
