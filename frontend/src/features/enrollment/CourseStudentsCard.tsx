import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { useToastHelpers } from '@/shared/ui/useToast';
import { enrollmentApi } from '@/shared/api/endpoints';
import { getApiErrorMessage } from '@/shared/api/errors';

/** Студенты курса у инструктора: список записанных, поиск и запись/отписка. */
export function CourseStudentsCard({ courseId }: { courseId: number }) {
  const queryClient = useQueryClient();
  const { success, error: showError } = useToastHelpers();
  const [query, setQuery] = useState('');
  const trimmed = query.trim();

  const roster = useQuery({
    queryKey: ['course-students', courseId],
    queryFn: async () => (await enrollmentApi.students(courseId)).data,
  });

  const search = useQuery({
    queryKey: ['student-search', courseId, trimmed],
    queryFn: async () => (await enrollmentApi.search(courseId, trimmed)).data,
    enabled: trimmed.length >= 2,
  });

  const refresh = () => queryClient.invalidateQueries({ queryKey: ['course-students', courseId] });

  const enroll = useMutation({
    mutationFn: (studentId: number) => enrollmentApi.enroll(courseId, studentId),
    onSuccess: () => { refresh(); success('Студент записан'); },
    onError: (err) => showError('Не удалось записать', getApiErrorMessage(err, 'Попробуйте ещё раз')),
  });

  const unenroll = useMutation({
    mutationFn: (studentId: number) => enrollmentApi.unenroll(courseId, studentId),
    onSuccess: () => { refresh(); success('Студент отписан'); },
    onError: (err) => showError('Не удалось отписать', getApiErrorMessage(err, 'Попробуйте ещё раз')),
  });

  const enrolledIds = new Set((roster.data ?? []).map((s) => s.id));
  const candidates = (search.data ?? []).filter((s) => !enrolledIds.has(s.id));

  return (
    <Card>
      <CardHeader>
        <CardTitle>Студенты курса</CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        <div>
          <p className="text-body-sm font-medium mb-2">Записанные ({roster.data?.length ?? 0})</p>
          {roster.isPending && <p className="text-caption text-muted">Загрузка…</p>}
          {roster.isError && <p className="text-caption text-muted">Не удалось загрузить список</p>}
          {roster.data?.length === 0 && <p className="text-caption text-muted">Пока никого нет</p>}
          <ul className="space-y-2">
            {roster.data?.map((s) => (
              <li key={s.id} className="flex items-center justify-between gap-3">
                <span className="text-body-sm truncate">{s.fullName} · {s.email}</span>
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  loading={unenroll.isPending && unenroll.variables === s.id}
                  onClick={() => unenroll.mutate(s.id)}
                >
                  Убрать
                </Button>
              </li>
            ))}
          </ul>
        </div>

        <div className="space-y-2">
          <label htmlFor="student-search" className="label">Найти студента (email или имя, от 2 символов)</label>
          <input
            id="student-search"
            className="input"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="student@..."
            autoComplete="off"
          />
          {trimmed.length >= 2 && search.isPending && <p className="text-caption text-muted">Поиск…</p>}
          {trimmed.length >= 2 && search.data && candidates.length === 0 && (
            <p className="text-caption text-muted">Свободных студентов не найдено</p>
          )}
          <ul className="space-y-2">
            {candidates.map((s) => (
              <li key={s.id} className="flex items-center justify-between gap-3">
                <span className="text-body-sm truncate">{s.fullName} · {s.email}</span>
                <Button
                  type="button"
                  size="sm"
                  loading={enroll.isPending && enroll.variables === s.id}
                  onClick={() => enroll.mutate(s.id)}
                >
                  Записать
                </Button>
              </li>
            ))}
          </ul>
        </div>
      </CardContent>
    </Card>
  );
}
