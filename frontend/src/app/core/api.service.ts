import { HttpClient, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiError } from './models';

/** Thin wrapper over HttpClient: every call goes to /api/... and errors become { message, fields, status }. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  async request<T = any>(path: string, opts: { method?: string; body?: unknown } = {}): Promise<T> {
    try {
      return (await firstValueFrom(
        this.http.request<T>(opts.method ?? 'GET', `/api${path}`, { body: opts.body }),
      )) as T;
    } catch (e) { throw this.toError(e); }
  }
  get = <T = any>(path: string) => this.request<T>(path);
  post = <T = any>(path: string, body?: unknown) => this.request<T>(path, { method: 'POST', body });
  put = <T = any>(path: string, body?: unknown) => this.request<T>(path, { method: 'PUT', body });
  patch = <T = any>(path: string, body?: unknown) => this.request<T>(path, { method: 'PATCH', body });

  /** Download a file (e.g. CSV) from a protected endpoint: GET with the JWT, then save the blob. */
  async download(path: string, fallbackName: string): Promise<void> {
    let res: HttpResponse<Blob>;
    try {
      res = await firstValueFrom(this.http.get(`/api${path}`, { observe: 'response', responseType: 'blob' }));
    } catch (e) {
      const err = e as HttpErrorResponse;
      let message = `Download failed (${err.status}).`;
      if (err.status === 0) message = 'Cannot reach the server. Is the backend running?';
      else if (err.error instanceof Blob) {
        try { message = JSON.parse(await err.error.text())?.message || message; } catch { /* keep default */ }
      }
      throw { message, fields: {}, status: err.status } as ApiError;
    }
    const match = /filename="?([^";]+)"?/i.exec(res.headers.get('Content-Disposition') || '');
    const url = URL.createObjectURL(res.body as Blob);
    const a = document.createElement('a');
    a.href = url; a.download = match ? match[1] : fallbackName;
    document.body.appendChild(a); a.click(); a.remove();
    URL.revokeObjectURL(url);
  }

  private toError(e: unknown): ApiError {
    const err = e as HttpErrorResponse;
    if (!(err instanceof HttpErrorResponse)) return { message: 'Unexpected error.', fields: {}, status: -1 };
    if (err.status === 0) return { message: 'Cannot reach the server. Is the backend running?', fields: {}, status: 0 };
    const data = typeof err.error === 'object' && err.error ? err.error : null;
    const fallback = err.status >= 500
      ? `Server error (${err.status}). Check that the backend is running on port 8081 and read its console.`
      : `Request refused (${err.status}).`;
    return { message: data?.message || fallback, fields: data?.fields || {}, status: err.status };
  }
}
