import { Trophy, Flame, Loader2, AlertTriangle, RefreshCw } from 'lucide-react';
import { useState } from 'react';
import { Card, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Badge } from '@/shared/ui/Badge';
import { Avatar, AvatarFallback } from '@/shared/ui/Avatar';
import { useLeaderboard } from '@/features/leaderboard/hooks';
import { clsx } from 'clsx';

type SortBy = 'xp' | 'level' | 'streakDays';

const sortOptions: { value: SortBy; label: string }[] = [
  { value: 'xp', label: 'По XP' },
  { value: 'level', label: 'По уровню' },
  { value: 'streakDays', label: 'По стрику' },
];

export function LeaderboardPage() {
  const [sortBy, setSortBy] = useState<SortBy>('xp');
  const { data: entries, isLoading, error, refetch } = useLeaderboard({ sortBy });

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-display-md font-bold">Рейтинговая таблица</h1>
          <p className="text-body text-muted mt-1">
            {entries ? `Участников: ${entries.length}` : 'Загрузка...'}
          </p>
        </div>
        <div className="flex items-center gap-2">
          <select
            value={sortBy}
            onChange={(e) => setSortBy(e.target.value as SortBy)}
            className="input w-auto min-w-[180px]"
            aria-label="Сортировка"
          >
            {sortOptions.map((s) => (
              <option key={s.value} value={s.value}>
                {s.label}
              </option>
            ))}
          </select>
          <Button variant="outline" onClick={() => refetch()} disabled={isLoading}>
            <RefreshCw className={`h-4 w-4 mr-2 ${isLoading ? 'animate-spin' : ''}`} /> Обновить
          </Button>
        </div>
      </div>

      {isLoading && (
        <Card>
          <CardContent className="p-6 space-y-3">
            {Array.from({ length: 6 }).map((_, i) => (
              <div key={i} className="h-10 w-full animate-pulse rounded-lg bg-card border border-border" />
            ))}
          </CardContent>
        </Card>
      )}

      {error && (
        <Card variant="hover">
          <CardContent className="p-6 text-center">
            <AlertTriangle className="mx-auto mb-4 h-10 w-10 text-danger" />
            <h3 className="font-medium mb-1">Не удалось загрузить рейтинг</h3>
            <p className="text-body-sm text-muted mb-4">{error.message}</p>
            <Button onClick={() => refetch()}>Попробовать снова</Button>
          </CardContent>
        </Card>
      )}

      {!isLoading && !error && entries && entries.length === 0 && (
        <Card>
          <CardContent className="p-10 text-center">
            <Trophy className="mx-auto mb-4 h-12 w-12 text-muted" />
            <h3 className="font-medium mb-1">Пока пусто</h3>
            <p className="text-body-sm text-muted">Нет участников с профилями для рейтинга.</p>
          </CardContent>
        </Card>
      )}

      {!isLoading && !error && entries && entries.length > 0 && (
        <Card>
          <CardContent className="p-0">
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead>
                  <tr className="table-header">
                    <th className="table-head w-16">#</th>
                    <th className="table-head">Студент</th>
                    <th className="table-head hidden sm:table-cell">Уровень</th>
                    <th className="table-head">XP</th>
                    <th className="table-head hidden md:table-cell">Стрик</th>
                  </tr>
                </thead>
                <tbody>
                  {entries.map((student, i) => (
                    <tr key={student.studentId} className={clsx('table-row', i < 3 && 'bg-accent-xp/5')}>
                      <td className="table-cell font-mono font-bold text-lg">
                        {i < 3 ? (
                          <span className={clsx('flex items-center gap-1', i === 0 && 'text-amber-400', i === 1 && 'text-slate-400', i === 2 && 'text-amber-700')}>
                            <Trophy className="h-5 w-5" /> {student.rank}
                          </span>
                        ) : (
                          student.rank
                        )}
                      </td>
                      <td className="table-cell">
                        <div className="flex items-center gap-3">
                          <Avatar className="h-9 w-9">
                            <AvatarFallback>{student.fullName.charAt(0).toUpperCase()}</AvatarFallback>
                          </Avatar>
                          <div>
                            <p className="font-medium">{student.fullName}</p>
                            {student.topBadges.length > 0 && (
                              <p className="text-caption text-muted">{student.topBadges.join(', ')}</p>
                            )}
                          </div>
                        </div>
                      </td>
                      <td className="table-cell hidden sm:table-cell">
                        <Badge variant="xp">Lv.{student.level}</Badge>
                      </td>
                      <td className="table-cell font-mono font-medium text-accent-xp">
                        {student.currentXp.toLocaleString()}
                      </td>
                      <td className="table-cell hidden md:table-cell">
                        <div className="flex items-center gap-1 text-body-sm text-streak">
                          <Flame className="h-3.5 w-3.5" /> {student.streakDays}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </CardContent>
        </Card>
      )}

      <Card variant="hover">
        <CardContent className="text-center py-8">
          <p className="text-body text-muted mb-4">Хочешь попасть в топ?</p>
          <p className="text-body-sm text-muted mb-4">Сдавай лабораторные вовремя, выполняй квесты и поддерживай стрик!</p>
          <Button asChild><a href="/quests">Перейти к квестам</a></Button>
        </CardContent>
      </Card>
    </div>
  );
}