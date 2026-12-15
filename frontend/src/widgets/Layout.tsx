import { ReactNode } from 'react';
import { Outlet, NavLink, useNavigate } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/authStore';
import { LogOut, LayoutDashboard, FolderKanban, Target, Trophy, User, Settings, Shield, Menu, ChevronDown } from 'lucide-react';
import { Avatar, AvatarFallback, AvatarImage } from '@/shared/ui/Avatar';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger, DropdownMenuSeparator } from '@/shared/ui/DropdownMenu';
import { Button } from '@/shared/ui/Button';
import { clsx } from 'clsx';
import { useState } from 'react';
import { getUserLevel, getUserXp } from '@/features/auth/types';

const navItems = [
  { path: '/dashboard', label: 'Дашборд', icon: LayoutDashboard, roles: ['STUDENT', 'INSTRUCTOR'] },
  { path: '/assignments', label: 'Лабораторные', icon: FolderKanban, roles: ['STUDENT', 'INSTRUCTOR'] },
  { path: '/quests', label: 'Квесты', icon: Target, roles: ['STUDENT'] },
  { path: '/leaderboard', label: 'Рейтинг', icon: Trophy, roles: ['STUDENT'] },
  { path: '/profile', label: 'Профиль', icon: User, roles: ['STUDENT'] },
  { path: '/instructor', label: 'Панель преподавателя', icon: Settings, roles: ['INSTRUCTOR'] },
  { path: '/admin', label: 'Админ-панель', icon: Shield, roles: ['ADMIN'] },
];

interface LayoutProps {
  children?: ReactNode;
}

export function Layout({ children }: LayoutProps) {
  const { user, logout, isAuthenticated } = useAuthStore();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const filteredNavItems = navItems.filter(item => 
    user && item.roles.includes(user.role)
  );

  return (
    <div className="min-h-screen bg-background flex flex-col">
      <header className="sticky top-0 z-40 w-full border-b border-border bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60">
        <div className="container-app">
          <div className="flex h-16 items-center justify-between">
            <NavLink to="/dashboard" className="flex items-center gap-2 font-mono text-xl font-bold text-accent-xp" aria-label="SkillForge Home">
              <span className="text-heading-lg">SkillForge</span>
            </NavLink>

            <nav className="hidden md:flex items-center gap-1" aria-label="Main navigation">
              {filteredNavItems.map((item) => (
                <NavLink
                  key={item.path}
                  to={item.path}
                  className={({ isActive }) => clsx(
                    'flex items-center gap-2 px-3 py-2 rounded-xl text-body-sm font-medium transition-colors',
                    isActive
                      ? 'bg-accent-xp/10 text-accent-xp'
                      : 'text-muted hover:text-foreground hover:bg-border'
                  )}
                >
                  <item.icon className="h-4 w-4" aria-hidden="true" />
                  {item.label}
                </NavLink>
              ))}
            </nav>

            <div className="flex items-center gap-3">
              {isAuthenticated && user && (
                <>                  <Button variant="ghost" size="icon" className="md:hidden" onClick={() => setMobileOpen(true)} aria-label="Open menu">
                    <Menu className="h-5 w-5" />
                  </Button>

                  <DropdownMenu>
                    <DropdownMenuTrigger asChild>
                      <Button variant="ghost" className="relative h-9 w-9 rounded-full p-0">
                        <Avatar className="h-9 w-9">
                          <AvatarImage src={user.avatarUrl} alt={user.fullName} />
                          <AvatarFallback>{user.fullName?.[0]?.toUpperCase() || 'U'}</AvatarFallback>
                        </Avatar>
                        <ChevronDown className="absolute right-2 top-1/2 -translate-y-1/2 h-3 w-3 text-muted" aria-hidden="true" />
                      </Button>
                    </DropdownMenuTrigger>
                    <DropdownMenuContent align="end" className="w-56">
                      <div className="px-4 py-2 border-b border-border">
                        <p className="text-body font-medium text-foreground">{user.fullName}</p>
                        <p className="text-caption text-muted">{user.email}</p>
                        <p className="text-caption text-accent-xp font-mono">Lv.{getUserLevel(user)} • {getUserXp(user)} XP</p>
                      </div>
                      <DropdownMenuItem onClick={() => navigate('/profile')}> <User className="mr-2 h-4 w-4" /> Профиль </DropdownMenuItem>
                      {user.role === 'INSTRUCTOR' && (
                        <DropdownMenuItem onClick={() => navigate('/instructor')}> <Settings className="mr-2 h-4 w-4" /> Панель преподавателя </DropdownMenuItem>
                      )}
                      <DropdownMenuSeparator />
                      <DropdownMenuItem onClick={handleLogout} className="text-danger"> <LogOut className="mr-2 h-4 w-4" /> Выйти </DropdownMenuItem>
                    </DropdownMenuContent>
                  </DropdownMenu>
                </>
              )}
              {!isAuthenticated && (
                <div className="flex items-center gap-2">
                  <Button variant="ghost" size="sm" asChild>
                    <a href="/login">Войти</a>
                  </Button>
                  <Button variant="primary" size="sm" asChild>
                    <a href="/register">Регистрация</a>
                  </Button>
                </div>
              )}
            </div>
          </div>
        </div>

        {mobileOpen && isAuthenticated && user && (
          <div className="md:hidden border-t border-border bg-background">
            <nav className="container-app py-4 flex flex-col gap-2">
              {filteredNavItems.map((item) => (
                <NavLink
                  key={item.path}
                  to={item.path}
                  onClick={() => setMobileOpen(false)}
                  className={({ isActive }) => clsx(
                    'flex items-center gap-3 px-3 py-2.5 rounded-xl text-body font-medium',
                    isActive
                      ? 'bg-accent-xp/10 text-accent-xp'
                      : 'text-muted hover:text-foreground hover:bg-border'
                  )}
                >
                  <item.icon className="h-5 w-5" /> {item.label}
                </NavLink>
              ))}
              <Button variant="secondary" className="mt-2" onClick={handleLogout}> <LogOut className="mr-2 h-4 w-4" /> Выйти </Button>
            </nav>
          </div>
        )}
      </header>

      <main className="flex-1 container-app py-6"> {children ?? <Outlet />} </main>

      <footer className="border-t border-border bg-card py-4"> <div className="container-app flex flex-col md:flex-row items-center justify-between gap-4 text-caption text-muted"> <p>SkillForge — Геймифицированная LMS для IT-образования</p> <p className="font-mono">v0.1.0-beta</p> </div> </footer>
    </div>
  );
}
