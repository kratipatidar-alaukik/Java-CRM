import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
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

    // 3. Setup HTTP Client with our JWT Auth and Error Interceptors
    provideHttpClient(
      withInterceptors([
        authInterceptor,
        errorInterceptor
      ])
    ),

    // 4. Smooth Angular Material animations (buttons, popups, menus)
    provideAnimationsAsync()
  ]
};
