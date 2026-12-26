import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProductService } from '../../../core/services/product.service';
import { SettingsService } from '../../../core/services/settings.service';
import { UserContextService } from '../../../core/services/user-context.service';
import {
  ProductCategoryRequest,
  ProductCategoryResponse,
  ProductRequest,
  ProductResponse
} from '../../../core/models/product.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-product-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- Header -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Catalog</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Products &amp; Services Catalog</h2>
          <p class="mt-1 text-sm text-slate-500">Manage SKUs, pricing, tax rates, and service categories ({{ totalElements }} items)</p>
        </div>

        <div class="flex items-center gap-3">
          <div class="bg-slate-100 border border-slate-200 p-1 rounded-xl flex items-center gap-1">
            <button
              (click)="activeTab = 'PRODUCTS'"
              [ngClass]="activeTab === 'PRODUCTS' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs transition">
              Products
            </button>
            <button
              (click)="activeTab = 'CATEGORIES'"
              [ngClass]="activeTab === 'CATEGORIES' ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs transition">
              Categories ({{ categories.length }})
            </button>
          </div>

          <button
            *ngIf="canManageCatalog && activeTab === 'PRODUCTS'"
            (click)="openCreateProductModal()"
            class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-1.5 transition">
            <span class="material-symbols-outlined text-base">add</span>
            New Product
          </button>

          <button
            *ngIf="canManageCatalog && activeTab === 'CATEGORIES'"
            (click)="openCreateCategoryModal()"
            class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-1.5 transition">
            <span class="material-symbols-outlined text-base">add</span>
            New Category
          </button>
        </div>
      </div>

      <!-- Banners -->
      <div *ngIf="bannerError" class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center justify-between">
        <div class="flex items-center gap-2">
          <span class="material-symbols-outlined text-base text-rose-600">error_outline</span>
          <span>{{ bannerError }}</span>
        </div>
        <button (click)="bannerError = ''" class="text-rose-500 hover:text-rose-800 font-semibold">✕</button>
      </div>

      <div *ngIf="bannerSuccess" class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between">
        <div class="flex items-center gap-2">
          <span class="material-symbols-outlined text-base text-emerald-600">check_circle</span>
          <span>{{ bannerSuccess }}</span>
        </div>
        <button (click)="bannerSuccess = ''" class="text-emerald-600 hover:text-emerald-900 font-semibold">✕</button>
      </div>

      <!-- TAB 1: PRODUCTS -->
      <div *ngIf="activeTab === 'PRODUCTS'" class="space-y-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center justify-between gap-4">
          <div class="flex items-center gap-2 w-full sm:w-96">
            <div class="relative flex-1">
              <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
              <input
                type="text"
                [(ngModel)]="searchQuery"
                (keyup.enter)="onFilterChange()"
                placeholder="Search name or SKU (Enter)..."
                class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-sm text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              />
            </div>
            <button (click)="onFilterChange()" class="bg-slate-100 hover:bg-slate-200 border border-slate-200 text-slate-700 font-medium text-xs px-3.5 py-2.5 rounded-xl transition">Search</button>
          </div>

          <div class="flex flex-wrap items-center gap-3">
            <select [(ngModel)]="selectedCategoryId" (change)="onFilterChange()" class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5">
              <option [ngValue]="null">All Categories</option>
              <option *ngFor="let cat of categories" [ngValue]="cat.id">{{ cat.name }}</option>
            </select>

            <select [(ngModel)]="statusFilter" (change)="onFilterChange()" class="bg-white border border-slate-200 text-xs text-slate-700 rounded-xl px-3 py-2.5">
              <option value="ALL">All Statuses</option>
              <option value="ACTIVE">Active Only</option>
              <option value="INACTIVE">Inactive Only</option>
            </select>

            <button (click)="loadProducts()" class="p-2 bg-white border border-slate-200 rounded-xl text-slate-500 hover:text-blue-700 hover:bg-slate-50 transition">
              <span class="material-symbols-outlined text-base" [ngClass]="{'animate-spin': isLoading}">sync</span>
            </button>
          </div>
        </div>

        <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
          <div *ngIf="isLoading" class="p-10 text-center text-sm text-slate-500">Loading products...</div>
          <div *ngIf="!isLoading && products.length === 0" class="p-12 text-center text-sm text-slate-500">
            No products found. {{ categories.length === 0 ? 'Create a category first, then add products.' : '' }}
          </div>

          <div *ngIf="!isLoading && products.length > 0" class="overflow-x-auto">
            <table class="w-full text-left text-xs text-slate-700">
              <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
                <tr>
                  <th class="py-3.5 px-5">Product / Service</th>
                  <th class="py-3.5 px-5">SKU</th>
                  <th class="py-3.5 px-5">Category</th>
                  <th class="py-3.5 px-5">Unit Price</th>
                  <th class="py-3.5 px-5">Tax Rate</th>
                  <th class="py-3.5 px-5">Status</th>
                  <th class="py-3.5 px-5 text-right" *ngIf="canManageCatalog">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr *ngFor="let p of products" class="hover:bg-slate-50/80 transition">
                  <td class="py-3.5 px-5">
                    <p class="font-semibold text-slate-900">{{ p.name }}</p>
                    <p class="text-[11px] text-slate-500 truncate max-w-xs">{{ p.description || '—' }}</p>
                  </td>
                  <td class="py-3.5 px-5">
                    <span class="bg-slate-100 border border-slate-200 text-slate-700 font-mono text-[11px] px-2 py-0.5 rounded-md">{{ p.sku }}</span>
                  </td>
                  <td class="py-3.5 px-5 text-slate-700">{{ p.categoryName }}</td>
                  <td class="py-3.5 px-5 font-bold text-blue-700">{{ p.price | currency:settingsService.activeCurrency():'symbol':'1.2-2' }}</td>
                  <td class="py-3.5 px-5 text-slate-700">{{ p.taxRate }}%</td>
                  <td class="py-3.5 px-5">
                    <span *ngIf="p.isActive" class="inline-flex items-center gap-1 bg-emerald-50 text-emerald-700 border border-emerald-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                      <span class="material-symbols-outlined text-[13px]">check_circle</span> Active
                    </span>
                    <span *ngIf="!p.isActive" class="inline-flex items-center gap-1 bg-rose-50 text-rose-700 border border-rose-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                      <span class="material-symbols-outlined text-[13px]">cancel</span> Inactive
                    </span>
                  </td>
                  <td class="py-3.5 px-5 text-right" *ngIf="canManageCatalog">
                    <div class="inline-flex items-center gap-2">
                      <button (click)="openEditProductModal(p)" class="text-blue-700 hover:bg-blue-50 border border-blue-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold">Edit</button>
                      <button
                        (click)="toggleProductStatus(p)"
                        [ngClass]="p.isActive ? 'text-rose-700 hover:bg-rose-50 border-rose-200' : 'text-emerald-700 hover:bg-emerald-50 border-emerald-200'"
                        class="border px-2.5 py-1 rounded-lg text-[11px] font-semibold">
                        {{ p.isActive ? 'Deactivate' : 'Activate' }}
                      </button>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div *ngIf="totalPages > 1" class="px-5 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
            <span>Page {{ currentPage + 1 }} of {{ totalPages }}</span>
            <div class="flex gap-2">
              <button (click)="goToPage(currentPage - 1)" [disabled]="currentPage === 0" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Previous</button>
              <button (click)="goToPage(currentPage + 1)" [disabled]="currentPage + 1 >= totalPages" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Next</button>
            </div>
          </div>
        </div>
      </div>

      <!-- TAB 2: CATEGORIES -->
      <div *ngIf="activeTab === 'CATEGORIES'" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        <div *ngIf="categories.length === 0" class="col-span-full bg-white border border-slate-200/80 rounded-2xl p-10 text-center text-sm text-slate-500">
          No categories created yet.
        </div>

        <div *ngFor="let cat of categories" class="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs hover:shadow-md transition flex flex-col justify-between space-y-4">
          <div>
            <div class="flex items-center justify-between gap-2">
              <h3 class="text-sm font-bold text-slate-950">{{ cat.name }}</h3>
              <span class="bg-blue-50 text-blue-700 border border-blue-200 text-[11px] px-2.5 py-0.5 rounded-full font-semibold">
                {{ cat.productCount }} Products
              </span>
            </div>
            <p class="text-xs text-slate-500 mt-1.5">{{ cat.description || 'No description.' }}</p>
          </div>

          <div *ngIf="canManageCatalog" class="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button (click)="openEditCategoryModal(cat)" class="text-blue-700 hover:bg-blue-50 border border-blue-200 px-3 py-1 rounded-lg text-[11px] font-semibold">Edit</button>
            <button (click)="deleteCategory(cat)" class="text-rose-700 hover:bg-rose-50 border border-rose-200 px-3 py-1 rounded-lg text-[11px] font-semibold">Delete</button>
          </div>
        </div>
      </div>

      <!-- PRODUCT MODAL -->
      <div *ngIf="showProductModal" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-lg p-6 shadow-2xl text-slate-900">
          <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-200">
            <h3 class="text-lg font-semibold text-slate-950">{{ editingProductId ? 'Edit Product' : 'Create Product' }}</h3>
            <button (click)="showProductModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>

          <div *ngIf="modalError" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{{ modalError }}</div>

          <form (ngSubmit)="saveProduct()" class="space-y-3.5">
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Product Name *</label>
                <input type="text" [(ngModel)]="productForm.name" name="name" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">SKU *</label>
                <input type="text" [(ngModel)]="productForm.sku" name="sku" required placeholder="e.g. CRM-PRO-01" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Category *</label>
              <select [(ngModel)]="productForm.categoryId" name="categoryId" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
                <option [ngValue]="null" disabled>Select a category...</option>
                <option *ngFor="let cat of categories" [ngValue]="cat.id">{{ cat.name }}</option>
              </select>
            </div>

            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Unit Price ($) *</label>
                <input type="number" step="0.01" min="0.01" [(ngModel)]="productForm.price" name="price" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Tax Rate (%)</label>
                <input type="number" step="0.01" min="0" max="100" [(ngModel)]="productForm.taxRate" name="taxRate" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Description</label>
              <textarea [(ngModel)]="productForm.description" name="description" rows="2" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100"></textarea>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
              <button type="button" (click)="showProductModal = false" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 disabled:opacity-60 text-white text-xs font-semibold px-4 py-2 rounded-xl">
                {{ isSaving ? 'Saving...' : 'Save Product' }}
              </button>
            </div>
          </form>
        </div>
      </div>

      <!-- CATEGORY MODAL -->
      <div *ngIf="showCategoryModal" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl text-slate-900">
          <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-200">
            <h3 class="text-lg font-semibold text-slate-950">{{ editingCategoryId ? 'Edit Category' : 'New Category' }}</h3>
            <button (click)="showCategoryModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>

          <div *ngIf="modalError" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">{{ modalError }}</div>

          <form (ngSubmit)="saveCategory()" class="space-y-3.5">
            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Category Name *</label>
              <input type="text" [(ngModel)]="categoryForm.name" name="catName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
            </div>
            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Description</label>
              <textarea [(ngModel)]="categoryForm.description" name="catDesc" rows="2" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100"></textarea>
            </div>
            <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
              <button type="button" (click)="showCategoryModal = false" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 disabled:opacity-60 text-white text-xs font-semibold px-4 py-2 rounded-xl">
                {{ isSaving ? 'Saving...' : 'Save Category' }}
              </button>
            </div>
          </form>
        </div>
      </div>

    </div>
  `
})
export class ProductListComponent implements OnInit {
  private productService = inject(ProductService);
  readonly settingsService = inject(SettingsService);
  userContext = inject(UserContextService);

  activeTab: 'PRODUCTS' | 'CATEGORIES' = 'PRODUCTS';
  products: ProductResponse[] = [];
  categories: ProductCategoryResponse[] = [];

  searchQuery = '';
  selectedCategoryId: number | null = null;
  statusFilter = 'ALL';
  currentPage = 0;
  totalPages = 0;
  totalElements = 0;

  isLoading = false;
  isSaving = false;
  showProductModal = false;
  editingProductId: number | null = null;

  showCategoryModal = false;
  editingCategoryId: number | null = null;

  bannerError = '';
  bannerSuccess = '';
  modalError = '';

  productForm: ProductRequest = {
    name: '',
    description: '',
    sku: '',
    categoryId: null,
    price: 0,
    taxRate: 0,
    isActive: true
  };

  categoryForm: ProductCategoryRequest = { name: '', description: '' };

  get canManageCatalog(): boolean {
    return this.userContext.isSuperAdmin() || this.userContext.isAdmin();
  }

  ngOnInit() {
    this.loadCategories();
    this.loadProducts();
  }

  loadCategories() {
    this.productService.listCategories().subscribe({
      next: (res) => (this.categories = res?.data || [])
    });
  }

  loadProducts() {
    this.isLoading = true;
    this.bannerError = '';
    const activeOnly =
      this.statusFilter === 'ACTIVE' ? true :
      this.statusFilter === 'INACTIVE' ? false : undefined;

    this.productService.getProducts(this.currentPage, 10, this.searchQuery, this.selectedCategoryId, activeOnly).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.products = res?.data?.content || [];
        this.totalPages = res?.data?.totalPages || 0;
        this.totalElements = res?.data?.totalElements || 0;
      },
      error: (err) => {
        this.isLoading = false;
        this.bannerError = err?.error?.message || 'Failed to load products.';
      }
    });
  }

  onFilterChange() {
    this.currentPage = 0;
    this.loadProducts();
  }

  goToPage(page: number) {
    if (page < 0 || page >= this.totalPages) return;
    this.currentPage = page;
    this.loadProducts();
  }

  openCreateProductModal() {
    this.editingProductId = null;
    this.modalError = '';
    this.productForm = {
      name: '',
      description: '',
      sku: '',
      categoryId: this.categories.length > 0 ? this.categories[0].id : null,
      price: 100,
      taxRate: 0,
      isActive: true
    };
    this.showProductModal = true;
  }

  openEditProductModal(p: ProductResponse) {
    this.editingProductId = p.id;
    this.modalError = '';
    this.productForm = {
      name: p.name,
      description: p.description || '',
      sku: p.sku,
      categoryId: p.categoryId,
      price: p.price,
      taxRate: p.taxRate,
      isActive: p.isActive
    };
    this.showProductModal = true;
  }

  saveProduct() {
    this.modalError = '';
    this.isSaving = true;
    const req$ = this.editingProductId
      ? this.productService.updateProduct(this.editingProductId, this.productForm)
      : this.productService.createProduct(this.productForm);

    req$.subscribe({
      next: (res) => {
        this.isSaving = false;
        this.showProductModal = false;
        this.bannerSuccess = res?.message || 'Product saved.';
        this.loadProducts();
        this.loadCategories();
      },
      error: (err) => {
        this.isSaving = false;
        this.modalError = err?.error?.message || 'Failed to save product.';
      }
    });
  }

  toggleProductStatus(p: ProductResponse) {
    this.productService.updateProductStatus(p.id, !p.isActive).subscribe({
      next: (res) => {
        this.bannerSuccess = res?.message || 'Product status updated.';
        this.loadProducts();
      },
      error: (err) => (this.bannerError = err?.error?.message || 'Failed to update status.')
    });
  }

  openCreateCategoryModal() {
    this.editingCategoryId = null;
    this.modalError = '';
    this.categoryForm = { name: '', description: '' };
    this.showCategoryModal = true;
  }

  openEditCategoryModal(cat: ProductCategoryResponse) {
    this.editingCategoryId = cat.id;
    this.modalError = '';
    this.categoryForm = { name: cat.name, description: cat.description || '' };
    this.showCategoryModal = true;
  }

  saveCategory() {
    this.modalError = '';
    this.isSaving = true;
    const req$ = this.editingCategoryId
      ? this.productService.updateCategory(this.editingCategoryId, this.categoryForm)
      : this.productService.createCategory(this.categoryForm);

    req$.subscribe({
      next: (res) => {
        this.isSaving = false;
        this.showCategoryModal = false;
        this.bannerSuccess = res?.message || 'Category saved.';
        this.loadCategories();
      },
      error: (err) => {
        this.isSaving = false;
        this.modalError = err?.error?.message || 'Failed to save category.';
      }
    });
  }

  deleteCategory(cat: ProductCategoryResponse) {
    this.productService.deleteCategory(cat.id).subscribe({
      next: (res) => {
        this.bannerSuccess = res?.message || 'Category deleted.';
        this.loadCategories();
      },
      error: (err) => (this.bannerError = err?.error?.message || 'Cannot delete category.')
    });
  }
}
