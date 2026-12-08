/**
 * Standard API Response Envelope
 * Matches the Spring Boot ApiResponse<T> wrapper sent by Developer A
 */
export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: unknown;
  status?: number;
  timestamp: string;
}

/**
 * Standard Paginated Response
 * Used for tables (like Users, Leads, Contacts) with multi-page data
 */
export interface PagedResponse<T> {
  content: T[];
  page?: number;
  size?: number;
  pageNumber?: number;
  pageSize?: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

/**
 * Standard RFC 7807 Error Response
 * When something goes wrong on the backend (e.g. 400 Bad Request, 404 Not Found)
 */
export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  correlationId?: string;
  validationErrors?: { [field: string]: string };
}
