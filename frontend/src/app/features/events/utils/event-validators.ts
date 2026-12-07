import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export const EVENT_FIELD_LIMITS = {
  title: 100,
  description: 1000,
  location: 200,
} as const;

/** Espelha o @NotBlank do backend: rejeita valores compostos apenas por espaços. */
export const notBlankValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = control.value;
  if (value === null || value === undefined || value === '') {
    return null;
  }
  return String(value).trim().length === 0 ? { blank: true } : null;
};

/** Espelha o @FutureOrPresent do backend, com tolerância de 1 minuto (precisão do datetime-local). */
export const futureOrPresentValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  if (!control.value) {
    return null;
  }
  const date = new Date(control.value);
  if (Number.isNaN(date.getTime())) {
    return { invalidDate: true };
  }
  const threshold = Date.now() - 60_000;
  return date.getTime() < threshold ? { pastDate: true } : null;
};
