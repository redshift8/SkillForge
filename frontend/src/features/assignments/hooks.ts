import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { assignmentsApi, submissionsApi } from '@/shared/api/endpoints';
import { useToastHelpers } from '@/shared/ui/useToast';
import type { AssignmentSummary, Assignment, Submission } from '@/shared/api/types';

export function useAssignments(params?: { courseId?: number; status?: string }) {
  return useQuery({
    queryKey: ['assignments', params],
    queryFn: async () => {
      const res = await assignmentsApi.list(params);
      return res.data.content;
    },
    staleTime: 2 * 60 * 1000,
  });
}

export function useAssignmentsPage(params?: { courseId?: number; status?: string; page?: number; size?: number }) {
  return useQuery({
    queryKey: ['assignments-page', params],
    queryFn: async () => (await assignmentsApi.list(params)).data,
    staleTime: 2 * 60 * 1000,
  });
}

export function useAssignment(id: number) {
  return useQuery({
    queryKey: ['assignment', id],
    queryFn: async () => (await assignmentsApi.get(id)).data,
    enabled: !!id,
    staleTime: 2 * 60 * 1000,
  });
}

export function useCreateAssignment() {
  const queryClient = useQueryClient();
  const { success } = useToastHelpers();

  return useMutation({
    mutationFn: (data: { title: string; courseId: number; maxXp: number; deadline: string; description?: string; checklist?: string }) =>
      assignmentsApi.create(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assignments'] });
      success('Успешно', 'Лабораторная работа создана');
    },
  });
}

export function useUpdateJudgeConfig(id: number) {
  const queryClient = useQueryClient();
  const { success, error: showError } = useToastHelpers();

  return useMutation({
    mutationFn: (data: { starterCode: string | null; testCases: { inputData: string | null; expectedOutput: string; orderIndex?: number; isHidden: boolean }[] }) =>
      assignmentsApi.updateJudgeConfig(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assignment', id] });
      success('Сохранено', 'Настройки автопроверки обновлены');
    },
    onError: (err) => showError('Ошибка', err instanceof Error ? err.message : 'Не удалось сохранить'),
  });
}

export function useSubmitAssignment() {
  const queryClient = useQueryClient();
  const { success } = useToastHelpers();

  return useMutation({
    mutationFn: (data: { assignmentId: number; studentComment: string; code?: string | null; attachments: { artifactType: string; url: string }[] }) =>
      submissionsApi.submit(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assignments'] });
      queryClient.invalidateQueries({ queryKey: ['submissions'] });
      success('Успешно', 'Решение отправлено на проверку');
    },
  });
}

export function usePendingSubmissions(courseId?: number) {
  return useQuery({
    queryKey: ['submissions', 'pending', courseId],
    queryFn: () => submissionsApi.pending(courseId),
    staleTime: 1 * 60 * 1000,
  });
}

export function useGradeSubmission() {
  const queryClient = useQueryClient();
  const { success } = useToastHelpers();

  return useMutation({
    mutationFn: (data: { id: number; grade: number; xpAwarded: number; status: 'PENDING' | 'GRADED' | 'NEEDS_REVISION'; instructorFeedback?: string }) =>
      submissionsApi.grade(data.id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['submissions'] });
      queryClient.invalidateQueries({ queryKey: ['assignments'] });
      success('Успешно', 'Оценка выставлена');
    },
  });
}