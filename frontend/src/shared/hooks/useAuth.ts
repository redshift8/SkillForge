import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { authApi } from '@/shared/api/endpoints';
import { useAuthStore } from '@/features/auth/authStore';
import { useNavigate } from 'react-router-dom';
import { useToastHelpers } from '@/shared/ui/useToast';
import type { UserResponse, User } from '@/features/auth/types';

function toUser(userResponse: UserResponse): User {
  return {
    ...userResponse,
    profile: userResponse.profile,
  };
}

export function useLogin() {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();
  const { success } = useToastHelpers();
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (data: { email: string; password: string }) => authApi.login(data.email, data.password),
    onSuccess: (response) => {
      const { token, user } = response.data;
      const userData = toUser(user);
      setAuth(userData, { accessToken: token });
      queryClient.setQueryData(['user'], userData);
      success('Успешно', 'Добро пожаловать в SkillForge!');
      navigate(user.role === 'INSTRUCTOR' ? '/instructor' : '/dashboard');
    },
  });
}

export function useRegister() {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();
  const { success } = useToastHelpers();
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (data: { email: string; password: string; firstName: string; lastName: string; role: 'STUDENT' | 'INSTRUCTOR'; instructorInviteCode?: string }) =>
      authApi.register(data),
    onSuccess: (response) => {
      const { token, user } = response.data;
      const userData = toUser(user);
      setAuth(userData, { accessToken: token });
      queryClient.setQueryData(['user'], userData);
      success('Успешно', 'Аккаунт создан!');
      navigate('/dashboard');
    },
  });
}

export function useAuthUser() {
  const { isAuthenticated } = useAuthStore();

  return useQuery({
    queryKey: ['user'],
    queryFn: async () => {
      const response = await authApi.me();
      return toUser(response.data);
    },
    enabled: isAuthenticated,
    staleTime: 5 * 60 * 1000,
  });
}

export function useLogout() {
  const { logout } = useAuthStore();
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  return useMutation({
    mutationFn: () => authApi.logout(),
    onSuccess: () => {
      logout();
      queryClient.clear();
      navigate('/login');
    },
  });
}