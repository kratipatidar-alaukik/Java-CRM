export interface ProductCategoryResponse {
  id: number;
  name: string;
  description?: string;
  productCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface ProductCategoryRequest {
  name: string;
  description?: string;
}

export interface ProductResponse {
  id: number;
  name: string;
  description?: string;
  sku: string;
  categoryId: number;
  categoryName: string;
  price: number;
  taxRate: number;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ProductSummaryResponse {
  id: number;
  name: string;
  sku: string;
  categoryName: string;
  price: number;
  taxRate: number;
}

export interface ProductRequest {
  name: string;
  description?: string;
  sku: string;
  categoryId: number | null;
  price: number;
  taxRate: number;
  isActive?: boolean;
}
