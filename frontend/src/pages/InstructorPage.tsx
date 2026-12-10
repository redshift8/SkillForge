import { Plus, Search, Filter, FileText, Clock, CheckCircle, AlertCircle, Eye, Edit, Trash2, MoreHorizontal } from 'lucide-react';
import { useState } from 'react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Badge } from '@/shared/ui/Badge';
import { Pill } from '@/shared/ui/Pill';
import { DropdownMenu, DropdownMenuTrigger, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator } from '@/shared/ui/DropdownMenu';

const labs = [{id:1,title:'Лаб 1: React',course:'Frontend',deadline:'2025-01-18',status:'PUBLISHED',subs:12,xp:100},{id:2,title:'Лаб 2: TS',course:'Frontend',deadline:'2025-01-25',status:'PUBLISHED',subs:8,xp:150},{id:3,title:'Лаб 3: REST API',course:'Backend',deadline:'2025-01-20',status:'PUBLISHED',subs:15,xp:200},{id:4,title:'Лаб 4: DB',course:'Backend',deadline:'2025-02-01',status:'DRAFT',subs:0,xp:150}];
const queue = [{id:1,student:'Александр К.',lab:'Лаб 3',submittedAt:'2025-01-15T14:30',status:'PENDING'},{id:2,student:'Мария С.',lab:'Лаб 1',submittedAt:'2025-01-14T10:15',status:'NEEDS_REVISION'},{id:3,student:'Дмитрий В.',lab:'Лаб 2',submittedAt:'2025-01-13T16:45',status:'PENDING'}];

export function InstructorPage() {
  const [activeTab, setActiveTab] = useState<'labs'|'queue'>('labs');
  const [search, setSearch] = useState('');

  return (
    <div className="space-y-6 animate-in">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4"><div><h1 className="text-display-md font-bold">Панель преподавателя</h1><p className="text-body text-muted mt-1">Управляй лабами и проверяй сдачи</p></div><Button><Plus className="h-4 w-4 mr-2" /> Создать лабу</Button></div>
      <div className="tabs-list" role="tablist">
        <button role="tab" aria-selected={activeTab==='labs'} onClick={()=>setActiveTab('labs')} className="tabs-trigger"><FileText className="h-4 w-4 mr-2" /> Лабораторные</button>
        <button role="tab" aria-selected={activeTab==='queue'} onClick={()=>setActiveTab('queue')} className="tabs-trigger"><Clock className="h-4 w-4 mr-2" /> Очередь ({queue.length})</button>
      </div>
      {activeTab==='labs' && (<div className="space-y-4">
        <Card><CardContent className="p-4"><div className="flex flex-col sm:flex-row gap-4">
          <div className="relative flex-1"><Search className="absolute left-3 top-1/2 -translate-y-1/2 h-5 w-5 text-muted" /><input type="text" placeholder="Поиск..." value={search} onChange={e=>setSearch(e.target.value)} className="input pl-10" /></div>
          <select className="input w-auto"><option>Все курсы</option><option>Frontend</option><option>Backend</option></select>
          <select className="input w-auto"><option>Все статусы</option><option>PUBLISHED</option><option>DRAFT</option></select>
        </div></CardContent></Card>
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">{labs.filter(l=>l.title.toLowerCase().includes(search.toLowerCase())).map(lab=>(<Card key={lab.id} variant="hover"><CardContent className="p-5">
          <div className="flex items-start justify-between gap-3 mb-3"><div className="flex-1 min-w-0"><h3 className="font-medium truncate">{lab.title}</h3><p className="text-body-sm text-muted mt-0.5">{lab.course}</p></div><Badge variant="xp">+{lab.xp} XP</Badge></div>
          <div className="flex flex-wrap items-center gap-2 mb-3"><Pill variant={lab.status.toLowerCase() as any}>{lab.status}</Pill><span className="flex items-center gap-1 text-body-sm text-muted"><Clock className="h-3.5 w-3.5" /> {lab.deadline}</span><span className="flex items-center gap-1 text-body-sm text-muted"><FileText className="h-3.5 w-3.5" /> {lab.subs} сдач</span></div>
          <div className="flex items-center gap-2"><DropdownMenu><DropdownMenuTrigger asChild><Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button></DropdownMenuTrigger><DropdownMenuContent align="end"><DropdownMenuItem><Eye className="mr-2 h-4 w-4" /> Просмотр</DropdownMenuItem><DropdownMenuItem><Edit className="mr-2 h-4 w-4" /> Редактировать</DropdownMenuItem><DropdownMenuSeparator /><DropdownMenuItem className="text-danger"><Trash2 className="mr-2 h-4 w-4" /> Удалить</DropdownMenuItem></DropdownMenuContent></DropdownMenu><Button size="sm" variant={lab.status==='DRAFT'?'primary':'outline'} className="ml-auto" asChild><a href={`/assignments/${lab.id}`}>{lab.status==='DRAFT'?'Опубликовать':'Открыть'}</a></Button></div>
        </CardContent></Card>))}</div>
      </div>)}
      {activeTab==='queue' && (<div className="space-y-4"><Card><CardHeader><CardTitle>Очередь проверки</CardTitle></CardHeader><CardContent>
        <div className="space-y-3">{queue.map(item=>(<div key={item.id} className="flex items-center justify-between p-4 rounded-xl bg-card border border-border"><div className="flex-1"><div className="flex items-center gap-3 mb-1"><span className="font-medium">{item.student}</span><Pill variant={item.status.toLowerCase() as any}>{item.status}</Pill></div><p className="text-body-sm text-muted">{item.lab} • {new Date(item.submittedAt).toLocaleString('ru-RU')}</p></div><Button size="sm" asChild><a href={`/assignments/${item.lab.split(' ')[1]}`}>Проверить</a></Button></div>))}</div>
      </CardContent></Card></div>)}
    </div>
  );
}