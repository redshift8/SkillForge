import { LayoutDashboard, Flame, Target, Trophy, Clock, TrendingUp, Github } from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { Button } from '@/shared/ui/Button';
import { useAuthStore } from '@/features/auth/authStore';
import { clsx } from 'clsx';

const stats = [
  { label: 'Уровень', value: '5', icon: TrendingUp, color: 'text-accent-level' },
  { label: 'XP', value: '1,240', icon: Trophy, color: 'text-accent-xp' },
  { label: 'Стрик', value: '12 дней', icon: Flame, color: 'text-streak' },
  { label: 'Рейтинг', value: '#3', icon: Trophy, color: 'text-muted' },
];

const activeQuests = [
  { id: 1, title: 'Ежедневный вход', progress: 1, max: 1, xp: 50, done: true },
  { id: 2, title: 'Сдать 2 лабы на неделе', progress: 1, max: 2, xp: 200, done: false },
  { id: 3, title: 'Получить оценку "Отлично"', progress: 0, max: 1, xp: 300, done: false },
];

const priorityAssignments = [
  { id: 1, title: 'Лаб 3: REST API', course: 'Backend Dev', deadline: '2025-01-20', status: 'PENDING', xp: 150 },
  { id: 2, title: 'Лаб 1: React Basics', course: 'Frontend', deadline: '2025-01-18', status: 'NEEDS_REVISION', xp: 100 },
];

const recentActivity = [
  { id: 1, text: '+150 XP за сдачу Лаб 2', time: '2ч назад' },
  { id: 2, text: 'Бейдж "Первая сдача"', time: '1 день назад' },
  { id: 3, text: 'Достигнут 5 уровень!', time: '3 дня назад' },
];

export function DashboardPage() {
  const { user } = useAuthStore();

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-display-md font-bold">Привет, {user?.fullName?.split(' ')[0] || 'Студент'}!</h1>
          <p className="text-body text-muted mt-1">Твоя статистика за сегодня</p>
        </div>
        <Button variant="outline" size="sm"><Github className="h-4 w-4" /> Синхронизировать с GitHub</Button>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {stats.map((s, i) => (
          <Card key={i} variant="hover">
            <div className="flex items-center justify-between">
              <div><p className="text-caption text-muted">{s.label}</p><p className="text-display-sm font-bold font-mono">{s.value}</p></div>
              <div className={clsx('p-3 rounded-xl bg-accent-xp/10', s.color)}><s.icon className="h-6 w-6" /></div>
            </div>
          </Card>
        ))}
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="lg:col-span-2 space-y-6">
          <Card>
            <CardHeader><CardTitle className="flex items-center gap-2"><Target className="h-5 w-5 text-streak" /> Активные квесты</CardTitle></CardHeader>
            <CardContent>
              <div className="space-y-4">
                {activeQuests.map((q) => (
                  <div key={q.id} className="flex items-center gap-4 p-4 rounded-xl bg-card border border-border">
                    <div className="flex-1"><div className="flex items-center justify-between mb-1"><span className="font-medium">{q.title}</span><Badge variant="xp">+{q.xp} XP</Badge></div>
                      <ProgressBar value={q.progress} max={q.max} variant="xp" showLabel /></div>
                    {q.done && <Badge variant="success">Выполнено</Badge>}
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
          <Card>
            <CardHeader className="flex items-center justify-between"><CardTitle className="flex items-center gap-2"><LayoutDashboard className="h-5 w-5" /> Приоритетные задания</CardTitle>
              <Button variant="ghost" size="sm" asChild><a href="/assignments">Все задания</a></Button></CardHeader>
            <CardContent>
              <div className="space-y-3">
                {priorityAssignments.map((a) => (
                  <div key={a.id} className="flex items-center gap-4 p-4 rounded-xl bg-card border border-border">
                    <div className="flex-1"><div className="flex items-center gap-2 mb-1"><span className="font-medium truncate">{a.title}</span><Pill variant={a.status.toLowerCase() as any}>{a.status}</Pill></div>
                      <p className="text-body-sm text-muted">{a.course} • Дедлайн: {a.deadline}</p></div>
                    <Badge variant="xp">+{a.xp} XP</Badge>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
        </div>
        <div className="space-y-6">
          <Card>
            <CardHeader><CardTitle className="flex items-center gap-2"><Clock className="h-5 w-5 text-streak" /> Активность</CardTitle></CardHeader>
            <CardContent>
              <div className="space-y-3">
                {recentActivity.map((a) => (
                  <div key={a.id} className="flex items-start gap-3 p-3 rounded-lg hover:bg-border/50">
                    <div className="flex-shrink-0 w-8 h-8 rounded-full bg-accent-xp/10 flex items-center justify-center"><Trophy className="h-4 w-4 text-accent-xp" /></div>
                    <div><p className="text-body-sm">{a.text}</p><p className="text-caption text-muted">{a.time}</p></div>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
          <Card variant="hover"><CardContent className="text-center py-8">
            <p className="text-body text-muted mb-4">Хочешь увидеть прогресс в деталях?</p>
            <Button asChild><a href="/profile">Открыть профиль</a></Button>
          </CardContent></Card>
        </div>
      </div>
    </div>
  );
}