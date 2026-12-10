import { Trophy, TrendingUp, User, Filter, ChevronDown, Flame } from 'lucide-react';
import { useState } from 'react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Badge } from '@/shared/ui/Badge';
import { Avatar, AvatarFallback, AvatarImage } from '@/shared/ui/Avatar';

const mockLeaderboard = [
  { rank: 1, name: 'Александр К.', xp: 3420, level: 12, avatar: null, streak: 15, role: 'STUDENT' },
  { rank: 2, name: 'Мария С.', xp: 3180, level: 11, avatar: null, streak: 12, role: 'STUDENT' },
  { rank: 3, name: 'Дмитрий В.', xp: 2950, level: 11, avatar: null, streak: 10, role: 'STUDENT' },
  { rank: 4, name: 'Анна П.', xp: 2720, level: 10, avatar: null, streak: 8, role: 'STUDENT' },
  { rank: 5, name: 'Сергей М.', xp: 2580, level: 10, avatar: null, streak: 7, role: 'STUDENT' },
  { rank: 6, name: 'Елена К.', xp: 2340, level: 9, avatar: null, streak: 5, role: 'STUDENT' },
  { rank: 7, name: 'Иван С.', xp: 2100, level: 9, avatar: null, streak: 6, role: 'STUDENT' },
  { rank: 8, name: 'Ольга В.', xp: 1980, level: 8, avatar: null, streak: 4, role: 'STUDENT' },
];

const groups = ['Все группы', 'ИВТ-21', 'ИВТ-22', 'ПИ-21', 'ПИ-22'];

export function LeaderboardPage() {
  const [selectedGroup, setSelectedGroup] = useState('Все группы');

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-display-md font-bold">Рейтинговая таблица</h1>
          <p className="text-body text-muted mt-1">Сравнивайся с другими студентами</p>
        </div>
        <div className="flex items-center gap-2">
          <select value={selectedGroup} onChange={e => setSelectedGroup(e.target.value)} className="input w-auto min-w-[180px]">
            {groups.map(g => <option key={g} value={g}>{g}</option>)}
          </select>
        </div>
      </div>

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
                {mockLeaderboard.map((student, i) => (
                  <tr key={student.name} className={clsx('table-row', i < 3 && 'bg-accent-xp/5')}>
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
                          {student.avatar ? <AvatarImage src={student.avatar} alt={student.name} /> : <AvatarFallback>{student.name[0]}</AvatarFallback>}
                        </Avatar>
                        <div>
                          <p className="font-medium">{student.name}</p>
                          <p className="text-caption text-muted">{student.role === 'STUDENT' ? 'Студент' : 'Преподаватель'}</p>
                        </div>
                      </div>
                    </td>
                    <td className="table-cell hidden sm:table-cell">
                      <Badge variant="xp">Lv.{student.level}</Badge>
                    </td>
                    <td className="table-cell font-mono font-medium text-accent-xp">{student.xp.toLocaleString()}</td>
                    <td className="table-cell hidden md:table-cell">
                      <div className="flex items-center gap-1 text-body-sm text-streak">
                        <Flame className="h-3.5 w-3.5" /> {student.streak}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>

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

import { clsx } from 'clsx';