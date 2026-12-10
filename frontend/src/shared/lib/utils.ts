import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatNumber(num: number): string {
  return new Intl.NumberFormat('ru-RU').format(num);
}

export function formatDate(date: string | Date, options?: Intl.DateTimeFormatOptions): string {
  return new Date(date).toLocaleDateString('ru-RU', options);
}

export function formatDateTime(date: string | Date): string {
  return new Date(date).toLocaleString('ru-RU', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function getInitials(name: string): string {
  return name
    .split(' ')
    .map(part => part[0])
    .join('')
    .toUpperCase()
    .slice(0, 2);
}

export function truncate(str: string, length: number): string {
  if (str.length <= length) return str;
  return str.slice(0, length) + '…';
}

export function getLevelFromXp(xp: number): number {
  return Math.floor(xp / 1000) + 1;
}

export function getXpForLevel(level: number): number {
  return (level - 1) * 1000;
}

export function getXpProgress(xp: number): { current: number; next: number; progress: number } {
  const level = getLevelFromXp(xp);
  const currentLevelXp = getXpForLevel(level);
  const nextLevelXp = getXpForLevel(level + 1);
  const progress = ((xp - currentLevelXp) / (nextLevelXp - currentLevelXp)) * 100;
  return { current: xp - currentLevelXp, next: nextLevelXp - currentLevelXp, progress };
}

export function getStreakColor(streak: number): string {
  if (streak >= 30) return 'text-amber-400';
  if (streak >= 14) return 'text-orange-400';
  if (streak >= 7) return 'text-streak';
  return 'text-muted';
}

export function getStatusColor(status: string): string {
  switch (status) {
    case 'PENDING': return 'text-streak bg-streak/20';
    case 'GRADED': return 'text-success bg-success/20';
    case 'NEEDS_REVISION': return 'text-danger bg-danger/20';
    case 'DRAFT': return 'text-muted bg-border';
    default: return 'text-muted bg-border';
  }
}

export function debounce<T extends (...args: unknown[]) => unknown>(fn: T, ms: number): (...args: Parameters<T>) => void {
  let timeoutId: ReturnType<typeof setTimeout>;
  return (...args: Parameters<T>) => {
    clearTimeout(timeoutId);
    timeoutId = setTimeout(() => fn(...args), ms);
  };
}