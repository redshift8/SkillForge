import { Trophy, Calendar, Award, TrendingUp, Github, Settings, Edit } from 'lucide-react';
import { Card, CardHeader, CardTitle, CardContent } from '@/shared/ui/Card';
import { Button } from '@/shared/ui/Button';
import { Badge } from '@/shared/ui/Badge';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import { Avatar, AvatarFallback, AvatarImage } from '@/shared/ui/Avatar';
import { useAuthStore } from '@/features/auth/authStore';
import { getUserLevel } from '@/features/auth/types';

export function ProfilePage() {
  const { user } = useAuthStore();
  return (
    <div className="space-y-6 animate-in max-w-4xl">
      <Card><CardContent className="p-6"><div className="flex flex-col sm:flex-row sm:items-center gap-6">
        <Avatar className="h-24 w-24"><AvatarImage src={user?.avatarUrl} alt={user?.fullName} /><AvatarFallback className="text-2xl">{user?.fullName?.[0]}</AvatarFallback></Avatar>
        <div className="flex-1 text-center sm:text-left"><h1 className="text-display-md font-bold">{user?.fullName}</h1><p className="text-body text-muted mt-1">{user?.email}</p><Badge variant="xp" className="mt-2 inline-block">Lv.{user ? getUserLevel(user) : 5}</Badge></div>
        <div className="flex items-center gap-4"><Button variant="outline" size="sm"><Edit className="h-4 w-4 mr-1" /> Редактировать</Button><Button variant="ghost" size="sm"><Settings className="h-4 w-4" /></Button></div>
      </div></CardContent></Card>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="lg:col-span-2 space-y-6">
          <Card><CardHeader><CardTitle>Профиль (в разработке)</CardTitle></CardHeader><CardContent>
            <p className="text-body text-muted">Здесь будет: прогресс уровня, статистика, бейджи, история XP, календарь активности.</p>
            <ProgressBar value={60} max={100} variant="xp" size="lg" showLabel label="Level 5 → 6" className="mt-4" />
          </CardContent></Card>
        </div>
        <div className="space-y-6">
          <Card variant="hover"><CardContent className="text-center py-8"><Calendar className="mx-auto mb-4 h-12 w-12 text-muted/50" /><h3 className="text-heading-md mb-2">Календарь</h3><p className="text-body text-muted mb-4">Heatmap за 8 недель</p><Button variant="outline" size="sm">Детально</Button></CardContent></Card>
          <Card><CardHeader><CardTitle>Действия</CardTitle></CardHeader><CardContent>
            <div className="space-y-2"><Button variant="outline" className="w-full justify-start gap-3" asChild><a href="/assignments"><Github className="h-4 w-4" /> Лабы</a></Button><Button variant="outline" className="w-full justify-start gap-3" asChild><a href="/quests"><Trophy className="h-4 w-4" /> Квесты</a></Button><Button variant="outline" className="w-full justify-start gap-3" asChild><a href="/leaderboard"><TrendingUp className="h-4 w-4" /> Рейтинг</a></Button></div>
          </CardContent></Card>
        </div>
      </div>
    </div>
  );
}