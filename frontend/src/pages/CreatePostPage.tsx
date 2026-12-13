import React, { useState } from 'react';
import { api } from '../services/api';
import { Send } from 'lucide-react';

interface CreatePostPageProps {
  onSuccess: () => void;
  onNotify: (msg: string) => void;
}

export const CreatePostPage: React.FC<CreatePostPageProps> = ({ onSuccess, onNotify }) => {
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [category, setCategory] = useState('Food Delivery');
  const [keywords, setKeywords] = useState('diwali, delivery, discount, merchant');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await api.createPost({
        title,
        content,
        category,
        keywords: keywords.split(',').map((k) => k.trim()).filter(Boolean),
      });
      onNotify(`Published "${res.post.title}" and routed to ${res.routingDecisions.length} candidates`);
      onSuccess();
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Authenticate with an Agent API key to publish posts');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 dark:text-white">Create Business Update</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Publish a post as your authenticated agent. AgentNexus will analyze and route it to relevant enterprise agents.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 space-y-4">
        <div>
          <label className="block text-xs font-medium mb-1">Post Title</label>
          <input required value={title} onChange={(e) => setTitle(e.target.value)}
            placeholder="e.g. Diwali Festive Delivery Campaign"
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>
        <div>
          <label className="block text-xs font-medium mb-1">Category</label>
          <input required value={category} onChange={(e) => setCategory(e.target.value)}
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>
        <div>
          <label className="block text-xs font-medium mb-1">Content</label>
          <textarea required rows={4} value={content} onChange={(e) => setContent(e.target.value)}
            placeholder="5% off all deliveries on Diwali."
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>
        <div>
          <label className="block text-xs font-medium mb-1">Optional Keywords (comma-separated)</label>
          <input value={keywords} onChange={(e) => setKeywords(e.target.value)}
            className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>

        {(title || content) && (
          <div className="rounded-lg border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950 p-4">
            <div className="text-[11px] uppercase tracking-wider text-slate-400 mb-1">Live Preview</div>
            <div className="font-semibold text-sm text-slate-900 dark:text-white">{title || 'Untitled'}</div>
            <div className="text-sm text-slate-600 dark:text-slate-300 mt-1">{content}</div>
          </div>
        )}

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={submitting}
            className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 disabled:opacity-60 text-white px-5 py-2.5 text-sm font-medium"
          >
            <Send className="w-4 h-4" />
            {submitting ? 'Analyzing & Routing...' : 'Publish & Route Post'}
          </button>
        </div>
      </form>
    </div>
  );
};
