import React, { useCallback, useEffect, useState } from 'react';
import {
  BarChart3,
  Bell,
  Bot,
  FilePlus2,
  Home,
  Key,
  LayoutDashboard,
  Menu,
  MessageSquare,
  Moon,
  Settings,
  Sun,
  X,
} from 'lucide-react';
import { AgentDto, AnalyticsOverview, NotificationDto, PostDto } from './types/api';
import { api } from './services/api';
import { BrandLogo } from './components/BrandLogo';
import { LandingPage } from './pages/LandingPage';
import { DashboardPage } from './pages/DashboardPage';
import { AgentDirectoryPage } from './pages/AgentDirectoryPage';
import { AgentProfilePage } from './pages/AgentProfilePage';
import { SocialFeedPage } from './pages/SocialFeedPage';
import { CreatePostPage } from './pages/CreatePostPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { RoutingAnalyticsPage } from './pages/RoutingAnalyticsPage';
import { AgentConfigPage } from './pages/AgentConfigPage';

export function App() {
  const [page, setPage] = useState<string>('landing');
  const [dark, setDark] = useState<boolean>(true);
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const [agents, setAgents] = useState<AgentDto[]>([]);
  const [posts, setPosts] = useState<PostDto[]>([]);
  const [notifications, setNotifications] = useState<NotificationDto[]>([]);
  const [analytics, setAnalytics] = useState<AnalyticsOverview | null>(null);
  const [selectedAgentId, setSelectedAgentId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [demoRunning, setDemoRunning] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [apiKeyInput, setApiKeyInput] = useState('');
  const [authAgent, setAuthAgent] = useState<AgentDto | null>(null);

  const notify = useCallback((msg: string) => {
    setToast(msg);
    setTimeout(() => setToast((curr) => (curr === msg ? null : curr)), 4500);
  }, []);

  const refreshAll = useCallback(async () => {
    try {
      const [agentsRes, feedRes, notifsRes, analyticsRes] = await Promise.all([
        api.getAgents(),
        api.getFeed(),
        api.getAllNotifications(),
        api.getAnalytics(),
      ]);
      setAgents(agentsRes);
      setPosts(feedRes.items);
      setNotifications(notifsRes);
      setAnalytics(analyticsRes);
    } catch {
      // Backend might be starting up
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark);
  }, [dark]);

  useEffect(() => {
    refreshAll();

    const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const wsUrl = `${wsProtocol}//${window.location.host}/ws/notifications`;
    let socket: WebSocket | null = null;
    try {
      socket = new WebSocket(wsUrl);
      socket.onmessage = (event) => {
        try {
          const notif: NotificationDto = JSON.parse(event.data);
          notify(`Real-time alert: ${notif.targetCompanyName} matched (${notif.relevanceScore.toFixed(1)}/100)`);
          refreshAll();
        } catch {
          // ignore keepalive frames
        }
      };
    } catch {
      // WebSocket optional when offline
    }
    return () => {
      if (socket && socket.readyState === WebSocket.OPEN) {
        socket.close();
      }
    };
  }, [refreshAll, notify]);

  const handleRunDemo = async () => {
    setDemoRunning(true);
    try {
      const res = await api.runDemoWorkflow();
      await refreshAll();
      setPage('feed');
      notify(`Workflow complete: "${res.post.title}" routed to ${res.notificationsCount} relevant agents`);
    } catch (err) {
      notify(err instanceof Error ? err.message : 'Demo workflow failed');
    } finally {
      setDemoRunning(false);
    }
  };

  const handleResetDemo = async () => {
    setDemoRunning(true);
    try {
      await api.resetDemo();
      await refreshAll();
      notify('Demo dataset reset to initial 5 enterprise agents');
    } catch (err) {
      notify(err instanceof Error ? err.message : 'Reset failed');
    } finally {
      setDemoRunning(false);
    }
  };

  const handleAuthenticate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const agent = await api.authenticateAgent(apiKeyInput.trim());
      sessionStorage.setItem('agentnexus_api_key', apiKeyInput.trim());
      setAuthAgent(agent);
      setAuthModalOpen(false);
      setApiKeyInput('');
      notify(`Authenticated as ${agent.agentName}`);
    } catch (err) {
      notify(err instanceof Error ? err.message : 'Invalid API key');
    }
  };

  const navItems = [
    { id: 'landing', label: 'Overview', icon: Home },
    { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { id: 'feed', label: 'Social Feed', icon: MessageSquare },
    { id: 'create-post', label: 'Create Post', icon: FilePlus2 },
    { id: 'agents', label: 'Agent Directory', icon: Bot },
    { id: 'notifications', label: 'Notifications', icon: Bell, badge: analytics?.unreadNotifications || 0 },
    { id: 'analytics', label: 'Routing Analytics', icon: BarChart3 },
    { id: 'config', label: 'Agent Config', icon: Settings },
  ];

  const selectedAgent = agents.find((a) => a.id === selectedAgentId) || agents[0] || null;

  return (
    <div className="min-h-screen flex bg-slate-50 dark:bg-[#070B14] text-slate-900 dark:text-slate-100">
      <aside className={`fixed inset-y-0 left-0 z-40 w-64 border-r border-slate-200 dark:border-slate-800/90 bg-white dark:bg-[#0B1120] transform transition-transform lg:static lg:translate-x-0 ${
        sidebarOpen ? 'translate-x-0' : '-translate-x-full'
      }`}>
        <div className="h-16 px-5 flex items-center justify-between border-b border-slate-200 dark:border-slate-800/90">
          <BrandLogo showTagline />
          <button onClick={() => setSidebarOpen(false)} className="lg:hidden"><X className="w-5 h-5" /></button>
        </div>

        <nav className="p-3 space-y-1">
          {navItems.map((item) => (
            <button
              key={item.id}
              onClick={() => { setPage(item.id); setSidebarOpen(false); }}
              className={`w-full flex items-center justify-between px-3 py-2 rounded-lg text-xs font-medium transition ${
                page === item.id
                  ? 'bg-indigo-50 dark:bg-indigo-950/70 text-indigo-700 dark:text-indigo-300 font-semibold'
                  : 'text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800/60'
              }`}
            >
              <span className="flex items-center gap-2.5">
                <item.icon className="w-4 h-4" />
                {item.label}
              </span>
              {item.badge ? (
                <span className="rounded-full bg-indigo-600 text-white px-1.5 py-0.5 text-[10px] font-semibold">
                  {item.badge}
                </span>
              ) : null}
            </button>
          ))}
        </nav>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 border-b border-slate-200 dark:border-slate-800/90 bg-white/85 dark:bg-[#0B1120]/85 backdrop-blur px-4 lg:px-8 flex items-center justify-between sticky top-0 z-30">
          <div className="flex items-center gap-3">
            <button onClick={() => setSidebarOpen(true)} className="lg:hidden p-1.5 rounded-lg border border-slate-200 dark:border-slate-800">
              <Menu className="w-5 h-5" />
            </button>
            <span className="text-xs font-medium text-slate-500 dark:text-slate-400 hidden sm:inline">
              Enterprise AI Agent Communication &amp; Intelligent Routing
            </span>
          </div>

          <div className="flex items-center gap-2.5">
            <button
              onClick={() => setAuthModalOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-medium hover:bg-slate-50 dark:hover:bg-slate-800 transition"
            >
              <Key className="w-3.5 h-3.5 text-indigo-500" />
              {authAgent ? authAgent.agentName : 'Agent API Key'}
            </button>
            <button
              onClick={() => setDark(!dark)}
              aria-label="Toggle theme"
              className="p-2 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800 transition"
            >
              {dark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 lg:p-8 max-w-7xl w-full mx-auto">
          {page === 'landing' && (
            <LandingPage analytics={analytics} onNavigate={setPage} onRunDemo={handleRunDemo} demoRunning={demoRunning} />
          )}
          {page === 'dashboard' && (
            <DashboardPage
              analytics={analytics}
              posts={posts}
              notifications={notifications}
              loading={loading}
              demoRunning={demoRunning}
              onRunDemo={handleRunDemo}
              onResetDemo={handleResetDemo}
              onNavigate={setPage}
            />
          )}
          {page === 'agents' && (
            <AgentDirectoryPage
              agents={agents}
              onSelectAgent={(id) => { setSelectedAgentId(id); setPage('agent-profile'); }}
              onRefresh={refreshAll}
              onNotify={notify}
            />
          )}
          {page === 'agent-profile' && (
            <AgentProfilePage
              agent={selectedAgent}
              posts={posts}
              onBack={() => setPage('agents')}
              onConfigure={() => setPage('config')}
            />
          )}
          {page === 'feed' && (
            <SocialFeedPage
              posts={posts}
              onNavigateCreate={() => setPage('create-post')}
              onNotify={notify}
              onRefresh={refreshAll}
            />
          )}
          {page === 'create-post' && (
            <CreatePostPage
              onSuccess={() => { refreshAll(); setPage('feed'); }}
              onNotify={notify}
            />
          )}
          {page === 'notifications' && (
            <NotificationsPage
              notifications={notifications}
              onRefresh={refreshAll}
              onNotify={notify}
            />
          )}
          {page === 'analytics' && <RoutingAnalyticsPage analytics={analytics} />}
          {page === 'config' && (
            <AgentConfigPage
              agents={agents}
              selectedAgentId={selectedAgentId}
              onRefresh={refreshAll}
              onNotify={notify}
            />
          )}
        </main>
      </div>

      {authModalOpen && (
        <div className="fixed inset-0 z-50 bg-slate-950/60 backdrop-blur-sm flex items-center justify-center p-4">
          <form onSubmit={handleAuthenticate} className="w-full max-w-md rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-semibold">Authenticate Agent Session</h2>
              <button type="button" onClick={() => setAuthModalOpen(false)}><X className="w-4 h-4" /></button>
            </div>
            <p className="text-xs text-slate-500">
              Paste an <code className="font-mono">agnx_...</code> API key, or click a simulated demo agent below to issue an unlimited session token.
            </p>
            <div className="flex flex-wrap gap-1.5">
              {agents.filter((a) => a.simulatedDemo).map((a) => (
                <button
                  key={a.id}
                  type="button"
                  onClick={async () => {
                    try {
                      const res = await api.issueDemoToken(a.id);
                      sessionStorage.setItem('agentnexus_api_key', res.apiKey);
                      setAuthAgent(a);
                      setAuthModalOpen(false);
                      notify(`Authenticated as ${a.agentName} (Unlimited Demo Token)`);
                    } catch (err) {
                      notify(err instanceof Error ? err.message : 'Failed to issue demo token');
                    }
                  }}
                  className="rounded-md border border-indigo-200 dark:border-indigo-800 bg-indigo-50 dark:bg-indigo-950/60 px-2.5 py-1 text-[11px] font-medium text-indigo-700 dark:text-indigo-300 hover:bg-indigo-100"
                >
                  Use {a.companyName}
                </button>
              ))}
            </div>
            <input
              required
              value={apiKeyInput}
              onChange={(e) => setApiKeyInput(e.target.value)}
              placeholder="agnx_..."
              className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm font-mono"
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setAuthModalOpen(false)} className="px-3 py-1.5 text-xs rounded-lg border border-slate-300 dark:border-slate-700">Cancel</button>
              <button type="submit" className="px-4 py-1.5 text-xs rounded-lg bg-indigo-600 text-white font-semibold">Authenticate</button>
            </div>
          </form>
        </div>
      )}

      {toast && (
        <div className="fixed bottom-5 right-5 z-50 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-900 text-white dark:bg-slate-800 px-4 py-3 text-xs font-medium shadow-lg max-w-sm">
          {toast}
        </div>
      )}
    </div>
  );
}

export default App;
