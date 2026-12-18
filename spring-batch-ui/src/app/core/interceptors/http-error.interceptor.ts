import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

export const httpErrorInterceptor: HttpInterceptorFn = (req, next) => {
  return next(req).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse) {
        const backendMessage = error.error?.message;
        console.error(
          `HTTP ${error.status} ${req.method} ${req.urlWithParams}`,
          backendMessage ?? error.message
        );
      } else {
        console.error('Error inesperado en una solicitud HTTP', error);
      }
      return throwError(() => error);
    })
  );
};
