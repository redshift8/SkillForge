import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { CourseStudentsCard } from './CourseStudentsCard';
import { enrollmentApi } from '@/shared/api/endpoints';

vi.mock('@/shared/api/endpoints', () => ({
  enrollmentApi: {
    students: vi.fn(),
    search: vi.fn(),
    enroll: vi.fn(),
    unenroll: vi.fn(),
  },
}));

vi.mock('@/shared/ui/useToast', () => ({
  useToastHelpers: () => ({ success: vi.fn(), error: vi.fn(), info: vi.fn() }),
}));

const api = enrollmentApi as unknown as Record<'students' | 'search' | 'enroll' | 'unenroll', ReturnType<typeof vi.fn>>;

function renderCard() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <CourseStudentsCard courseId={7} />
    </QueryClientProvider>,
  );
}

describe('CourseStudentsCard', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    api.students.mockResolvedValue({
      data: [{ id: 1, fullName: 'Анна Студент', email: 'anna@test' }],
    });
    api.search.mockResolvedValue({
      data: [
        { id: 1, fullName: 'Анна Студент', email: 'anna@test' },
        { id: 2, fullName: 'Новый Студент', email: 'new@test' },
      ],
    });
    api.enroll.mockResolvedValue({ data: null });
    api.unenroll.mockResolvedValue({ data: null });
  });

  it('показывает записанных студентов и их количество', async () => {
    renderCard();
    expect(await screen.findByText(/Анна Студент/)).toBeInTheDocument();
    expect(screen.getByText('Записанные (1)')).toBeInTheDocument();
  });

  it('ищет студентов от 2 символов и записывает выбранного', async () => {
    renderCard();
    await screen.findByText(/Анна Студент/);

    fireEvent.change(screen.getByLabelText(/Найти студента/), { target: { value: 'нова' } });

    await waitFor(() => expect(api.search).toHaveBeenCalledWith(7, 'нова'));
    expect(await screen.findByText(/Новый Студент/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Записать' }));
    await waitFor(() => expect(api.enroll).toHaveBeenCalledWith(7, 2));
  });

  it('не запускает поиск при запросе короче 2 символов', async () => {
    renderCard();
    await screen.findByText(/Анна Студент/);

    fireEvent.change(screen.getByLabelText(/Найти студента/), { target: { value: 'a' } });

    expect(api.search).not.toHaveBeenCalled();
  });

  it('отписывает студента', async () => {
    renderCard();
    await screen.findByText(/Анна Студент/);

    fireEvent.click(screen.getByRole('button', { name: 'Убрать' }));
    await waitFor(() => expect(api.unenroll).toHaveBeenCalledWith(7, 1));
  });
});
