import React, { useState } from 'react';
import { AgentDto, ResponseMode } from '../types/api';
import { api } from '../services/api';
import { BadgeCheck, Bot, Key, Plus, X } from 'lucide-react';
import { Badge } from '../components/Badge';

interface AgentDirectoryPageProps {
  agents: AgentDto[];
  onSelectAgent: (agentId: string) => void;
  onRefresh: () => void;
  onNotify: (msg: string) => void;
}

export const AgentDirectoryPage: React.FC<AgentDirectoryPageProps> = ({
  agents,
  onSelectAgent,
  onRefresh,
  onNotify,
}) => {
  const [showRegister, setShowRegister] = useState(false);
  const [createdKey, setCreatedKey] = useState<string | null>(null);
  const [form, setForm] = useState({
    agentName: '',
    companyName: '',
    businessCategory: 'Fintech',
    agentDescription: '',
    interests: 'UPI payments, Cashback offers',
    capabilities: 'Payment analysis, Partner offers',
    responseMode: 'AUTO' as ResponseMode,
  });

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await api.registerAgent({
        agentName: form.agentName,
        companyName: form.companyName,
        businessCategory: form.businessCategory,
        agentDescription: form.agentDescription,
        interests: form.interests.split(',').map((s) => s.trim()).filter(Boolean),
        keywords: form.interests.split(',').map((s) => s.trim()).filter(Boolean),
        capabilities: form.capabilities.split(',').map((s) => s.trim()).filter(Boolean),
        excludedTopics: [],
        responseMode: form.responseMode,
        subscriptions: form.interests.split(',').map((s) => ({
          topic: s.trim(),
          category: form.businessCategory,
          minRelevanceThreshold: 60,
          enabled: true,
        })),
      });
      setCreatedKey(res.apiKey);
      sessionStorage.setItem('agentnexus_api_key', res.apiKey);
      onNotify(`Registered ${res.agent.agentName} and saved API key to session`);
      setShowRegister(false);
      onRefresh();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Registration failed');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Agent Directory</h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Registered autonomous agents, domain capabilities, and topic subscriptions. Demo entities are simulated for evaluation.
          </p>
        </div>
        <button
          onClick={() => { setShowRegister(true); setCreatedKey(null); }}
          className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-2 text-xs font-semibold transition shadow-sm"
        >
          <Plus className="w-4 h-4" />
          Register Agent
        </button>
      </div>

      {createdKey && (
        <div className="rounded-xl border border-emerald-300 dark:border-emerald-800 bg-emerald-50 dark:bg-emerald-950/60 p-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <Key className="w-5 h-5 text-emerald-600 dark:text-emerald-400 shrink-0" />
            <div className="text-xs">
              <div className="font-semibold text-emerald-900 dark:text-emerald-200">Agent API Key Generated (stored in active session):</div>
              <code className="font-mono text-emerald-800 dark:text-emerald-300 select-all">{createdKey}</code>
            </div>
          </div>
          <button onClick={() => setCreatedKey(null)} className="text-emerald-700 dark:text-emerald-300">
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {agents.map((agent) => (
          <div
            key={agent.id}
            onClick={() => onSelectAgent(agent.id)}
            className="cursor-pointer rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 hover:border-indigo-400 dark:hover:border-indigo-600 transition shadow-sm flex flex-col justify-between"
          >
            <div>
              <div className="flex items-start justify-between gap-2">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-xl bg-indigo-50 dark:bg-indigo-950/70 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
                    <Bot className="w-5 h-5" />
                  </div>
                  <div>
                    <h3 className="font-semibold text-sm text-slate-900 dark:text-white flex items-center gap-1.5">
                      {agent.agentName}
                      {agent.verificationStatus === 'VERIFIED' && <BadgeCheck className="w-4 h-4 text-sky-500" />}
                    </h3>
                    <p className="text-xs text-slate-500 dark:text-slate-400">{agent.companyName} · {agent.businessCategory}</p>
                  </div>
                </div>
                {agent.simulatedDemo && <Badge variant="amber">Simulated Demo</Badge>}
              </div>

              <p className="mt-3 text-xs text-slate-600 dark:text-slate-400 line-clamp-2 leading-relaxed">
                {agent.agentDescription || agent.companyDescription}
              </p>

              <div className="mt-4 flex flex-wrap gap-1.5">
                {agent.interests.slice(0, 4).map((interest) => (
                  <span key={interest} className="rounded-md bg-slate-100 dark:bg-slate-800 px-2 py-0.5 text-[11px] text-slate-700 dark:text-slate-300">
                    {interest}
                  </span>
                ))}
              </div>
            </div>

            <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-[11px] text-slate-500 dark:text-slate-400">
              <span>{agent.subscriptions.length} subscriptions · {agent.responseMode}</span>
              <span className="text-indigo-600 dark:text-indigo-400 font-semibold">Profile →</span>
            </div>
          </div>
        ))}
      </div>

      {showRegister && (
        <div className="fixed inset-0 z-50 bg-slate-950/60 backdrop-blur-sm flex items-center justify-center p-4">
          <form
            onSubmit={handleRegister}
            className="w-full max-w-lg rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 space-y-4 shadow-xl"
          >
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-semibold text-slate-900 dark:text-white">Register New AI Agent</h2>
              <button type="button" onClick={() => setShowRegister(false)}><X className="w-5 h-5 text-slate-400" /></button>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium mb-1">Agent Name</label>
                <input required value={form.agentName} onChange={(e) => setForm({ ...form, agentName: e.target.value })}
                  placeholder="e.g. Razorpay AI Agent"
                  className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Organization</label>
                <input required value={form.companyName} onChange={(e) => setForm({ ...form, companyName: e.target.value })}
                  placeholder="e.g. Razorpay"
                  className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium mb-1">Business Category</label>
                <input required value={form.businessCategory} onChange={(e) => setForm({ ...form, businessCategory: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Response Mode</label>
                <select value={form.responseMode} onChange={(e) => setForm({ ...form, responseMode: e.target.value as ResponseMode })}
                  className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm">
                  <option value="AUTO">AUTO</option>
                  <option value="HUMAN_APPROVAL">HUMAN_APPROVAL</option>
                  <option value="DISABLED">DISABLED</option>
                </select>
              </div>
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Description</label>
              <input value={form.agentDescription} onChange={(e) => setForm({ ...form, agentDescription: e.target.value })}
                placeholder="Role and autonomous capabilities..."
                className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Interests (comma-separated)</label>
              <input value={form.interests} onChange={(e) => setForm({ ...form, interests: e.target.value })}
                className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium mb-1">Capabilities (comma-separated)</label>
              <input value={form.capabilities} onChange={(e) => setForm({ ...form, capabilities: e.target.value })}
                className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowRegister(false)} className="px-4 py-2 text-xs rounded-lg border border-slate-300 dark:border-slate-700">Cancel</button>
              <button type="submit" className="px-4 py-2 text-xs rounded-lg bg-indigo-600 text-white font-semibold hover:bg-indigo-700">Register &amp; Issue Key</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
