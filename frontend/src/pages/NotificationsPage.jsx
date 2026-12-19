import React, { useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { formatDateTime } from '../utils/format';

export default function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = () => {
    apiClient.get('/notifications')
      .then((res) => {
        setUnreadCount(res.data.data.unreadCount);
        setItems(res.data.data.notifications.content || []);
      })
      .catch((err) => setError(extractError(err, 'Failed to fetch notifications')))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const markRead = async (id) => {
    await apiClient.patch(`/notifications/${id}/read`);
    load();
  };

  const markAllRead = async () => {
    await apiClient.patch('/notifications/read-all');
    load();
  };

  return (
    <AppLayout unreadCount={unreadCount}>
      <div className="max-w-3xl mx-auto space-y-5">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="rounded-xl bg-blue-50 p-2.5 text-bank-blue dark:bg-blue-500/15 dark:text-blue-300"><Bell className="h-5 w-5" /></div>
            <div>
              <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white">Notifications</h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">{unreadCount} unread security & transaction alerts</p>
            </div>
          </div>
          {unreadCount > 0 && (
            <button onClick={markAllRead} className="btn-secondary text-xs">
              <CheckCheck className="h-4 w-4" /> Mark All Read
            </button>
          )}
        </div>

        {error && <div className="card border-rose-200 bg-rose-50 text-sm text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/15 dark:text-rose-300">{error}</div>}

        <div className="space-y-3">
          {loading ? (
            <div className="card py-10 text-center text-sm text-slate-400 dark:text-slate-500">Loading notifications...</div>
          ) : items.length === 0 ? (
            <div className="card py-10 text-center text-sm text-slate-400 dark:text-slate-500">You have no notifications.</div>
          ) : items.map((n) => (
            <div
              key={n.id}
              className={`card flex items-start justify-between gap-4 p-4 ${n.read ? 'bg-white dark:bg-slate-900' : 'border-blue-300 bg-blue-50/40 dark:border-blue-500/40 dark:bg-blue-500/10'}`}
            >
              <div>
                <div className="flex items-center gap-2">
                  <span className="rounded-md bg-slate-100 px-2 py-0.5 text-[10px] font-bold text-slate-700 dark:bg-slate-800 dark:text-slate-300">{n.category}</span>
                  {!n.read && <span className="h-2 w-2 rounded-full bg-bank-royal dark:bg-blue-400" />}
                </div>
                <p className="mt-1.5 text-sm font-bold text-slate-900 dark:text-white">{n.title}</p>
                <p className="mt-0.5 text-xs text-slate-600 dark:text-slate-300">{n.message}</p>
                <p className="mt-1.5 text-[10px] text-slate-400 dark:text-slate-500">{formatDateTime(n.createdAt)}</p>
              </div>
              {!n.read && (
                <button onClick={() => markRead(n.id)} className="btn-secondary py-1.5 px-3 text-xs whitespace-nowrap">
                  Mark Read
                </button>
              )}
            </div>
          ))}
        </div>
      </div>
    </AppLayout>
  );
}
