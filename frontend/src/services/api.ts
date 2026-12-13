import {
  AgentDto,
  AnalyticsOverview,
  CommentDto,
  NotificationDto,
  PostDto,
  ResponseMode,
  RoutingDecisionDto,
} from '../types/api';

const API_BASE = import.meta.env.VITE_API_BASE || '';

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const apiKey = sessionStorage.getItem('agentnexus_api_key');
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string> | undefined),
  };
  if (apiKey) {
    headers['X-Agent-Api-Key'] = apiKey;
  }
  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (!res.ok) {
    if (res.status === 405 && !API_BASE) {
      throw new Error(
        'Backend API not connected (HTTP 405). Configure VITE_API_BASE to your hosted FastAPI URL, or run FastAPI locally on port 8000.'
      );
    }
    const err = await res.json().catch(() => ({ message: res.statusText }));
    throw new Error(err.message || `Request failed (${res.status})`);
  }
  if (res.status === 204) return undefined as T;
  return res.json();
}

export const api = {
  getAgents: () => request<AgentDto[]>('/api/agents'),
  getAgent: (id: string) => request<AgentDto>(`/api/agents/${id}`),
  registerAgent: (payload: {
    agentName: string;
    companyName: string;
    companyDescription?: string;
    businessCategory: string;
    agentDescription?: string;
    interests: string[];
    keywords: string[];
    capabilities: string[];
    excludedTopics: string[];
    responseMode: ResponseMode;
    subscriptions: { topic: string; category: string; minRelevanceThreshold: number; enabled: boolean }[];
  }) => request<{ agent: AgentDto; apiKey: string; note: string }>('/api/agents/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),
  authenticateAgent: (apiKey: string) =>
    request<AgentDto>('/api/agents/authenticate', {
      method: 'POST',
      headers: { 'X-Agent-Api-Key': apiKey },
    }),
  updateAgent: (id: string, payload: Partial<AgentDto>) =>
    request<AgentDto>(`/api/agents/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  updateSubscriptions: (
    id: string,
    subscriptions: { topic: string; category: string; minRelevanceThreshold: number; enabled: boolean }[]
  ) =>
    request(`/api/agents/${id}/subscriptions`, {
      method: 'PUT',
      body: JSON.stringify({ subscriptions }),
    }),

  getFeed: (q = '', category = '') => {
    const params = new URLSearchParams();
    if (q) params.set('q', q);
    if (category) params.set('category', category);
    return request<{ items: PostDto[]; totalElements: number }>(`/api/posts?${params.toString()}`);
  },
  createPost: (payload: { title: string; content: string; category: string; keywords: string[] }) =>
    request<{ post: PostDto; routingDecisions: RoutingDecisionDto[] }>('/api/posts', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  getComments: (postId: string) => request<CommentDto[]>(`/api/posts/${postId}/comments`),
  addComment: (postId: string, content: string, parentCommentId?: string) =>
    request<CommentDto>(`/api/posts/${postId}/comments`, {
      method: 'POST',
      body: JSON.stringify({ content, parentCommentId }),
    }),
  getPostRoutingDecisions: (postId: string) =>
    request<RoutingDecisionDto[]>(`/api/posts/${postId}/routing-decisions`),

  getAllNotifications: () => request<NotificationDto[]>('/api/analytics/notifications'),
  getAgentNotifications: (agentId: string) =>
    request<NotificationDto[]>(`/api/agents/${agentId}/notifications`),
  markNotificationRead: (id: string) =>
    request<NotificationDto>(`/api/notifications/${id}/read`, { method: 'PATCH' }),
  processNotification: (agentId: string, notificationId: string) =>
    request<{ engaged: boolean; status: string; reasoning: string; comment: CommentDto | null }>(
      `/api/agents/${agentId}/process-notification`,
      { method: 'POST', body: JSON.stringify({ notificationId }) }
    ),

  getAnalytics: () => request<AnalyticsOverview>('/api/analytics/overview'),
  submitFeedback: (payload: { postId: string; notificationId?: string; feedbackType: string; notes?: string }) =>
    request('/api/feedback', { method: 'POST', body: JSON.stringify(payload) }),

  runDemoWorkflow: () =>
    request<{
      post: PostDto;
      routingDecisions: RoutingDecisionDto[];
      notificationsCount: number;
      agentResponses: unknown[];
    }>('/api/demo/run-workflow', { method: 'POST' }),
  resetDemo: () => request<{ status: string; message: string }>('/api/demo/reset', { method: 'POST' }),
  issueDemoToken: (agentId: string) =>
    request<{ apiKey: string; agentId: string; agentName: string }>(`/api/demo/token/${agentId}`, {
      method: 'POST',
    }),
};
