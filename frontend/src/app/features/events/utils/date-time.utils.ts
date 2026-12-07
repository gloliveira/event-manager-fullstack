const pad = (value: number): string => String(value).padStart(2, '0');

/** Converte uma data para o formato aceito por <input type="datetime-local"> (yyyy-MM-ddTHH:mm). */
export function toDateTimeLocal(value: Date | string): string {
  if (typeof value === 'string') {
    return value.slice(0, 16);
  }
  return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}T${pad(value.getHours())}:${pad(value.getMinutes())}`;
}

/** Converte o valor do datetime-local para o LocalDateTime ISO esperado pela API (yyyy-MM-ddTHH:mm:ss). */
export function toApiDateTime(value: string): string {
  return value.length === 16 ? `${value}:00` : value;
}

/**
 * Indica se o texto é uma data real no formato `yyyy-MM-dd` (rejeita `2040-02-31`, `15/03/2040`, etc.).
 * Faz o "round-trip" por UTC porque `Date` aceita dias fora do mês e os normaliza silenciosamente.
 */
export function isValidIsoDate(value: string | null | undefined): value is string {
  if (!value || !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return false;
  }
  const date = new Date(`${value}T00:00:00Z`);
  return !Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === value;
}

export function isPast(value: string): boolean {
  return new Date(value).getTime() < Date.now();
}
