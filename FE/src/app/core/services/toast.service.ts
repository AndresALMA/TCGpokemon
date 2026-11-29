import { Injectable, signal, DestroyRef, inject } from '@angular/core';

/** Represents the display category of a toast notification. */
export type ToastType = 'info' | 'success' | 'warning' | 'error' | 'neutral';

/** Represents a toast notification details model. */
export interface Toast {
  /** Unique identifier for the toast. */
  id: number;
  /** Content text to display. */
  message: string;
  /** Severity/type indicator. */
  type: ToastType;
  /** Display duration in milliseconds before dismiss. */
  duration?: number;
}

const DEFAULT_DURATION = 4000;
const ERROR_DURATION = 6000;
const MAX_VISIBLE = 3;

/**
 * Service responsible for managing application-wide toast notifications.
 * Limits visible notifications to the configured threshold.
 */
@Injectable({ providedIn: 'root' })
export class ToastService {
  /** Reactive list of currently active toasts. */
  toasts = signal<Toast[]>([]);

  private nextId = 1;
  private destroyRef = inject(DestroyRef);

  /**
   * Pushes a new toast notification onto the stack and schedules auto-dismissal.
   *
   * @param message  the notification content
   * @param type     the category of notification
   * @param duration display duration in milliseconds (optional, defaults to 4000ms)
   */
  push(message: string, type: ToastType, duration?: number): void {
    const toast: Toast = { id: this.nextId++, message, type, duration };

    this.toasts.update((current) => {
      const next = [...current, toast];
      return next.length > MAX_VISIBLE ? next.slice(-MAX_VISIBLE) : next;
    });

    const timer = setTimeout(() => this.dismiss(toast.id), duration ?? this.defaultDurationFor(type));
    this.destroyRef.onDestroy(() => clearTimeout(timer));
  }

  /**
   * Removes a toast notification from the stack.
   *
   * @param id unique identifier of the toast to dismiss
   */
  dismiss(id: number): void {
    this.toasts.update((current) => current.filter((t) => t.id !== id));
  }

  private defaultDurationFor(type: ToastType): number {
    return type === 'error' ? ERROR_DURATION : DEFAULT_DURATION;
  }
}
