import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiResponse, PagedResponse } from '../models/api-response.model';
import {
  ProductCategoryRequest,
  ProductCategoryResponse,
  ProductRequest,
  ProductResponse,
  ProductSummaryResponse
} from '../models/product.model';

@Injectable({
  providedIn: 'root'
})
export class ProductService {
  private readonly http = inject(HttpClient);
  private readonly productsUrl = `${environment.apiBaseUrl}/products`;
  private readonly categoriesUrl = `${environment.apiBaseUrl}/product-categories`;

  getProducts(
    page: number = 0,
    size: number = environment.defaultPageSize,
    search?: string,
    categoryId?: number | null,
    activeOnly?: boolean
  ): Observable<ApiResponse<PagedResponse<ProductResponse>>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (search && search.trim()) params = params.set('search', search.trim());
    if (categoryId !== undefined && categoryId !== null) params = params.set('categoryId', categoryId.toString());
    if (activeOnly !== undefined && activeOnly !== null) params = params.set('activeOnly', String(activeOnly));

    return this.http.get<ApiResponse<PagedResponse<ProductResponse>>>(this.productsUrl, { params });
  }

  getActiveSummaries(): Observable<ApiResponse<ProductSummaryResponse[]>> {
    return this.http.get<ApiResponse<ProductSummaryResponse[]>>(`${this.productsUrl}/summary`);
  }

  createProduct(request: ProductRequest): Observable<ApiResponse<ProductResponse>> {
    return this.http.post<ApiResponse<ProductResponse>>(this.productsUrl, request);
  }

  updateProduct(id: number, request: ProductRequest): Observable<ApiResponse<ProductResponse>> {
    return this.http.put<ApiResponse<ProductResponse>>(`${this.productsUrl}/${id}`, request);
  }

  updateProductStatus(id: number, isActive: boolean): Observable<ApiResponse<ProductResponse>> {
    return this.http.patch<ApiResponse<ProductResponse>>(`${this.productsUrl}/${id}/status`, { isActive });
  }

  listCategories(): Observable<ApiResponse<ProductCategoryResponse[]>> {
    return this.http.get<ApiResponse<ProductCategoryResponse[]>>(this.categoriesUrl);
  }

  createCategory(request: ProductCategoryRequest): Observable<ApiResponse<ProductCategoryResponse>> {
    return this.http.post<ApiResponse<ProductCategoryResponse>>(this.categoriesUrl, request);
  }

  updateCategory(id: number, request: ProductCategoryRequest): Observable<ApiResponse<ProductCategoryResponse>> {
    return this.http.put<ApiResponse<ProductCategoryResponse>>(`${this.categoriesUrl}/${id}`, request);
  }

  deleteCategory(id: number): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.categoriesUrl}/${id}`);
  }
}
