import { useState, useCallback } from 'react';
import { Search, Clock, Loader2, AlertTriangle, XCircle, CheckCircle, FileText, ClipboardCheck } from 'lucide-react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { assignmentsApi, submissionsApi } from '@/shared/api/endpoints';
import { useToastHelpers } from '@/shared/ui/useToast';
import type { Submission } from '@/shared/api/types';

type Tab = 'labs' | 'queue';

const pillVariant = (status?: string | null) => {
  switch (status) {
    case 'PENDING': return 'pending';
    case 'GRADED': return 'graded';
    case 'NEEDS_REVISION': return 'revision';
    default: return 'pending';
  }
};

export function InstructorPage() {
  const [activeTab, setActiveTab] = useState<Tab>('queue');
  const [search, setSearch] = useState('');
  const [grading, setGrading] = useState<Submission | null>(null);
  const [grade, setGrade] = useState<number>(0);
  const [xp, setXp] = useState<number>(0);
  const [status, setStatus] = useState<'GRADED' | 'NEEDS_REVISION'>('GRADED');
  const [feedback, setFeedback] = useState('');
  const [maxXp, setMaxXp] = useState<number>(0);
  const queryClient = useQueryClient();
  const { success, error: toastError } = useToastHelpers();

  const { data: assignments, isLoading: loadingAssignments, error: assignmentsError, refetch: refetchAssignments } = useQuery({
    queryKey: ['assignments', 'instructor'],
    queryFn: async () => (await assignmentsApi.list()).data.content,
    staleTime: 60_000,
  });

  const { data: queue, isLoading: loadingQueue, error: queueError, refetch: refetchQueue } = useQuery({
    queryKey: ['submissions', 'pending'],
    queryFn: async () => (await submissionsApi.pending()).data.content,
    staleTime: 30_000,
  });

  const openGrade = useCallback(async (sub: Submission) => {
    setGrading(sub);
    setGrade(0);
    setXp(0);
    setStatus('GRADED');
    setFeedback('');
    try {
      const res = await assignmentsApi.get(sub.assignmentId);
      setMaxXp(res.data.maxXp ?? 0);
    } catch {
      setMaxXp(0);
    }
  }, []);

  const submitGrade = useCallback(async () => {
    if (!grading) return;
    try {
      await submissionsApi.grade(grading.id, {
        grade, xpAwarded: xp, status, instructorFeedback: feedback || undefined,
      });
      await queryClient.invalidateQueries({ queryKey: ['submissions', 'pending'] });
      await queryClient.invalidateQueries({ queryKey: ['assignments'] });
      success('Успешно', 'Оценка выставлена');
      setGrading(null);
      refetchQueue();
    } catch (e) {
      toastError('Ошибка', e instanceof Error ? e.message : 'Не удалось выставить оценку');
    }
  }, [grading, grade, xp, status, feedback, queryClient, success, toastError, refetchQueue]);

  const labs = (assignments ?? []).filter(a => {
    const q = search.toLowerCase();
    return !q || a.title.toLowerCase().includes(q) || a.courseName.toLowerCase().includes(q);
  });

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-display-md font-bold">Панель преподавателя</h1>
          <p className="text-body text-muted mt-1">Управляй лабами и проверяй сдачи</p>
        </div>
        <Button variant="outline" onClick={() => { refetchAssignments(); refetchQueue(); }}>
          {loadingQueue || loadingAssignments ? <Loader2 className="h-4 w-4 animate-spin" /> : 'Обновить'}
        </Button>
      </div>

      <div className="tabs-list" role="tablist">
        <button role="tab" aria-selected={activeTab === 'labs'} onClick={() => setActiveTab('labs')} className="tabs-trigger">
          <FileText className="h-4 w-4 mr-2" /> Лабораторные ({labs.length})
        </button>
        <button role="tab" aria-selected={activeTab === 'queue'} onClick={() => setActiveTab('queue')} className="tabs-trigger">
          <Clock className="h-4 w-4 mr-2" /> Очередь ({queue?.length ?? 0})
        </button>
      </div>

      {assignmentsError && (
        <Card><CardContent className="p-6 text-center">
          <AlertTriangle className="mx-auto mb-2 h-8 w-8 text-danger" />
          <p className="text-body">Не удалось загрузить лабораторные.</p>
        </CardContent></Card>
      )}

      {activeTab === 'labs' && (
        <div className="space-y-4">
          <Card>
            <CardContent className="p-4">
              <div className="flex flex-col sm:flex-row gap-4">
                <div className="relative flex-1">
                  <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-5 w-5 text-muted" />
                  <input type="text" placeholder="Поиск по названию или курсу..." value={search}
                    onChange={e => setSearch(e.target.value)} className="input pl-10" />
                </div>
              </div>
            </CardContent>
          </Card>
          {loadingAssignments ? (
            <div className="flex justify-center py-12"><Loader2 className="h-8 w-8 animate-spin text-accent-xp" /></div>
          ) : labs.length === 0 ? (
            <Card><CardContent className="p-8 text-center">
              <p className="text-body text-muted">У вас пока нет лабораторных.</p>
            </CardContent></Card>
          ) : (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {labs.map(lab => (
                <Card key={lab.id} variant="hover">
                  <CardContent className="p-5">
                    <div className="flex items-start justify-between gap-3 mb-3">
                      <div className="flex-1 min-w-0">
                        <h3 className="font-medium truncate">{lab.title}</h3>
                        <p className="text-body-sm text-muted mt-0.5">{lab.courseName}</p>
                      </div>
                      <Badge variant="xp">+{lab.maxXp} XP</Badge>
                    </div>
                    <div className="flex flex-wrap items-center gap-2 mb-3">
                      <Pill variant={pillVariant(lab.submissionStatus)}>
                        {lab.submissionStatus ?? 'НЕ СДАНО'}
                      </Pill>
                      {lab.deadline && (
                        <span className="flex items-center gap-1 text-body-sm text-muted">
                          <Clock className="h-3.5 w-3.5" /> {new Date(lab.deadline).toLocaleDateString('ru-RU')}
                        </span>
                      )}
                    </div>
                    <div className="flex items-center justify-between pt-3 border-t border-border">
                      <span className="text-body-sm text-muted">Макс. XP: {lab.maxXp}</span>
                      <Button size="sm" asChild variant="outline">
                        <a href={`/assignments/${lab.id}`}>Открыть</a>
                      </Button>
                    </div>
                  </CardContent>
                </Card>
              ))}
            </div>
          )}
        </div>
      )}

      {activeTab === 'queue' && (
        <div className="space-y-4">
          {queueError && (
            <Card><CardContent className="p-6 text-center">
              <XCircle className="mx-auto mb-2 h-8 w-8 text-danger" />
              <p className="text-body">Не удалось загрузить очередь.</p>
            </CardContent></Card>
          )}
          {loadingQueue ? (
            <div className="flex justify-center py-12"><Loader2 className="h-8 w-8 animate-spin text-accent-xp" /></div>
          ) : !queue || queue.length === 0 ? (
            <Card><CardContent className="p-8 text-center">
              <CheckCircle className="mx-auto mb-2 h-8 w-8 text-success" />
              <p className="text-body text-muted">Очередь пуста — нет работ на проверке.</p>
            </CardContent></Card>
          ) : (
            <Card>
              <CardHeader><CardTitle>Очередь проверки</CardTitle></CardHeader>
              <CardContent>
                <div className="space-y-3">
                  {queue.map(item => (
                    <div key={item.id} className="flex items-center justify-between gap-4 p-4 rounded-xl bg-card border border-border">
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-3 mb-1">
                          <span className="font-medium truncate">{item.studentName}</span>
                          <Pill variant={pillVariant(item.status)}>{item.status}</Pill>
                        </div>
                        <p className="text-body-sm text-muted truncate">
                          Задание #{item.assignmentId} • Попытка #{item.attemptNumber} •{' '}
                          {new Date(item.submittedAt).toLocaleString('ru-RU')}
                        </p>
                      </div>
                      <Button size="sm" onClick={() => openGrade(item)}>
                        <ClipboardCheck className="h-4 w-4 mr-1" /> Оценить
                      </Button>
                    </div>
                  ))}
                </div>
              </CardContent>
            </Card>
          )}
        </div>
      )}

      {grading && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <Card className="w-full max-w-md">
            <CardHeader>
              <CardTitle>Оценка сдачи</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <div>
                <p className="text-body-sm font-medium">{grading.studentName}</p>
                <p className="text-caption text-muted">Задание #{grading.assignmentId} • Попытка #{grading.attemptNumber}</p>
              </div>
              <div className="grid grid-cols-2 gap-4">
                <Input label="Оценка" type="number" min={0} max={100} value={grade || ''}
                  onChange={e => setGrade(Number(e.target.value))} />
                <Input label={`XP (макс. ${maxXp})`} type="number" min={0} max={maxXp} value={xp || ''}
                  onChange={e => setXp(Number(e.target.value))} />
              </div>
              <label className="label">Результат</label>
              <select className="input w-full" value={status} onChange={e => {
                const value = e.target.value;
                if (value === 'GRADED' || value === 'NEEDS_REVISION') setStatus(value);
              }}>
                <option value="GRADED">Зачтено</option>
                <option value="NEEDS_REVISION">На доработку</option>
              </select>
              <div className="w-full">
                <label className="label">Фидбек</label>
                <textarea className="input min-h-[80px] p-2" value={feedback}
                  onChange={e => setFeedback(e.target.value)} placeholder="Комментарий студенту..." />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <Button variant="ghost" onClick={() => setGrading(null)}>Отмена</Button>
                <Button onClick={submitGrade}>Выставить</Button>
              </div>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  );
}