import { Target, Trophy, Flame, Loader2, AlertTriangle, RefreshCw } from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { useQuests } from '@/features/quests/hooks';

const typeIcon = (type: string) => {
  switch (type) {
    case 'SUBMISSION':
    case 'ASSIGNMENT':
    case 'LAB':
      return <Target className="h-5 w-5 text-streak" />;
    default:
      return <Trophy className="h-5 w-5 text-accent-xp" />;
  }
};

export function QuestsPage() {
  const { data: quests, isLoading, error, refetch } = useQuests();

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-display-md font-bold">Квесты</h1>
          <p className="text-body text-muted mt-1">
            {quests ? `Доступно квестов: ${quests.length}` : 'Загрузка...'}
          </p>
        </div>
        <Button variant="outline" onClick={() => refetch()} disabled={isLoading}>
          <RefreshCw className={`h-4 w-4 mr-2 ${isLoading ? 'animate-spin' : ''}`} /> Обновить
        </Button>
      </div>

      {isLoading && (
        <div className="grid gap-6 lg:grid-cols-3">
          {Array.from({ length: 3 }).map((_, i) => (
            <Card key={i}>
              <CardContent className="p-5 space-y-3">
                <div className="h-5 w-3/4 animate-pulse rounded bg-card border border-border" />
                <div className="h-4 w-1/2 animate-pulse rounded bg-card border border-border" />
                <div className="h-8 w-full animate-pulse rounded bg-card border border-border" />
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {error && (
        <Card variant="hover">
          <CardContent className="p-6 text-center">
            <AlertTriangle className="mx-auto mb-4 h-10 w-10 text-danger" />
            <h3 className="font-medium mb-1">Не удалось загрузить квесты</h3>
            <p className="text-body-sm text-muted mb-4">{error.message}</p>
            <Button onClick={() => refetch()}>Попробовать снова</Button>
          </CardContent>
        </Card>
      )}

      {!isLoading && !error && quests && quests.length === 0 && (
        <Card>
          <CardContent className="p-10 text-center">
            <Trophy className="mx-auto mb-4 h-12 w-12 text-muted" />
            <h3 className="font-medium mb-1">Пока нет квестов</h3>
            <p className="text-body-sm text-muted">Квесты появятся, когда будут задания для выполнения.</p>
          </CardContent>
        </Card>
      )}

      {!isLoading && !error && quests && quests.length > 0 && (
        <div className="grid gap-6 lg:grid-cols-3">
          {quests.map((q) => (
            <Card key={q.id}>
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  {typeIcon(q.type)}
                  <span className="truncate">{q.title}</span>
                </CardTitle>
              </CardHeader>
              <CardContent>
                <div className="flex items-center justify-between mb-2">
                  <span className="text-body-sm text-muted">
                    {q.currentProgress} / {q.targetCount}
                  </span>
                  <Badge variant="xp">+{q.rewardXp} XP</Badge>
                </div>
                <ProgressBar
                  value={q.currentProgress}
                  max={q.targetCount}
                  variant={q.isCompleted ? 'xp' : 'streak'}
                  showLabel
                />
                {q.isCompleted ? (
                  <div className="mt-3 text-center text-success font-medium">✓ Выполнено!</div>
                ) : (
                  <p className="mt-3 text-center text-caption text-muted">{q.type}</p>
                )}
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}