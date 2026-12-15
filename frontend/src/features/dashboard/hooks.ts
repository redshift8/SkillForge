import { useQuery } from '@tanstack/react-query';
import { dashboardApi } from '@/shared/api/endpoints';
import type { DashboardResponse } from '@/shared/api/types';

export function useStudentDashboard(enabled = true) {
  return useQuery({
    queryKey: ['dashboard', 'student'],
    queryFn: () => dashboardApi.student(),
    select: (response) => response.data as DashboardResponse,
    staleTime: 2 * 60 * 1000,
    enabled,
  });
}

export function useInstructorDashboard(enabled = true) {
  return useQuery({
    queryKey: ['dashboard', 'instructor'],
    queryFn: () => dashboardApi.instructor(),
    select: (response) => response.data as DashboardResponse,
    staleTime: 2 * 60 * 1000,
    enabled,
  });
}