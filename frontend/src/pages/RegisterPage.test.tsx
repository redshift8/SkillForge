import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { RegisterPage } from './RegisterPage';
import { authApi } from '@/shared/api/endpoints';

vi.mock('@/shared/api/endpoints', () => ({
  authApi: { register: vi.fn() },
}));

vi.mock('@/shared/ui/useToast', () => ({
  useToastHelpers: () => ({ success: vi.fn(), error: vi.fn(), info: vi.fn() }),
}));

const registerMock = authApi.register as unknown as ReturnType<typeof vi.fn>;

function renderPage() {
  return render(
    <MemoryRouter>
      <RegisterPage />
    </MemoryRouter>,
  );
}

function fillForm() {
  fireEvent.change(screen.getByLabelText('Имя'), { target: { value: 'Иван' } });
  fireEvent.change(screen.getByLabelText('Фамилия'), { target: { value: 'Иванов' } });
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'ivan@test.dev' } });
  fireEvent.change(screen.getByLabelText('Пароль'), { target: { value: 'Passw0rd!123' } });
  fireEvent.change(screen.getByLabelText('Подтвердите пароль'), { target: { value: 'Passw0rd!123' } });
}

describe('RegisterPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('требует код приглашения для преподавателя', async () => {
    renderPage();
    fillForm();

    fireEvent.click(screen.getByRole('radio', { name: /^Преподаватель/ }));
    expect(screen.getByLabelText('Код приглашения')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Зарегистрироваться' }));

    expect(await screen.findByText('Код приглашения обязателен для преподавателя')).toBeInTheDocument();
    expect(registerMock).not.toHaveBeenCalled();
  });

  it('регистрирует студента без кода приглашения', async () => {
    registerMock.mockResolvedValue({
      data: {
        token: 'access',
        refreshToken: 'refresh',
        user: { id: 10, email: 'ivan@test.dev', fullName: 'Иван Иванов', role: 'STUDENT' },
      },
    });

    renderPage();
    fillForm();
    fireEvent.click(screen.getByRole('button', { name: 'Зарегистрироваться' }));

    await waitFor(() =>
      expect(registerMock).toHaveBeenCalledWith({
        firstName: 'Иван',
        lastName: 'Иванов',
        email: 'ivan@test.dev',
        password: 'Passw0rd!123',
        role: 'STUDENT',
        instructorInviteCode: undefined,
      }),
    );
  });

  it('переключает роль стрелками и управляет tabindex', async () => {
    renderPage();
    const student = screen.getByRole('radio', { name: /^Студент/ });
    const instructor = screen.getByRole('radio', { name: /^Преподаватель/ });

    expect(student).toHaveAttribute('aria-checked', 'true');
    expect(student).toHaveAttribute('tabindex', '0');
    expect(instructor).toHaveAttribute('tabindex', '-1');

    student.focus();
    fireEvent.keyDown(student, { key: 'ArrowRight' });

    await waitFor(() => expect(instructor).toHaveAttribute('aria-checked', 'true'));
    expect(instructor).toHaveFocus();
    expect(instructor).toHaveAttribute('tabindex', '0');
    expect(student).toHaveAttribute('tabindex', '-1');

    fireEvent.keyDown(instructor, { key: 'Home' });
    await waitFor(() => expect(student).toHaveAttribute('aria-checked', 'true'));
    expect(student).toHaveFocus();
  });
});
