import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  // These pages need the JWT kept in the browser, so they cannot be prerendered
  { path: 'books', renderMode: RenderMode.Client },
  { path: 'books/**', renderMode: RenderMode.Client },
  { path: '**', renderMode: RenderMode.Prerender }
];
