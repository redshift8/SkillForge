import { Target, Calendar, Clock, Trophy, Flame, Sparkles } from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';

const dailyQuests = [
  { id: 1, title: 'Вход в систему', progress: 1, max: 1, xp: 50, icon: Target, done: true },
  { id: 2, title: 'Просмотр 3 заданий', progress: 2, max: 3, xp: 100, icon: Calendar, done: false },
  { id: 3, title: 'Отправка решения', progress: 0, max: 1, xp: 150, icon: Flame, done: false },
];

const weeklyQuests = [
  { id: 4, title: 'Сдать 2 лабы', progress: 1, max: 2, xp: 500, icon: Trophy },
  { id: 5, title: 'Получить 2 оценки "Отлично"', progress: 0, max: 2, xp: 400, icon: Sparkles },
  { id: 6, title: 'Поддержить стрик 7 дней', progress: 4, max: 7, xp: 300, icon: Flame },
];

const sprintQuests = [
  { id: 7, title: 'Завершить модуль "Backend"', progress: 3, max: 5, xp: 1000, icon: Trophy },
  { id: 8, title: 'Получить 10 бейджей', progress: 6, max: 10, xp: 800, icon: Sparkles },
];

export function QuestsPage() {
  return (
    <div className="space-y-6 animate-in">
      <div>
        <h1 className="text-display-md font-bold">Квесты</h1>
        <p className="text-body text-muted mt-1">Выполняй задания и получай награды</p>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><Target className="h-5 w-5 text-streak" /> Ежедневные</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="space-y-4">
              {dailyQuests.map(q => (
                <div key={q.id} className="p-4 rounded-xl bg-card border border-border">
                  <div className="flex items-center justify-between mb-2">
                    <div className="flex items-center gap-3"><q.icon className="h-5 w-5 text-streak" /><span className="font-medium">{q.title}</span></div>
                    <Badge variant="xp">+{q.xp} XP</Badge>
                  </div>
                  <ProgressBar value={q.progress} max={q.max} variant="streak" showLabel />
                  {q.done && <div className="mt-2 text-center text-success font-medium">✓ Выполнено! Получено {q.xp} XP</div>}
                </div>
              ))}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><Calendar className="h-5 w-5 text-accent-xp" /> Недельные</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="space-y-4">
              {weeklyQuests.map(q => (
                <div key={q.id} className="p-4 rounded-xl bg-card border border-border">
                  <div className="flex items-center justify-between mb-2">
                    <div className="flex items-center gap-3"><q.icon className="h-5 w-5 text-accent-xp" /><span className="font-medium">{q.title}</span></div>
                    <Badge variant="xp">+{q.xp} XP</Badge>
                  </div>
                  <ProgressBar value={q.progress} max={q.max} variant="xp" showLabel />
                </div>
              ))}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><Trophy className="h-5 w-5 text-accent-level" /> Спринт</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="space-y-4">
              {sprintQuests.map(q => (
                <div key={q.id} className="p-4 rounded-xl bg-card border border-border">
                  <div className="flex items-center justify-between mb-2">
                    <div className="flex items-center gap-3"><q.icon className="h-5 w-5 text-accent-level" /><span className="font-medium">{q.title}</span></div>
                    <Badge variant="xp">+{q.xp} XP</Badge>
                  </div>
                  <ProgressBar value={q.progress} max={q.max} variant="xp" showLabel />
                </div>
              ))}
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}