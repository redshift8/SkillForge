import { useParams, Link } from 'react-router-dom';
import { Github, ArrowLeft, Clock, CheckCircle, AlertCircle, ExternalLink } from 'lucide-react';
import { Card, CardHeader, CardTitle, CardDescription, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import { clsx } from 'clsx';

const mapStatusToPill = (status: string) => {
  switch (status) {
    case 'PENDING': return 'pending';
    case 'GRADED': return 'graded';
    case 'NEEDS_REVISION': return 'revision';
    case 'DRAFT': return 'draft';
    default: return 'pending';
  }
};

const a = { id: '1', title: 'Лаб 3: REST API', course: 'Backend Dev', xpReward: 200, status: 'PENDING' as const, deadline: '2025-01-20', checklist: [{id:1,text:'Setup TS+Express',done:true},{id:2,text:'GET /tasks',done:true},{id:3,text:'POST /tasks',done:true},{id:4,text:'PUT /tasks/:id',done:false},{id:5,text:'DELETE /tasks/:id',done:false},{id:6,text:'Zod validation',done:false},{id:7,text:'Jest tests',done:false},{id:8,text:'ESLint+Prettier',done:true}], attempts: [{id:1,number:1,submittedAt:'2025-01-15',repoUrl:'https://github.com/user/lab3',status:'NEEDS_REVISION',feedback:'Нет PUT/DELETE, нет тестов.'}] };

export function AssignmentDetailPage() {
  const { id } = useParams();
  const done = a.checklist.filter(c => c.done).length, total = a.checklist.length;

  return (
    <div className="space-y-6 animate-in max-w-4xl">
      <Link to="/assignments" className="inline-flex items-center gap-2 text-body text-muted hover:text-foreground"><ArrowLeft className="h-4 w-4" /> Назад</Link>
      <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4">
        <div><span className="badge-xp mb-2">+{a.xpReward} XP</span><h1 className="text-display-md font-bold">{a.title}</h1><p className="text-body text-muted mt-1">{a.course}</p></div>
        <div className="flex items-center gap-3"><Pill variant={mapStatusToPill(a.status)}>{a.status}</Pill><div className="flex items-center gap-1 text-body-sm text-muted"><Clock className="h-4 w-4" /> {new Date(a.deadline).toLocaleDateString('ru-RU')}</div></div>
      </div>
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="lg:col-span-2 space-y-6">
          <Card><CardHeader><CardTitle>Описание</CardTitle></CardHeader><CardContent>
            <p className="text-body text-muted/90 mb-4">Создайте REST API для Todo List на Express.js + TypeScript. CRUD, валидация, обработка ошибок.</p>
            <h3 className="text-heading-sm font-semibold mb-3">Чек-лист</h3>
            <ul className="space-y-2">{a.checklist.map(c => (<li key={c.id} className="flex items-center gap-3 p-3 rounded-xl bg-card border border-border"><input type="checkbox" checked={c.done} disabled className="h-5 w-5 text-accent-xp" /><span className={clsx(c.done && 'line-through text-muted')}>{c.text}</span></li>))}</ul>
            <ProgressBar value={done} max={total} variant="xp" showLabel label={`${done}/${total} пунктов`} />
          </CardContent></Card>
          <Card><CardHeader><CardTitle className="flex items-center gap-2"><Github className="h-5 w-5" /> Сдача</CardTitle></CardHeader><CardContent>
            <form className="space-y-4"><Input label="GitHub репозиторий" placeholder="https://github.com/user/repo" leftIcon={<Github className="h-5 w-5 text-muted" />}/><Input label="Демо" placeholder="https://demo.app" leftIcon={<ExternalLink className="h-5 w-5 text-muted" />}/><Button size="lg" className="w-full">Отправить</Button></form>
          </CardContent></Card>
          <Card><CardHeader><CardTitle>История</CardTitle></CardHeader><CardContent>
            <div className="space-y-4">{a.attempts.map(at => (<div key={at.id} className="p-4 rounded-xl bg-card border border-border"><div className="flex items-center justify-between mb-2"><span className="font-medium">Попытка #{at.number}</span><Pill variant={mapStatusToPill(at.status)}>{at.status}</Pill></div><a href={at.repoUrl} target="_blank" className="btn btn-sm btn-ghost"><Github className="h-4 w-4 mr-1" /> Репозиторий</a><p className="text-body-sm text-muted mt-2">{new Date(at.submittedAt).toLocaleString('ru-RU')}</p>{at.feedback && <div className="mt-3 p-3 rounded-lg bg-danger/10 border border-danger/20"><p className="text-body-sm font-medium text-danger mb-1">Фидбек:</p><p className="text-body-sm text-muted">{at.feedback}</p></div>}</div>))}</div>
          </CardContent></Card>
        </div>
        <div className="space-y-6">
          <Card variant="hover"><CardContent className="text-center py-8"><div className="text-4xl font-bold font-mono text-accent-xp mb-2">{done}/{total}</div><p className="text-body text-muted mb-4">Готовность</p><ProgressBar value={done} max={total} variant="xp" size="lg" /><p className="text-caption text-muted mt-2">Заполни все перед сдачей</p></CardContent></Card>
          <Card><CardHeader><CardTitle>Критерии</CardTitle></CardHeader><CardContent>
            <ul className="space-y-2 text-body-sm text-muted"><li className="flex items-center gap-2"><CheckCircle className="h-4 w-4 text-success" /> API (40%)</li><li className="flex items-center gap-2"><CheckCircle className="h-4 w-4 text-success" /> Код (20%)</li><li className="flex items-center gap-2"><AlertCircle className="h-4 w-4 text-streak" /> Тесты (20%)</li><li className="flex items-center gap-2"><AlertCircle className="h-4 w-4 text-streak" /> Документация (10%)</li><li className="flex items-center gap-2"><AlertCircle className="h-4 w-4 text-streak" /> Demo (10%)</li></ul>
          </CardContent></Card>
        </div>
      </div>
    </div>
  );
}