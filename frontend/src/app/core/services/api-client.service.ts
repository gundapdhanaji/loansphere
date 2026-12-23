import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { API_BASE_URL } from "./api.config";

/** Shared transport; the existing interceptor attaches the session JWT. */
@Injectable({ providedIn: "root" })
export class ApiClientService {
  readonly http = inject(HttpClient);
  url(path: string): string { return API_BASE_URL + path; }
}
