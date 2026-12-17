import { useParams, Link } from 'react-router-dom';
import { Github, ArrowLeft, Clock, AlertCircle, Loader2, CheckCircle } from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import { useAssignment, useSubmitAssignment, useUpdateJudgeConfig } from '@/features/assignments/hooks';
import { useAuthStore } from '@/features/auth/authStore';
import { useToastHelpers } from '@/shared/ui/useToast';
import { useQueryClient } from '@tanstack/react-query';
import { CourseStudentsCard } from '@/features/enrollment/CourseStudentsCard';
import { useState, useEffect, type FormEvent } from 'react';
import { clsx } from 'clsx';
import type { JudgeTestResult } from '@/shared/api/types';

const mapStatusToPill = (status?: string | null) => {
  switch (status) {
    case 'GRADED':
      return 'graded';
    case 'NEEDS_REVISION':
      return 'revision';
    case 'PENDING':
      return 'pending';
    default:
      return 'pending';
  }
};

const statusLabel = (status?: string | null) => status ?? 'НЕ СДАНО';

const truncate = (s: string) => (s.length > 200 ? `${s.slice(0, 200)}…` : s);

export function AssignmentDetailPage() {
  const { id } = useParams<{ id: string }>();
  const assignmentId = Number(id);
  const { user } = useAuthStore();
  const queryClient = useQueryClient();
  const { success, error: showError } = useToastHelpers();

  const { data: assignment, isLoading, error } = useAssignment(assignmentId);
  const submitMutation = useSubmitAssignment();
  const [repo, setRepo] = useState('');
  const [demo, setDemo] = useState('');
  const [comment, setComment] = useState('');
  const [code, setCode] = useState('');
  const [judgeResult, setJudgeResult] = useState<{ passed: number; total: number; results: JudgeTestResult[] } | null>(null);
  const updateJudge = useUpdateJudgeConfig(assignmentId);
  const [jcStarter, setJcStarter] = useState('');
  const [jcTests, setJcTests] = useState<{ inputData: string; expectedOutput: string; isHidden: boolean }[]>([]);

  const submissions = assignment?.submissions ?? [];
  const latest = submissions.length > 0 ? submissions[submissions.length - 1] : null;
  const canSubmit = user?.role === 'STUDENT' && !submitMutation.isPending;
  const hasTests = (assignment?.testCases?.length ?? 0) > 0;

  useEffect(() => {
    if (assignment) {
      setCode(latest?.code ?? assignment.starterCode ?? '');
      setJudgeResult(null);
      setJcStarter(assignment.starterCode ?? '');
      setJcTests((assignment.testCases ?? []).map((t) => ({
        inputData: t.inputData ?? '',
        expectedOutput: t.expectedOutput,
        isHidden: t.isHidden,
      })));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [assignment?.id]);

  const onSaveJudge = (e: FormEvent) => {
    e.preventDefault();
    updateJudge.mutate({
      starterCode: jcStarter || null,
      testCases: jcTests.map((t, i) => ({
        inputData: t.inputData || null,
        expectedOutput: t.expectedOutput,
        orderIndex: i,
        isHidden: t.isHidden,
      })),
    });
  };

  const onSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!assignment) return;
    try {
      const res = await submitMutation.mutateAsync({
        assignmentId: assignment.id,
        studentComment: repo || comment,
        code: hasTests ? code : undefined,
        attachments: demo
          ? [{ artifactType: 'DEMO', url: demo }]
          : [],
      });
      setRepo('');
      setDemo('');
      setComment('');
      const j = res.data;
      if (j.judgePassed != null && j.judgeTotal != null) {
        setJudgeResult({ passed: j.judgePassed, total: j.judgeTotal, results: j.judgeResults ?? [] });
        success('Автопроверка', `Пройдено ${j.judgePassed} из ${j.judgeTotal} тестов, +${j.xpAwarded ?? 0} XP`);
      } else {
        setJudgeResult(null);
        success('Отправлено', 'Работа отправлена на проверку');
      }
      await queryClient.invalidateQueries({ queryKey: ['assignment', assignment.id] });
      await queryClient.invalidateQueries({ queryKey: ['assignments'] });
    } catch (err) {
      showError('Ошибка отправки', err instanceof Error ? err.message : 'Не удалось отправить работу');
    }
  };

  if (isLoading) {
    return (
      <div className="max-w-4xl space-y-6 animate-in">
        <SkeletonBlock className="h-8 w-40" />
        <SkeletonBlock className="h-10 w-2/3" />
        <SkeletonBlock className="h-40 w-full" />
      </div>
    );
  }

  if (error || !assignment) {
    return (
      <div className="max-w-4xl animate-in">
        <Link to="/assignments" className="inline-flex items-center gap-2 text-body text-muted hover:text-foreground mb-4">
          <ArrowLeft className="h-4 w-4" /> Назад
        </Link>
        <Card variant="hover">
          <CardContent className="p-6 text-center">
            <AlertCircle className="mx-auto mb-4 h-10 w-10 text-danger" />
            <h3 className="font-medium mb-1">Задание не найдено</h3>
            <p className="text-body-sm text-muted mb-4">
              {error instanceof Error ? error.message : 'Задание может быть удалено'}
            </p>
            <Button asChild><a href="/assignments">К списку работ</a></Button>
          </CardContent>
        </Card>
      </div>
    );
  }

  const deadline = assignment.deadline ? new Date(assignment.deadline) : null;
  const isOverdue = deadline && deadline.getTime() < Date.now() && latest?.status !== 'GRADED';

  return (
    <div className="space-y-6 animate-in max-w-4xl">
      <Link to="/assignments" className="inline-flex items-center gap-2 text-body text-muted hover:text-foreground">
        <ArrowLeft className="h-4 w-4" /> Назад
      </Link>

      <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4">
        <div>
          <span className="badge-xp mb-2">+{assignment.maxXp} XP</span>
          <h1 className="text-display-md font-bold">{assignment.title}</h1>
          <p className="text-body text-muted mt-1">{assignment.courseName}</p>
        </div>
        <div className="flex items-center gap-3 flex-wrap">
          <Pill variant={mapStatusToPill(latest?.status)}>{statusLabel(latest?.status)}</Pill>
          {deadline && (
            <div className={clsx('flex items-center gap-1 text-body-sm text-muted', isOverdue && 'text-danger')}>
              <Clock className="h-4 w-4" /> {deadline.toLocaleDateString('ru-RU')}
              {isOverdue && ' · просрочено'}
            </div>
          )}
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="lg:col-span-2 space-y-6">
          <Card>
            <CardHeader><CardTitle>Описание</CardTitle></CardHeader>
            <CardContent>
              <p className="text-body text-muted/90 whitespace-pre-line">
                {assignment.description || 'Описание не предоставлено'}
              </p>
              {assignment.checklist && (
                <>
                  <h3 className="text-heading-sm font-semibold mt-6 mb-3">Чек-лист</h3>
                  <ul className="space-y-2">
                    {assignment.checklist.split('\n').filter(Boolean).map((item, i) => (
                      <li key={i} className="flex items-center gap-3 p-3 rounded-xl bg-card border border-border">
                        <CheckCircle className="h-5 w-5 text-accent-xp shrink-0" />
                        <span>{item}</span>
                      </li>
                    ))}
                  </ul>
                </>
              )}
            </CardContent>
          </Card>

          {(user?.role === 'INSTRUCTOR' || user?.role === 'ADMIN') && assignment?.courseId && (
            <CourseStudentsCard courseId={assignment.courseId} />
          )}

          {(user?.role === 'INSTRUCTOR' || user?.role === 'ADMIN') && (
            <Card>
              <CardHeader><CardTitle>Автопроверка задания</CardTitle></CardHeader>
              <CardContent>
                <form onSubmit={onSaveJudge} className="space-y-4">
                  <div>
                    <label className="label">Стартовый код</label>
                    <textarea
                      className="input font-mono text-sm"
                      rows={8}
                      spellCheck={false}
                      value={jcStarter}
                      onChange={(e) => setJcStarter(e.target.value)}
                      placeholder="public class Main { ... }"
                    />
                  </div>
                  {jcTests.map((t, i) => (
                    <div key={i} className="p-3 rounded-xl border border-border space-y-2">
                      <div className="flex items-center justify-between">
                        <span className="text-body-sm font-medium">Тест {i + 1}</span>
                        <div className="flex items-center gap-3">
                          <label className="flex items-center gap-1.5 text-caption text-muted">
                            <input
                              type="checkbox"
                              checked={t.isHidden}
                              onChange={(e) => setJcTests(jcTests.map((x, j) => (j === i ? { ...x, isHidden: e.target.checked } : x)))}
                            />
                            скрытый
                          </label>
                          <Button type="button" variant="ghost" size="sm" onClick={() => setJcTests(jcTests.filter((_, j) => j !== i))}>
                            Удалить
                          </Button>
                        </div>
                      </div>
                      <textarea
                        className="input font-mono text-sm"
                        rows={2}
                        placeholder="stdin (необязательно)"
                        value={t.inputData}
                        onChange={(e) => setJcTests(jcTests.map((x, j) => (j === i ? { ...x, inputData: e.target.value } : x)))}
                      />
                      <textarea
                        className="input font-mono text-sm"
                        rows={2}
                        placeholder="Ожидаемый вывод"
                        required
                        value={t.expectedOutput}
                        onChange={(e) => setJcTests(jcTests.map((x, j) => (j === i ? { ...x, expectedOutput: e.target.value } : x)))}
                      />
                    </div>
                  ))}
                  <div className="flex gap-2">
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() => setJcTests([...jcTests, { inputData: '', expectedOutput: '', isHidden: false }])}
                    >
                      + Тест
                    </Button>
                    <Button type="submit" size="sm" loading={updateJudge.isPending}>Сохранить</Button>
                  </div>
                </form>
              </CardContent>
            </Card>
          )}

          {user?.role === 'STUDENT' && (
            <Card>
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  <Github className="h-5 w-5" /> Сдача
                </CardTitle>
              </CardHeader>
              <CardContent>
                <form onSubmit={onSubmit} className="space-y-4">
                  {hasTests && (
                    <div>
                      <label className="label">Решение (Java, public class Main)</label>
                      <textarea
                        className="input font-mono text-sm leading-relaxed"
                        rows={14}
                        spellCheck={false}
                        value={code}
                        onChange={(e) => setCode(e.target.value)}
                        placeholder="public class Main { ... }"
                      />
                      <p className="text-caption text-muted mt-1.5">
                        Автопроверка скомпилирует код и прогонит тесты ({assignment.testCases?.length ?? 0} шт., скрытые отмечены).
                      </p>
                    </div>
                  )}
                  <Input
                    label={hasTests ? 'GitHub репозиторий (необязательно)' : 'GitHub репозиторий'}
                    placeholder="https://github.com/user/repo"
                    value={repo}
                    onChange={(e) => setRepo(e.target.value)}
                    leftIcon={<Github className="h-5 w-5 text-muted" />}
                    required={!hasTests}
                  />
                  <Input
                    label="Демо (необязательно)"
                    placeholder="https://demo.app"
                    value={demo}
                    onChange={(e) => setDemo(e.target.value)}
                    leftIcon={<Github className="h-5 w-5 text-muted" />}
                  />
                  <Input
                    label="Комментарий (необязательно)"
                    placeholder="Что сделано..."
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                  />
                  <Button size="lg" className="w-full" type="submit" disabled={hasTests ? !code.trim() : !repo.trim()}>
                    {submitMutation.isPending ? <><Loader2 className="mr-2 h-4 w-4 animate-spin" /> Проверка...</> : hasTests ? 'Отправить на проверку' : 'Отправить'}
                  </Button>
                  {judgeResult && (
                    <div className="p-4 rounded-xl border border-border bg-card">
                      <p className="font-medium mb-2">
                        Результат: {judgeResult.passed} / {judgeResult.total} тестов
                      </p>
                      <ul className="space-y-2">
                        {judgeResult.results.map((r) => (
                          <li key={r.index} className="text-body-sm">
                            <span className="flex items-center gap-2">
                              {r.passed
                                ? <CheckCircle className="h-4 w-4 text-accent-xp shrink-0" />
                                : <AlertCircle className="h-4 w-4 text-danger shrink-0" />}
                              Тест {r.index + 1} — {r.passed ? 'пройден' : 'не пройден'}{r.hidden ? ' (скрытый)' : ''}
                            </span>
                            {!r.passed && !r.hidden && r.expected !== null && (
                              <span className="ml-6 text-muted whitespace-pre-line">
                                ожидалось: {truncate(r.expected)}{'\n'}получено: {truncate(r.actual ?? '')}
                              </span>
                            )}
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}
                  {latest && (
                    <p className="text-body-sm text-muted text-center">
                      Всего попыток: {submissions.length}
                      {latest.status === 'NEEDS_REVISION' && ' · работа возвращена на доработку'}
                    </p>
                  )}
                </form>
              </CardContent>
            </Card>
          )}

          <Card>
            <CardHeader><CardTitle>История сдач</CardTitle></CardHeader>
            <CardContent>
              {submissions.length === 0 ? (
                <p className="text-body-sm text-muted">Пока нет сдач</p>
              ) : (
                <div className="space-y-4">
                  {[...submissions].reverse().map((at) => (
                    <div key={at.id} className="p-4 rounded-xl bg-card border border-border">
                      <div className="flex items-center justify-between mb-2">
                        <span className="font-medium">Попытка #{at.attemptNumber}</span>
                        <Pill variant={mapStatusToPill(at.status)}>{at.status}</Pill>
                      </div>
                      <div className="flex flex-wrap items-center gap-3 text-body-sm text-muted">
                        {at.grade !== null && <span>Оценка: {at.grade}</span>}
                        {at.xpAwarded !== null && <span>XP: +{at.xpAwarded}</span>}
                        <span className="flex items-center gap-1">
                          <Clock className="h-3.5 w-3.5" /> {new Date(at.submittedAt).toLocaleString('ru-RU')}
                        </span>
                      </div>
                      {at.studentComment && (
                        <a
                          href={at.studentComment}
                          target="_blank"
                          rel="noreferrer"
                          className="mt-2 inline-flex items-center gap-1 text-body-sm text-accent-xp hover:underline break-all"
                        >
                          <Github className="h-4 w-4" /> {at.studentComment}
                        </a>
                      )}
                      {at.instructorFeedback && (
                        <div className="mt-3 p-3 rounded-lg bg-danger/10 border border-danger/20">
                          <p className="text-body-sm font-medium text-danger mb-1">Фидбек:</p>
                          <p className="text-body-sm text-muted">{at.instructorFeedback}</p>
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>
        </div>

        <div className="space-y-6">
          <Card variant="hover">
            <CardContent className="text-center py-8">
              <div className="text-4xl font-bold font-mono text-accent-xp mb-2">
                {latest?.grade ?? '—'}
              </div>
              <p className="text-body text-muted mb-4">Текущая оценка</p>
              {latest?.xpAwarded !== null && latest?.xpAwarded !== undefined && (
                <p className="text-caption text-muted">Начислено XP: +{latest.xpAwarded}</p>
              )}
            </CardContent>
          </Card>
          <Card>
            <CardHeader><CardTitle>Информация</CardTitle></CardHeader>
            <CardContent>
              <ul className="space-y-2 text-body-sm text-muted">
                <li className="flex items-center gap-2">
                  <Badge variant="xp">MAX</Badge> Максимум XP: {assignment.maxXp}
                </li>
                <li className="flex items-center gap-2">
                  <CheckCircle className="h-4 w-4 text-success" /> Попыток: {submissions.length}
                </li>
              </ul>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}

function SkeletonBlock({ className }: { className?: string }) {
  return <div className={`rounded-xl bg-card border border-border animate-pulse ${className ?? ''}`} />;
}