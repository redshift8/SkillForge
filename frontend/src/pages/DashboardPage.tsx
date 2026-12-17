import { LayoutDashboard, Flame, Target, Trophy, Clock, TrendingUp, Github, Loader2 } from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { Button } from '@/shared/ui/Button';
import { useAuthStore } from '@/features/auth/authStore';
import { useStudentDashboard, useInstructorDashboard } from '@/features/dashboard/hooks';
import { clsx } from 'clsx';

type PillVariant = 'pending' | 'graded' | 'revision' | 'draft';

const statusPillVariant = (status: string): PillVariant => {
  switch (status) {
    case 'GRADED': return 'graded';
    case 'NEEDS_REVISION': return 'revision';
    default: return 'pending';
  }
};

const readString = (value: unknown): string | undefined =>
  typeof value === 'string' ? value : undefined;

export function DashboardPage() {
  const { user } = useAuthStore();
  // Instructors get the instructor dashboard; students the student one. 403-safe either way.
  const useInstructor = user?.role === 'INSTRUCTOR';
  const studentQuery = useStudentDashboard(!useInstructor);
  const instructorQuery = useInstructorDashboard(useInstructor);
  const { data: dashboard, isLoading, error, refetch } = useInstructor ? instructorQuery : studentQuery;

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="flex flex-col items-center gap-4">
          <Loader2 className="animate-spin h-10 w-10 text-accent-xp" />
          <p className="text-body text-muted">Загрузка дашборда...</p>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <Card variant="hover" className="max-w-md">
          <CardContent className="p-6 text-center">
            <Trophy className="mx-auto mb-4 h-12 w-12 text-danger" />
            <h3 className="text-heading-md mb-2">Ошибка загрузки</h3>
            <p className="text-body text-muted mb-4">{error.message || 'Не удалось загрузить данные дашборда'}</p>
            <Button onClick={() => refetch()} size="lg">
              <Loader2 className="mr-2 h-4 w-4" /> Попробовать снова
            </Button>
          </CardContent>
        </Card>
      </div>
    );
  }

  const stats = [
    { label: 'Уровень', value: dashboard?.user?.profile?.level?.toString() || '1', icon: TrendingUp, color: 'text-accent-level' },
    { label: 'XP', value: dashboard?.user?.profile?.currentXp?.toLocaleString() || '0', icon: Trophy, color: 'text-accent-xp' },
    { label: 'Стрик', value: `${dashboard?.user?.profile?.streakDays || 0} дней`, icon: Flame, color: 'text-streak' },
    { label: 'Рейтинг', value: '#—', icon: Trophy, color: 'text-muted' },
  ];

  const activeQuests = dashboard?.activeQuests?.map((q) => ({
    id: q.id,
    title: q.title,
    progress: q.currentProgress,
    max: q.targetCount,
    xp: q.rewardXp,
    done: q.isCompleted,
  })) || [];

  const priorityAssignments = dashboard?.assignments?.slice(0, 3).map((a) => ({
    id: a.id,
    title: a.title,
    course: a.courseName,
    deadline: a.deadline,
    status: a.submissionStatus || 'PENDING',
    xp: a.maxXp,
  })) || [];

  const recentActivity = dashboard?.recentActivity?.map((a, i: number) => {
    const createdAt = readString(a.createdAt);
    return {
      id: i,
      text: `${readString(a.activityType) ?? '—'}: ${readString(a.details) ?? ''}`,
      time: createdAt ? new Date(createdAt).toLocaleString('ru-RU') : '',
    };
  }) || [];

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
                    <div className="flex-1"><div className="flex items-center gap-2 mb-1"><span className="font-medium truncate">{a.title}</span><Pill variant={statusPillVariant(a.status)}>{a.status}</Pill></div>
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