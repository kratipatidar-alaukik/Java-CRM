import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideHttpClient, withInterceptors, withXhr } from '@angular/common/http';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';

import { routes } from './app.routes';
import { authInterceptor } from './core/interceptors/auth.interceptor';
import { errorInterceptor } from './core/interceptors/error.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    // 1. High-performance event detection
    provideZoneChangeDetection({ eventCoalescing: true }),

    // 2. Setup the application routing system
    provideRouter(routes, withComponentInputBinding()),

    // 3. Use XHR backend so Zone.js updates UI immediately on every response
    provideHttpClient(
      withXhr(),
      withInterceptors([
        authInterceptor,
        errorInterceptor
      ])
    ),

    // 4. Smooth Angular Material animations (buttons, popups, menus)
    provideAnimationsAsync()
  ]
};
