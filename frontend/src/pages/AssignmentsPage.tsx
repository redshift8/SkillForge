import { Search, Calendar, Loader2, AlertTriangle, RefreshCw } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Card, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { Skeleton } from '@/shared/ui/Skeleton';
import { useAssignments } from '@/features/assignments/hooks';
import type { AssignmentSummary } from '@/shared/api/types';

type StatusFilter = 'ALL' | 'PENDING' | 'GRADED' | 'NEEDS_REVISION';

const statusOptions: { value: StatusFilter; label: string }[] = [
  { value: 'ALL', label: 'Все статусы' },
  { value: 'PENDING', label: 'PENDING' },
  { value: 'GRADED', label: 'GRADED' },
  { value: 'NEEDS_REVISION', label: 'NEEDS_REVISION' },
];

const pillVariant = (status?: string | null) => {
  switch (status) {
    case 'GRADED':
      return 'graded';
    case 'NEEDS_REVISION':
      return 'revision';
    case 'PENDING':
    default:
      return 'pending';
  }
};

const statusLabel = (status?: string | null) => status ?? 'НЕ СДАНО';

export function AssignmentsPage() {
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ALL');
  const [courseFilter, setCourseFilter] = useState('Все курсы');

  const { data: assignments, isLoading, error, refetch } = useAssignments(
    statusFilter === 'ALL' ? undefined : { status: statusFilter },
  );

  const courses = useMemo(() => {
    const set = new Set<string>();
    (assignments ?? []).forEach((a) => set.add(a.courseName));
    return ['Все курсы', ...Array.from(set).sort()];
  }, [assignments]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return (assignments ?? []).filter((a) => {
      const matchSearch = !q || a.title.toLowerCase().includes(q) || a.courseName.toLowerCase().includes(q);
      const matchCourse = courseFilter === 'Все курсы' || a.courseName === courseFilter;
      return matchSearch && matchCourse;
    });
  }, [assignments, search, courseFilter]);

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-display-md font-bold">Лабораторные работы</h1>
          <p className="text-body text-muted mt-1">
            {assignments ? `Найдено: ${assignments.length}` : 'Загрузка...'}
          </p>
        </div>
        <Button variant="outline" onClick={() => refetch()} disabled={isLoading}>
          <RefreshCw className={`h-4 w-4 mr-2 ${isLoading ? 'animate-spin' : ''}`} /> Обновить
        </Button>
      </div>

      <Card>
        <CardContent className="p-4">
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-5 w-5 text-muted" />
              <input
                type="text"
                placeholder="Поиск по названию или курсу..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="input pl-10"
              />
            </div>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as StatusFilter)}
              className="input w-auto min-w-[180px]"
            >
              {statusOptions.map((s) => (
                <option key={s.value} value={s.value}>
                  {s.label}
                </option>
              ))}
            </select>
            <select
              value={courseFilter}
              onChange={(e) => setCourseFilter(e.target.value)}
              className="input w-auto min-w-[180px]"
            >
              {courses.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
          </div>
        </CardContent>
      </Card>

      {isLoading && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => (
            <Card key={i}>
              <CardContent className="p-5 space-y-3">
                <Skeleton className="h-5 w-3/4" />
                <Skeleton className="h-4 w-1/2" />
                <Skeleton className="h-8 w-full" />
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {error && (
        <Card variant="hover">
          <CardContent className="p-6 text-center">
            <AlertTriangle className="mx-auto mb-4 h-10 w-10 text-danger" />
            <h3 className="font-medium mb-1">Не удалось загрузить работы</h3>
            <p className="text-body-sm text-muted mb-4">{error.message}</p>
            <Button onClick={() => refetch()}>Попробовать снова</Button>
          </CardContent>
        </Card>
      )}

      {!isLoading && !error && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {filtered.map((a: AssignmentSummary) => (
            <Card key={a.id} variant="hover">
              <CardContent className="p-5">
                <div className="flex items-start justify-between gap-3 mb-3">
                  <div className="flex-1 min-w-0">
                    <h3 className="font-medium text-foreground truncate">{a.title}</h3>
                    <p className="text-body-sm text-muted mt-0.5">{a.courseName}</p>
                  </div>
                  <Badge variant="xp">+{a.maxXp} XP</Badge>
                </div>
                <div className="flex flex-wrap items-center gap-2 mb-3">
                  <Pill variant={pillVariant(a.submissionStatus)}>{statusLabel(a.submissionStatus)}</Pill>
                  {a.deadline && (
                    <span className="flex items-center gap-1 text-body-sm text-muted">
                      <Calendar className="h-3.5 w-3.5" /> {new Date(a.deadline).toLocaleDateString('ru-RU')}
                    </span>
                  )}
                </div>
                <div className="flex items-center justify-between pt-3 border-t border-border">
                  <span className="text-body-sm text-muted">Макс. XP: {a.maxXp}</span>
                  <Button size="sm" asChild variant="outline">
                    <a href={`/assignments/${a.id}`}>Открыть</a>
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
          {filtered.length === 0 && (
            <div className="col-span-full">
              <div className="empty-state">
                <Search className="empty-state-icon h-12 w-12" />
                <h3 className="empty-state-title">Ничего не найдено</h3>
                <p className="empty-state-description">
                  Попробуйте изменить фильтры или запрос поиска
                </p>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}