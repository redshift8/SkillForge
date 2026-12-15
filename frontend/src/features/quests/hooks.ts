import { useQuery } from '@tanstack/react-query';
import { questsApi } from '@/shared/api/endpoints';

export function useQuests() {
  return useQuery({
    queryKey: ['quests'],
    queryFn: async () => (await questsApi.list()).data.content,
    staleTime: 2 * 60 * 1000,
  });
}