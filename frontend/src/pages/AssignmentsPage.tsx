import { Search, Filter, Calendar, AlertTriangle, CheckCircle, Clock } from 'lucide-react';
import { useState } from 'react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { Skeleton, SkeletonList } from '@/shared/ui/Skeleton';

const mockAssignments = [
  { id: 1, title: 'Лабораторная 1: React Basics', course: 'Frontend Dev', deadline: '2025-01-18', status: 'NEEDS_REVISION', xp: 100, attempts: 2 },
  { id: 2, title: 'Лабораторная 2: TypeScript', course: 'Frontend Dev', deadline: '2025-01-25', status: 'PENDING', xp: 150, attempts: 1 },
  { id: 3, title: 'Лабораторная 3: REST API', course: 'Backend Dev', deadline: '2025-01-20', status: 'GRADED', xp: 200, attempts: 1, grade: 95 },
  { id: 4, title: 'Лабораторная 4: Database Design', course: 'Backend Dev', deadline: '2025-02-01', status: 'DRAFT', xp: 150, attempts: 0 },
  { id: 5, title: 'Лабораторная 5: Docker & CI/CD', course: 'DevOps', deadline: '2025-02-10', status: 'PENDING', xp: 250, attempts: 0 },
];

const statusOptions = ['ALL', 'PENDING', 'GRADED', 'NEEDS_REVISION', 'DRAFT'] as const;
const courseOptions = ['ALL', 'Frontend Dev', 'Backend Dev', 'DevOps'] as const;

export function AssignmentsPage() {
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'PENDING' | 'GRADED' | 'NEEDS_REVISION' | 'DRAFT'>('ALL');
  const [courseFilter, setCourseFilter] = useState<'ALL' | 'Frontend Dev' | 'Backend Dev' | 'DevOps'>('ALL');
  const [loading, setLoading] = useState(false);

  const filtered = mockAssignments.filter(a => {
    const matchSearch = a.title.toLowerCase().includes(search.toLowerCase()) || a.course.toLowerCase().includes(search.toLowerCase());
    const matchStatus = statusFilter === 'ALL' || a.status === statusFilter;
    const matchCourse = courseFilter === 'ALL' || a.course === courseFilter;
    return matchSearch && matchStatus && matchCourse;
  });

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-display-md font-bold">Лабораторные работы</h1>
          <p className="text-body text-muted mt-1">Управляй сдачами и дедлайнами</p>
        </div>
        <Button variant="outline"><Filter className="h-4 w-4 mr-2" /> Фильтры</Button>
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
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value as any)} className="input w-auto min-w-[160px]">
              {statusOptions.map(s => <option key={s} value={s}>{s === 'ALL' ? 'Все статусы' : s}</option>)}
            </select>
            <select value={courseFilter} onChange={(e) => setCourseFilter(e.target.value as any)} className="input w-auto min-w-[160px]">
              {courseOptions.map(c => <option key={c} value={c}>{c === 'ALL' ? 'Все курсы' : c}</option>)}
            </select>
          </div>
        </CardContent>
      </Card>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {filtered.map((a) => (
          <Card key={a.id} variant="hover">
            <CardContent className="p-5">
              <div className="flex items-start justify-between gap-3 mb-3">
                <div className="flex-1 min-w-0">
                  <h3 className="font-medium text-foreground truncate">{a.title}</h3>
                  <p className="text-body-sm text-muted mt-0.5">{a.course}</p>
                </div>
                <Badge variant="xp">+{a.xp} XP</Badge>
              </div>
              <div className="flex flex-wrap items-center gap-2 mb-3">
                <Pill variant={a.status.toLowerCase() as any}>{a.status}</Pill>
                {a.deadline && (
                  <span className="flex items-center gap-1 text-body-sm text-muted">
                    <Calendar className="h-3.5 w-3.5" /> {a.deadline}
                  </span>
                )}
              </div>
              <div className="flex items-center justify-between pt-3 border-t border-border">
                <span className="text-body-sm text-muted">Попыток: {a.attempts}</span>
                <Button size="sm" asChild variant={a.status === 'DRAFT' ? 'primary' : 'outline'}>
                  <a href={`/assignments/${a.id}`}>{a.status === 'DRAFT' ? 'Начать' : 'Открыть'}</a>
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
              <p className="empty-state-description">Попробуйте изменить фильтры или запрос поиска</p>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}