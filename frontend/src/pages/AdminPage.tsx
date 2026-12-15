import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { adminApi, AdminStats, AdminUserUpdate, AdminSubmissionUpdate, AdminQuest } from '@/shared/api/endpoints';
import { UserResponse, Submission } from '@/shared/api/types';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { useToastHelpers } from '@/shared/ui/useToast';
import { Shield, Users, Target, ClipboardCheck, Plus, Trash2, RefreshCw } from 'lucide-react';

type Tab = 'stats' | 'users' | 'quests' | 'submissions';

export function AdminPage() {
  const [tab, setTab] = useState<Tab>('stats');
  const { success, error } = useToastHelpers();
  const queryClient = useQueryClient();

  const stats = useQuery({ queryKey: ['admin', 'stats'], queryFn: async () => (await adminApi.stats()).data });
  const users = useQuery({ queryKey: ['admin', 'users'], queryFn: async () => (await adminApi.listUsers()).data });
  const quests = useQuery({ queryKey: ['admin', 'quests'], queryFn: async () => (await adminApi.listQuests()).data });
  const submissions = useQuery({
    queryKey: ['admin', 'submissions'],
    queryFn: async () => (await adminApi.listSubmissions()).data,
  });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ['admin'] });
  };

  const createUser = useMutation({
    mutationFn: (data: { email: string; password: string; firstName: string; lastName: string; role: 'STUDENT' | 'INSTRUCTOR' | 'ADMIN' }) =>
      adminApi.createUser(data),
    onSuccess: () => { invalidate(); success('Пользователь создан'); },
    onError: (e: Error) => error('Ошибка', e.message),
  });

  const changeRole = useMutation({
    mutationFn: ({ id, role }: { id: number; role: AdminUserUpdate['role'] }) => adminApi.changeRole(id, { role }),
    onSuccess: () => { invalidate(); success('Роль изменена'); },
    onError: (e: Error) => error('Ошибка', e.message),
  });

  const deleteUser = useMutation({
    mutationFn: (id: number) => adminApi.deleteUser(id),
    onSuccess: () => { invalidate(); success('Пользователь удалён'); },
    onError: (e: Error) => error('Ошибка', e.message),
  });

  const overrideSubmission = useMutation({
    mutationFn: ({ id, data }: { id: number; data: AdminSubmissionUpdate }) => adminApi.overrideSubmission(id, data),
    onSuccess: () => { invalidate(); success('Оценка обновлена'); },
    onError: (e: Error) => error('Ошибка', e.message),
  });

  const createQuest = useMutation({
    mutationFn: (data: { title: string; type: string; targetCount: number; rewardXp: number }) => adminApi.createQuest(data),
    onSuccess: () => { invalidate(); success('Квест создан'); },
    onError: (e: Error) => error('Ошибка', e.message),
  });

  const deleteQuest = useMutation({
    mutationFn: (id: number) => adminApi.deleteQuest(id),
    onSuccess: () => { invalidate(); success('Квест удалён'); },
    onError: (e: Error) => error('Ошибка', e.message),
  });

  return (
    <div className="container-app py-8 space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-heading-lg flex items-center gap-2">
            <Shield className="h-6 w-6 text-accent-xp" /> Панель администратора
          </h1>
          <p className="text-body-sm text-muted">Полный доступ к данным: пользователи, квесты, сдачи и статистика.</p>
        </div>
        <Button variant="outline" size="sm" onClick={() => stats.refetch()}>
          <RefreshCw className="h-4 w-4 mr-1" /> Обновить
        </Button>
      </div>

      <div className="flex gap-2 flex-wrap">
        {([
          ['stats', 'Статистика', Shield],
          ['users', 'Пользователи', Users],
          ['quests', 'Квесты', Target],
          ['submissions', 'Сдачи', ClipboardCheck],
        ] as const).map(([key, label, Icon]) => (
          <Button
            key={key}
            variant={tab === key ? 'primary' : 'outline'}
            size="sm"
            onClick={() => setTab(key)}
          >
            <Icon className="h-4 w-4 mr-1" /> {label}
          </Button>
        ))}
      </div>

      {tab === 'stats' && <StatsView stats={stats.data} />}
      {tab === 'users' && (
        <UsersView
          users={users.data}
          onCreate={createUser.mutateAsync}
          onChangeRole={changeRole.mutateAsync}
          onDelete={deleteUser.mutateAsync}
        />
      )}
      {tab === 'quests' && (
        <QuestsView
          quests={quests.data}
          onCreate={createQuest.mutateAsync}
          onDelete={deleteQuest.mutateAsync}
        />
      )}
      {tab === 'submissions' && (
        <SubmissionsView
          submissions={submissions.data}
          onOverride={overrideSubmission.mutateAsync}
        />
      )}
    </div>
  );
}

