import { HttpInterceptorFn } from '@angular/common/http';
import { environment } from '../../environments/environment';

/** Envia o cookie HttpOnly do JWT, somente nas chamadas para a nossa API. */
export const credentialsInterceptor: HttpInterceptorFn = (req, next) =>
  next(req.url.startsWith(`${environment.apiUrl}/`) ? req.clone({ withCredentials: true }) : req);
