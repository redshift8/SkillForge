import { useQuery } from '@tanstack/react-query';
import { questsApi } from '@/shared/api/endpoints';

export function useQuests() {
  return useQuery({
    queryKey: ['quests'],
    queryFn: () => questsApi.list(),
    staleTime: 2 * 60 * 1000,
  });
}