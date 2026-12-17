import { useState, useRef, type KeyboardEvent } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate } from 'react-router-dom';
import { Mail, Lock, User, UserCheck } from 'lucide-react';
import { Button } from '@/shared/ui/Button';
import { Input } from '@/shared/ui/Input';
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from '@/shared/ui/Card';
import { useAuthStore } from '@/features/auth/authStore';
import { authApi } from '@/shared/api/endpoints';
import { useToastHelpers } from '@/shared/ui/useToast';
import { getApiErrorMessage } from '@/shared/api/errors';
import { clsx } from 'clsx';

const ROLES = ['STUDENT', 'INSTRUCTOR'] as const;
type Role = (typeof ROLES)[number];

const registerSchema = z.object({
  firstName: z.string().min(2, 'Имя минимум 2 символа'),
  lastName: z.string().min(2, 'Фамилия минимум 2 символа'),
  email: z.string().email('Некорректный email'),
  password: z.string().min(8, 'Пароль минимум 8 символов'),
  confirmPassword: z.string(),
  role: z.enum(ROLES),
  instructorInviteCode: z.string().optional(),
}).refine((data) => data.password === data.confirmPassword, {
  message: 'Пароли не совпадают',
  path: ['confirmPassword'],
}).refine((data) => data.role !== 'INSTRUCTOR' || !!data.instructorInviteCode?.trim(), {
  message: 'Код приглашения обязателен для преподавателя',
  path: ['instructorInviteCode'],
});

type RegisterForm = z.infer<typeof registerSchema>;

export function RegisterPage() {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();
  const { error: toastError } = useToastHelpers();
  const [isLoading, setIsLoading] = useState(false);
  const roleRefs = useRef<Array<HTMLButtonElement | null>>([]);

  const { register, handleSubmit, watch, setValue, clearErrors, formState: { errors } } = useForm<RegisterForm>({
    resolver: zodResolver(registerSchema),
    defaultValues: { firstName: '', lastName: '', email: '', password: '', confirmPassword: '', role: 'STUDENT', instructorInviteCode: '' },
  });

  const selectedRole = watch('role');

  const selectRole = (role: Role) => {
    setValue('role', role, { shouldValidate: true });
    if (role === 'STUDENT') {
      clearErrors('instructorInviteCode');
    }
  };

  const onRoleKeyDown = (event: KeyboardEvent<HTMLButtonElement>, index: number) => {
    let next = -1;
    if (event.key === 'ArrowRight' || event.key === 'ArrowDown') {
      next = (index + 1) % ROLES.length;
    } else if (event.key === 'ArrowLeft' || event.key === 'ArrowUp') {
      next = (index - 1 + ROLES.length) % ROLES.length;
    } else if (event.key === 'Home') {
      next = 0;
    } else if (event.key === 'End') {
      next = ROLES.length - 1;
    }
    if (next < 0) return;
    event.preventDefault();
    selectRole(ROLES[next]);
    roleRefs.current[next]?.focus();
  };

  const onSubmit = async (data: RegisterForm) => {
    setIsLoading(true);
    try {
      const response = await authApi.register({
        firstName: data.firstName,
        lastName: data.lastName,
        email: data.email,
        password: data.password,
        role: data.role,
        instructorInviteCode: data.instructorInviteCode || undefined,
      });
      setAuth(response.data.user, { 
        accessToken: response.data.token, 
        refreshToken: response.data.refreshToken 
      });
      navigate('/dashboard');
    } catch (err: unknown) {
      toastError('Ошибка регистрации', getApiErrorMessage(err, 'Не удалось зарегистрироваться'));
    } finally { setIsLoading(false); }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-background px-4 py-12">
      <Card className="w-full max-w-md" variant="hover">
        <CardHeader className="text-center">
          <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-accent-xp/10">
            <UserCheck className="h-7 w-7 text-accent-xp" />
          </div>
          <CardTitle>Регистрация</CardTitle>
          <CardDescription>Создайте аккаунт для начала работы</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <div className="grid grid-cols-2 gap-4">
              <Input label="Имя" placeholder="Иван" error={errors.firstName?.message} {...register('firstName')} leftIcon={<User className="h-5 w-5 text-muted" />} disabled={isLoading} />
              <Input label="Фамилия" placeholder="Иванов" error={errors.lastName?.message} {...register('lastName')} leftIcon={<User className="h-5 w-5 text-muted" />} disabled={isLoading} />
            </div>
            <Input label="Email" type="email" placeholder="student@university.edu" error={errors.email?.message} {...register('email')} leftIcon={<Mail className="h-5 w-5 text-muted" />} disabled={isLoading} />
            <Input label="Пароль" type="password" placeholder="••••••••" error={errors.password?.message} {...register('password')} leftIcon={<Lock className="h-5 w-5 text-muted" />} disabled={isLoading} />
            <Input label="Подтвердите пароль" type="password" placeholder="••••••••" error={errors.confirmPassword?.message} {...register('confirmPassword')} leftIcon={<Lock className="h-5 w-5 text-muted" />} disabled={isLoading} />
            <div className="space-y-2">
              <span className="label" id="role-label">Роль</span>
              <div role="radiogroup" aria-labelledby="role-label" className="grid grid-cols-2 gap-3">
                {ROLES.map((role, index) => (
                  <button key={role} type="button" role="radio" aria-checked={selectedRole === role}
                    tabIndex={selectedRole === role ? 0 : -1}
                    ref={(el) => { roleRefs.current[index] = el; }}
                    onClick={() => selectRole(role)}
                    onKeyDown={(event) => onRoleKeyDown(event, index)}
                    className={clsx('relative flex flex-col items-center gap-2 rounded-xl p-4 text-center border-2 transition-all',
                      selectedRole === role ? 'border-accent-xp bg-accent-xp/10 text-accent-xp' : 'border-border text-muted hover:border-accent-xp/50')
                    } disabled={isLoading}
                  >
                    {role === 'STUDENT' ? (<><User className="h-8 w-8" /><span className="font-medium">Студент</span><span className="text-caption text-muted">Сдача лаб, квесты</span></>) : (<><UserCheck className="h-8 w-8" /><span className="font-medium">Преподаватель</span><span className="text-caption text-muted">Создание лаб, проверка</span></>)}
                  </button>
                ))}
              </div>
            </div>
            {selectedRole === 'INSTRUCTOR' && (
              <Input label="Код приглашения" placeholder="INSTRUCTOR-2024" error={errors.instructorInviteCode?.message} {...register('instructorInviteCode')} disabled={isLoading} />
            )}
            <Button type="submit" className="w-full" size="lg" loading={isLoading}>Зарегистрироваться</Button>
          </form>
        </CardContent>
        <CardFooter className="justify-center gap-1">
          <span className="text-body-sm text-muted">Уже есть аккаунт?</span>
          <Button variant="ghost" asChild><a href="/login">Войти</a></Button>
        </CardFooter>
      </Card>
    </div>
  );
}