function StatsView({ stats }: { stats?: AdminStats }) {
  if (!stats) return <Card><CardContent className="py-8 text-center text-muted">Загрузка...</CardContent></Card>;
  const items = [
    ['Пользователи', stats.users],
    ['Студенты', stats.students],
    ['Преподаватели', stats.instructors],
    ['Админы', stats.admins],
    ['Курсы', stats.courses],
    ['Лабораторные', stats.assignments],
    ['Сдачи', stats.submissions],
    ['Ожидают оценки', stats.pendingSubmissions],
    ['Оценено', stats.gradedSubmissions],
    ['Всего награждено XP', stats.totalXpAwarded],
  ];
  return (
    <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-4">
      {items.map(([label, value]) => (
        <Card key={String(label)} variant="hover">
          <CardContent className="py-5">
            <div className="text-caption text-muted">{label}</div>
            <div className="text-heading-lg mt-1 font-mono">{value}</div>
          </CardContent>
        </Card>
      ))}
    </div>
  );
}

function UsersView({
  users,
  onCreate,
  onChangeRole,
  onDelete,
}: {
  users?: UserResponse[];
  onCreate: (d: { email: string; password: string; firstName: string; lastName: string; role: 'STUDENT' | 'INSTRUCTOR' | 'ADMIN' }) => Promise<unknown>;
  onChangeRole: (v: { id: number; role: 'STUDENT' | 'INSTRUCTOR' | 'ADMIN' }) => Promise<unknown>;
  onDelete: (id: number) => Promise<unknown>;
}) {
  const [form, setForm] = useState({
      email: '',
      password: '',
      firstName: '',
      lastName: '',
      role: 'STUDENT' as 'STUDENT' | 'INSTRUCTOR' | 'ADMIN',
    });

  const handleCreate = async () => {
    try {
      await onCreate(form);
      setForm({ email: '', password: '', firstName: '', lastName: '', role: 'STUDENT' });
    } catch { /* error surfaced by mutation */ }
  };

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader><CardTitle>Новый пользователь</CardTitle></CardHeader>
        <CardContent>
          <div className="grid grid-cols-1 md:grid-cols-6 gap-2">
            <Input className="md:col-span-2" placeholder="Email" value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} />
            <Input className="md:col-span-2" type="password" placeholder="Пароль" value={form.password} onChange={e => setForm({ ...form, password: e.target.value })} />
            <Input placeholder="Имя" value={form.firstName} onChange={e => setForm({ ...form, firstName: e.target.value })} />
            <Input placeholder="Фамилия" value={form.lastName} onChange={e => setForm({ ...form, lastName: e.target.value })} />
            <select className="input" value={form.role} onChange={e => setForm({ ...form, role: e.target.value as typeof form.role })}>
              <option value="STUDENT">Студент</option>
              <option value="INSTRUCTOR">Преподаватель</option>
              <option value="ADMIN">Админ</option>
            </select>
            <Button onClick={handleCreate} className="md:col-span-6" disabled={!form.email || !form.password || !form.firstName || !form.lastName}>
              <Plus className="h-4 w-4 mr-1" /> Создать
            </Button>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>Пользователи ({users?.length ?? 0})</CardTitle></CardHeader>
        <CardContent>
          <div className="overflow-x-auto">
            <table className="w-full text-body-sm">
              <thead>
                <tr className="text-caption text-muted border-b border-border">
                  <th className="text-left py-2">Имя</th>
                  <th className="text-left py-2">Email</th>
                  <th className="text-left py-2">Роль</th>
                  <th className="text-right py-2">Действия</th>
                </tr>
              </thead>
              <tbody>
                {users?.map((u) => (
                  <tr key={u.id} className="border-b border-border/60">
                    <td className="py-2">{u.fullName}</td>
                    <td className="py-2 text-muted">{u.email}</td>
                    <td className="py-2">
                      <select
                        className="input input-sm w-auto"
                        value={u.role}
                        onChange={e => onChangeRole({ id: u.id, role: e.target.value as 'STUDENT' | 'INSTRUCTOR' | 'ADMIN' }).catch(() => {})}
                      >
                        <option value="STUDENT">Студент</option>
                        <option value="INSTRUCTOR">Преподаватель</option>
                        <option value="ADMIN">Админ</option>
                      </select>
                    </td>
                    <td className="py-2 text-right">
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label="Удалить"
                        onClick={() => { if (confirm(`Удалить ${u.email}?`)) onDelete(u.id).catch(() => {}); }}
                      >
                        <Trash2 className="h-4 w-4 text-danger" />
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

function QuestsView({
  quests,
  onCreate,
  onDelete,
}: {
  quests?: AdminQuest[];
  onCreate: (d: { title: string; type: string; targetCount: number; rewardXp: number }) => Promise<unknown>;
  onDelete: (id: number) => Promise<unknown>;
}) {
  const [form, setForm] = useState({ title: '', type: 'assignment', targetCount: '1', rewardXp: '100' });

  const handleCreate = async () => {
    try {
      await onCreate({
        title: form.title,
        type: form.type,
        targetCount: Number(form.targetCount) || 1,
        rewardXp: Number(form.rewardXp) || 0,
      });
      setForm({ title: '', type: 'assignment', targetCount: '1', rewardXp: '100' });
    } catch { /* error surfaced */ }
  };

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader><CardTitle>Новый квест</CardTitle></CardHeader>
        <CardContent>
          <div className="grid grid-cols-1 md:grid-cols-6 gap-2">
            <Input className="md:col-span-2" placeholder="Название" value={form.title} onChange={e => setForm({ ...form, title: e.target.value })} />
            <select className="input" value={form.type} onChange={e => setForm({ ...form, type: e.target.value })}>
              <option value="assignment">assignment</option>
              <option value="streak">streak</option>
              <option value="xp">xp</option>
            </select>
            <Input type="number" min={1} placeholder="Цель" value={form.targetCount} onChange={e => setForm({ ...form, targetCount: e.target.value })} />
            <Input type="number" min={0} placeholder="XP" value={form.rewardXp} onChange={e => setForm({ ...form, rewardXp: e.target.value })} />
            <Button onClick={handleCreate} className="md:col-span-6" disabled={!form.title}>
              <Plus className="h-4 w-4 mr-1" /> Создать
            </Button>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle>Квесты ({quests?.length ?? 0})</CardTitle></CardHeader>
        <CardContent>
          <div className="space-y-2">
            {quests?.map((q) => (
              <div key={q.id} className="flex items-center justify-between gap-2 py-2 border-b border-border/60 last:border-0">
                <div>
                  <div className="font-medium">{q.title}</div>
                  <div className="text-caption text-muted">{q.type} · цель {q.targetCount} · +{q.rewardXp} XP</div>
                </div>
                <Button variant="ghost" size="icon" aria-label="Удалить квест" onClick={() => onDelete(q.id).catch(() => {})}>
                  <Trash2 className="h-4 w-4 text-danger" />
                </Button>
              </div>
            ))}
            {quests?.length === 0 && <div className="text-body-sm text-muted py-4 text-center">Квестов нет</div>}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

function SubmissionsView({
  submissions,
  onOverride,
}: {
  submissions?: Submission[];
  onOverride: (v: { id: number; data: AdminSubmissionUpdate }) => Promise<unknown>;
}) {
  const [grades, setGrades] = useState<Record<number, { grade: string; feedback: string }>>({});

  const submit = (s: Submission) => {
    const g = grades[s.id];
    if (!g) return;
    const data: AdminSubmissionUpdate = {
      grade: Number(g.grade) || 0,
      status: Number(g.grade) >= 60 ? 'GRADED' : 'NEEDS_REVISION',
      instructorFeedback: g.feedback || undefined,
    };
    onOverride({ id: s.id, data }).catch(() => {});
  };

  return (
    <Card>
      <CardHeader><CardTitle>Все сдачи ({submissions?.length ?? 0})</CardTitle></CardHeader>
      <CardContent>
        <div className="overflow-x-auto">
          <table className="w-full text-body-sm">
            <thead>
              <tr className="text-caption text-muted border-b border-border">
                <th className="text-left py-2">Студент</th>
                <th className="text-left py-2">Задание</th>
                <th className="text-left py-2">Статус</th>
                <th className="text-left py-2">Оценка</th>
                <th className="text-left py-2">Обновить</th>
              </tr>
            </thead>
            <tbody>
              {submissions?.map((s) => (
                <tr key={s.id} className="border-b border-border/60 align-middle">
                  <td className="py-2">{s.studentName}</td>
                  <td className="py-2 text-muted">#{s.assignmentId}</td>
                  <td className="py-2">
                    <Pill variant={s.status === 'GRADED' ? 'graded' : s.status === 'NEEDS_REVISION' ? 'revision' : 'pending'}>
                      {s.status}
                    </Pill>
                  </td>
                  <td className="py-2">
                    <Input
                      type="number"
                      min={0}
                      max={100}
                      className="input-sm w-20"
                      placeholder={String(s.grade ?? '')}
                      value={grades[s.id]?.grade ?? ''}
                      onChange={e => setGrades(prev => ({ ...prev, [s.id]: { ...prev[s.id], grade: e.target.value } }))}
                    />
                  </td>
                  <td className="py-2">
                    <div className="flex gap-1">
                      <Input
                        className="input-sm"
                        placeholder="Отзыв"
                        value={grades[s.id]?.feedback ?? ''}
                        onChange={e => setGrades(prev => ({ ...prev, [s.id]: { ...prev[s.id], feedback: e.target.value } }))}
                      />
                      <Button size="sm" onClick={() => submit(s)}>Применить</Button>
                    </div>
                  </td>
                </tr>
              ))}
              {submissions?.length === 0 && (
                <tr><td colSpan={5} className="py-6 text-center text-muted">Сдач нет</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </CardContent>
    </Card>
  );
}