export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: unknown;
  status?: number;
  timestamp: string;
}

export interface PagedResponse<T> {
  content: T[];
  page?: number;
  size?: number;
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  correlationId?: string;
  validationErrors?: { [field: string]: string };
}
