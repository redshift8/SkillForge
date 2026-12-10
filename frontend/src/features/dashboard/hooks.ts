import { useQuery } from '@tanstack/react-query';
import { dashboardApi } from '@/shared/api/endpoints';

export function useStudentDashboard() {
  return useQuery({
    queryKey: ['dashboard', 'student'],
    queryFn: () => dashboardApi.student(),
    staleTime: 2 * 60 * 1000,
  });
}

export function useInstructorDashboard() {
  return useQuery({
    queryKey: ['dashboard', 'instructor'],
    queryFn: () => dashboardApi.instructor(),
    staleTime: 2 * 60 * 1000,
  });
}