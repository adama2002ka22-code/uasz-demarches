import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  readonly sombre = signal<boolean>(false);

  constructor() {
    const saved = localStorage.getItem('uasz_theme');
    const isDark = saved === 'dark';
    this.appliquer(isDark);
  }

  basculer(): void {
    this.appliquer(!this.sombre());
  }

  private appliquer(isDark: boolean): void {
    this.sombre.set(isDark);
    document.documentElement.dataset['theme'] = isDark ? 'dark' : 'light';
    localStorage.setItem('uasz_theme', isDark ? 'dark' : 'light');
  }
}
