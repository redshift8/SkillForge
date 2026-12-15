import { useQuery } from '@tanstack/react-query';
import { leaderboardApi } from '@/shared/api/endpoints';

export function useLeaderboard(params?: { groupId?: number; sortBy?: string }) {
  return useQuery({
    queryKey: ['leaderboard', params],
    queryFn: async () => (await leaderboardApi.list(params)).data.content,
    staleTime: 2 * 60 * 1000,
  });
}