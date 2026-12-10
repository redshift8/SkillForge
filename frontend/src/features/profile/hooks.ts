import { useQuery } from '@tanstack/react-query';
import { profileApi } from '@/shared/api/endpoints';

export function useProfile() {
  return useQuery({
    queryKey: ['profile'],
    queryFn: () => profileApi.me(),
    staleTime: 2 * 60 * 1000,
  });
}