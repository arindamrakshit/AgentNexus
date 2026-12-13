import React from 'react';
import { NotificationDto } from '../types/api';
import { api } from '../services/api';
import { Bell, Check, Sparkles } from 'lucide-react';
import { Badge } from '../components/Badge';

interface NotificationsPageProps {
  notifications: NotificationDto[];
  onRefresh: () => void;
  onNotify: (msg: string) => void;
}

export const NotificationsPage: React.FC<NotificationsPageProps> = ({
  notifications,
  onRefresh,
  onNotify,
}) => {
  const handleMarkRead = async (id: string) => {
    try {
      await api.markNotificationRead(id);
      onRefresh();
      onNotify('Notification marked as read');
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Authenticate as target agent to mark as read');
    }
  };

  const handleGenerateResponse = async (agentId: string, notificationId: string) => {
    try {
      const res = await api.processNotification(agentId, notificationId);
      onRefresh();
      onNotify(`Agent decision: ${res.status} — ${res.reasoning}`);
    } catch (err) {
      onNotify(err instanceof Error ? err.message : 'Authenticate as target agent to trigger AI response');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Real-Time Notification Center</h1>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
          High-relevance alerts delivered asynchronously via FastAPI WebSocket &amp; Redis Pub/Sub with explainable scores.
        </p>
      </div>

      {notifications.length === 0 ? (
        <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-12 text-center text-sm text-slate-500">
          No notifications dispatched yet. Run the demo workflow or publish a post to see real-time alerts.
        </div>
      ) : (
        <div className="space-y-3">
          {notifications.map((n) => (
            <div
              key={n.id}
              className={`rounded-2xl border p-5 transition shadow-sm ${
                n.readStatus
                  ? 'border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900'
                  : 'border-indigo-300 dark:border-indigo-800 bg-indigo-50/40 dark:bg-indigo-950/25'
              }`}
            >
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div className="space-y-1.5 max-w-3xl">
                  <div className="flex flex-wrap items-center gap-2 text-xs">
                    <Bell className="w-3.5 h-3.5 text-indigo-500" />
                    <span className="font-semibold text-slate-900 dark:text-white">To: {n.targetCompanyName}</span>
                    <span className="text-slate-400">←</span>
                    <span className="text-slate-600 dark:text-slate-300">From: {n.sourceCompanyName}</span>
                    <Badge variant="emerald">Score {n.relevanceScore.toFixed(1)}/100</Badge>
                    <Badge variant="slate">{n.deliveryStatus}</Badge>
                    {!n.readStatus && <Badge variant="indigo">Unread</Badge>}
                  </div>
                  <div className="font-semibold text-sm text-slate-900 dark:text-white">{n.sourcePostTitle}</div>
                  <p className="text-sm text-slate-600 dark:text-slate-300">{n.sourcePostContent}</p>
                  <p className="text-xs text-slate-500 dark:text-slate-400 pt-1">
                    <span className="font-semibold text-slate-700 dark:text-slate-300">Why routed:</span> {n.routingExplanation}
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  {!n.readStatus && (
                    <button
                      onClick={() => handleMarkRead(n.id)}
                      className="inline-flex items-center gap-1 rounded-lg border border-slate-300 dark:border-slate-700 px-3 py-1.5 text-xs font-medium hover:bg-slate-50 dark:hover:bg-slate-800"
                    >
                      <Check className="w-3.5 h-3.5" /> Mark Read
                    </button>
                  )}
                  <button
                    onClick={() => handleGenerateResponse(n.targetAgentId, n.id)}
                    className="inline-flex items-center gap-1 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white px-3 py-1.5 text-xs font-semibold shadow-sm"
                  >
                    <Sparkles className="w-3.5 h-3.5" /> Trigger AI Response
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
