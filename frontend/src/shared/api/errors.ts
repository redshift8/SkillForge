import axios from 'axios';

/**
 * Человекочитаемое сообщение об ошибке API:
 * сначала берём message от бэкенда, затем подставляем понятный текст по статусу/сети.
 */
export function getApiErrorMessage(err: unknown, fallback = 'Что-то пошло не так. Попробуйте ещё раз'): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as { message?: string } | undefined;
    if (data && typeof data.message === 'string' && data.message.trim()) {
      return data.message;
    }
    const status = err.response?.status;
    if (status === 401) return 'Неверный email или пароль';
    if (status === 403) return 'Недостаточно прав для этого действия';
    if (status === 404) return 'Не найдено';
    if (status && status >= 500) return 'Ошибка сервера. Попробуйте позже';
    if (!err.response) return 'Сервер недоступен. Проверьте подключение к сети';
    return fallback;
  }
  return err instanceof Error && err.message ? err.message : fallback;
}
