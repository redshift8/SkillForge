import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate } from 'react-router-dom';
import { Mail, Lock, User, AlertCircle } from 'lucide-react';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from '@/shared/ui/Card';
import { useAuthStore } from '@/features/auth/authStore';
import { authApi } from '@/shared/api/endpoints';
import { useToastHelpers } from '@/shared/ui/useToast';
import { getApiErrorMessage } from '@/shared/api/errors';

const loginSchema = z.object({
  email: z.string().email('Некорректный email'),
  password: z.string().min(6, 'Пароль минимум 6 символов'),
});

type LoginForm = z.infer<typeof loginSchema>;

export function LoginPage() {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();
  const { error: toastError } = useToastHelpers();
  const [isLoading, setIsLoading] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginForm>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  });

  const onSubmit = async (data: LoginForm) => {
    setIsLoading(true);
    try {
      const response = await authApi.login(data.email, data.password);
      setAuth(response.data.user, { 
        accessToken: response.data.token, 
        refreshToken: response.data.refreshToken 
      });
      navigate(response.data.user.role === 'INSTRUCTOR' ? '/instructor' : '/dashboard');
    } catch (err: unknown) {
      toastError('Ошибка входа', getApiErrorMessage(err, 'Не удалось войти. Проверьте данные'));
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-background px-4">
      <Card className="w-full max-w-md" variant="hover">
        <CardHeader className="text-center">
          <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-accent-xp/10">
            <User className="h-7 w-7 text-accent-xp" aria-hidden="true" />
          </div>
          <CardTitle>Вход в SkillForge</CardTitle>
          <CardDescription>Введите учётные данные для входа</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <Input
              label="Email"
              type="email"
              placeholder="student@university.edu"
              error={errors.email?.message}
              {...register('email')}
              leftIcon={<Mail className="h-5 w-5 text-muted" />}
              autoComplete="email"
              disabled={isLoading}
            />
            <Input
              label="Пароль"
              type="password"
              placeholder="••••••••"
              error={errors.password?.message}
              {...register('password')}
              leftIcon={<Lock className="h-5 w-5 text-muted" />}
              autoComplete="current-password"
              disabled={isLoading}
            />
            <Button type="submit" className="w-full" size="lg" loading={isLoading}>
              Войти
            </Button>
          </form>
        </CardContent>
        <CardFooter className="justify-center gap-1">
          <span className="text-body-sm text-muted">Нет аккаунта?</span>
          <Button variant="ghost" asChild>
            <a href="/register">Зарегистрироваться</a>
          </Button>
        </CardFooter>
      </Card>
    </div>
  );
}