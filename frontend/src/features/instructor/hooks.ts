import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { coursesApi, notificationsApi } from '@/shared/api/endpoints';
import { useToastHelpers } from '@/shared/ui/useToast';

export function useCourses() {
  return useQuery({
    queryKey: ['courses'],
    queryFn: () => coursesApi.list(),
    staleTime: 5 * 60 * 1000,
  });
}

export function useCreateCourse() {
  const queryClient = useQueryClient();
  const { success } = useToastHelpers();

  return useMutation({
    mutationFn: (data: { code: string; title: string; description: string; semester: string }) =>
      coursesApi.create(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['courses'] });
      success('Успешно', 'Курс создан');
    },
  });
}

export function useNotifications() {
  return useQuery({
    queryKey: ['notifications'],
    queryFn: () => notificationsApi.list(),
    staleTime: 1 * 60 * 1000,
  });
}

export function useReadAllNotifications() {
  const queryClient = useQueryClient();
  const { success } = useToastHelpers();

  return useMutation({
    mutationFn: () => notificationsApi.readAll(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });
}