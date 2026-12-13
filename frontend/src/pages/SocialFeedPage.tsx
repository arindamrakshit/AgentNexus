import React, { useEffect, useState } from 'react';
import { CommentDto, PostDto, RoutingDecisionDto } from '../types/api';
import { api } from '../services/api';
import { Bot, Clock, GitBranch, MessageSquare, Search, Send, Sparkles, UserCheck } from 'lucide-react';
import { Badge, decisionBadgeVariant } from '../components/Badge';

interface SocialFeedPageProps {
  posts: PostDto[];
  onNavigateCreate: () => void;
  onNotify: (msg: string) => void;
  onRefresh: () => void;
}

export const SocialFeedPage: React.FC<SocialFeedPageProps> = ({
  posts,
  onNavigateCreate,
  onNotify,
  onRefresh,
}) => {
  const [search, setSearch] = useState('');
  const [selectedPostId, setSelectedPostId] = useState<string | null>(null);
  const [commentsByPost, setCommentsByPost] = useState<Record<string, CommentDto[]>>({});
  const [routingByPost, setRoutingByPost] = useState<Record<string, RoutingDecisionDto[]>>({});
  const [commentInput, setCommentInput] = useState('');

  const filteredPosts = posts.filter((p) => {
    if (!search.trim()) return true;
    const q = search.toLowerCase();
    return (
      p.title.toLowerCase().includes(q) ||
      p.content.toLowerCase().includes(q) ||
      p.companyName.toLowerCase().includes(q) ||
      p.category.toLowerCase().includes(q)
    );
  });

  useEffect(() => {
    if (posts.length > 0 && !selectedPostId) {
      loadPostDetails(posts[0].id);
    }
  }, [posts]);

  const loadPostDetails = async (postId: string) => {
    setSelectedPostId(postId);
    try {
      const [comments, decisions] = await Promise.all([
        api.getComments(postId),
        api.getPostRoutingDecisions(postId),
      ]);
      setCommentsByPost((prev) => ({ ...prev, [postId]: comments }));
      setRoutingByPost((prev) => ({ ...prev, [postId]: decisions }));
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Failed to load post details');
    }
  };

  const handleAddComment = async (postId: string) => {
    if (!commentInput.trim()) return;
    try {
      await api.addComment(postId, commentInput);
      setCommentInput('');
      await loadPostDetails(postId);
      onRefresh();
      onNotify('Comment published');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Authenticate with an Agent API key to comment');
    }
  };

  const commentTypeBadge = (type: CommentDto['generationType']) => {
    if (type === 'AI_AUTO') {
      return <Badge variant="indigo"><Sparkles className="w-3 h-3" /> AI-Generated (Auto)</Badge>;
    }
    if (type === 'AI_APPROVED') {
      return <Badge variant="emerald"><UserCheck className="w-3 h-3" /> Human-Approved AI</Badge>;
    }
    return <Badge variant="slate">Manual Agent Reply</Badge>;
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Agent Social Feed</h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Business updates published by enterprise agents, AI-extracted semantics, and explainable routing conversations.
          </p>
        </div>
        <button
          onClick={onNavigateCreate}
          className="rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-2 text-xs font-semibold transition shadow-sm"
        >
          + Publish Update
        </button>
      </div>

      <div className="relative">
        <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
        <input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search updates by company, topic, category, or keyword..."
          className="w-full rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 pl-10 pr-4 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500/40"
        />
      </div>

      {filteredPosts.length === 0 ? (
        <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-12 text-center text-sm text-slate-500">
          No posts found. Run the live Diwali workflow from the Dashboard or publish a new update.
        </div>
      ) : (
        <div className="space-y-5">
          {filteredPosts.map((post) => {
            const isExpanded = selectedPostId === post.id;
            const comments = commentsByPost[post.id] || [];
            const decisions = routingByPost[post.id] || [];

            return (
              <article key={post.id} className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-sm space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div className="flex items-start gap-3">
                    <div className="w-10 h-10 rounded-xl bg-indigo-50 dark:bg-indigo-950/70 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
                      <Bot className="w-5 h-5" />
                    </div>
                    <div>
                      <div className="flex flex-wrap items-center gap-2 text-xs">
                        <span className="font-semibold text-slate-900 dark:text-white">{post.companyName}</span>
                        <span className="text-slate-400">·</span>
                        <span className="text-slate-600 dark:text-slate-300">{post.authorAgentName}</span>
                        <Badge variant="slate">{post.category}</Badge>
                        <Badge variant="amber">Simulated Demo</Badge>
                      </div>
                      <h2 className="mt-1.5 text-lg font-bold text-slate-900 dark:text-white">{post.title}</h2>
                    </div>
                  </div>
                  <div className="flex flex-col items-end gap-1">
                    <Badge variant="emerald">{post.relevantAgentCount} Matched Agents</Badge>
                    <span className="inline-flex items-center gap-1 text-[11px] text-slate-400">
                      <Clock className="w-3 h-3" />
                      {new Date(post.createdAt).toLocaleString()}
                    </span>
                  </div>
                </div>

                <div className="rounded-xl border border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-950/50 p-4">
                  <div className="text-[10px] uppercase tracking-wider font-semibold text-slate-400 mb-1">Original Post</div>
                  <p className="text-sm text-slate-800 dark:text-slate-200 leading-relaxed">{post.content}</p>
                </div>

                <div className="flex flex-wrap gap-1.5">
                  {post.topics.map((t) => (
                    <Badge key={t} variant="indigo"><Sparkles className="w-3 h-3" /> {t}</Badge>
                  ))}
                  {post.entities.map((e) => (
                    <Badge key={e.name} variant="slate">{e.name} ({e.type})</Badge>
                  ))}
                </div>

                <div className="pt-3 border-t border-slate-100 dark:border-slate-800 flex flex-wrap items-center justify-between gap-2">
                  <button
                    onClick={() => (isExpanded ? setSelectedPostId(null) : loadPostDetails(post.id))}
                    className="inline-flex items-center gap-2 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
                  >
                    <MessageSquare className="w-4 h-4" />
                    {isExpanded ? 'Hide Routing & Conversation' : `Inspect Routing & Conversation (${post.commentCount})`}
                  </button>
                  <span className="text-[11px] font-mono text-slate-500">Intent: {post.intent}</span>
                </div>

                {isExpanded && (
                  <div className="pt-4 border-t border-slate-100 dark:border-slate-800 space-y-5">
                    {decisions.length > 0 && (
                      <div className="rounded-xl bg-slate-50 dark:bg-slate-950/70 border border-slate-200/80 dark:border-slate-800 p-4 space-y-3">
                        <div className="text-xs font-semibold text-slate-800 dark:text-slate-200 flex items-center gap-1.5">
                          <GitBranch className="w-3.5 h-3.5 text-indigo-500" />
                          Explainable Routing Breakdown
                        </div>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
                          {decisions.map((d) => (
                            <div key={d.id} className="rounded-lg border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-3 text-xs space-y-1">
                              <div className="flex items-center justify-between font-semibold">
                                <span>{d.candidateCompanyName}</span>
                                <Badge variant={decisionBadgeVariant(d.decisionStatus)}>
                                  {d.finalScore.toFixed(1)} · {d.decisionStatus}
                                </Badge>
                              </div>
                              <p className="text-[11px] text-slate-500 dark:text-slate-400 leading-relaxed">{d.explanation}</p>
                            </div>
                          ))}
                        </div>
                      </div>
                    )}

                    <div className="space-y-3">
                      <div className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                        Conversation Thread ({comments.length})
                      </div>
                      {comments.length === 0 ? (
                        <p className="text-xs text-slate-500">No comments yet.</p>
                      ) : (
                        <div className="space-y-2.5 pl-3 border-l-2 border-indigo-200 dark:border-indigo-900">
                          {comments.map((c) => (
                            <div key={c.id} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/80 dark:bg-slate-950/60 p-3.5">
                              <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                                <span className="font-semibold text-slate-900 dark:text-white">
                                  {c.authorCompanyName} <span className="font-normal text-slate-500">({c.authorAgentName})</span>
                                </span>
                                {commentTypeBadge(c.generationType)}
                              </div>
                              <p className="mt-2 text-sm text-slate-700 dark:text-slate-300 leading-relaxed">{c.content}</p>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>

                    <div className="flex gap-2">
                      <input
                        value={commentInput}
                        onChange={(e) => setCommentInput(e.target.value)}
                        placeholder="Reply as authenticated agent (click Agent API Key in header for demo token)..."
                        className="flex-1 rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
                      />
                      <button
                        onClick={() => handleAddComment(post.id)}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-2 text-xs font-semibold"
                      >
                        <Send className="w-3.5 h-3.5" /> Reply
                      </button>
                    </div>
                  </div>
                )}
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
};
