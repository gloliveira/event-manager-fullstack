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

export function isPast(value: string): boolean {
  return new Date(value).getTime() < Date.now();
}
