import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ContactService } from '../../../core/services/contact.service';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';
import {
  ContactResponse,
  CreateContactRequest,
  ContactLinkedSummary
} from '../../../core/models/contact.model';
import { User } from '../../../core/models/user.model';

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-contact-list',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- Header -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Directory</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Contact Management</h2>
          <p class="mt-1 text-sm text-slate-500">Customer directory, company associations, and hierarchy-scoped records ({{ totalElements }} contacts)</p>
        </div>
        <button
          (click)="openCreateModal()"
          class="bg-blue-700 hover:bg-blue-800 text-white font-semibold text-sm px-4 py-2.5 rounded-xl shadow-sm flex items-center gap-2 transition">
          <span class="material-symbols-outlined text-base">person_add</span>
          Add Contact
        </button>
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

      <!-- Search & View Switch -->
      <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs flex flex-wrap items-center justify-between gap-4">
        <div class="flex items-center gap-2 w-full sm:w-96">
          <div class="relative flex-1">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
            <input
              type="text"
              [(ngModel)]="searchQuery"
              (keyup.enter)="onFilterChange()"
              placeholder="Search name, email, company (Enter)..."
              class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-sm text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
          </div>
          <button (click)="onFilterChange()" class="bg-slate-100 hover:bg-slate-200 border border-slate-200 text-slate-700 font-medium text-xs px-3.5 py-2.5 rounded-xl transition">
            Search
          </button>
        </div>

        <div class="flex items-center gap-3">
          <div class="bg-slate-100 border border-slate-200 p-1 rounded-xl flex items-center gap-1">
            <button
              (click)="showArchived = false; onFilterChange()"
              [ngClass]="!showArchived ? 'bg-white text-blue-700 font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3 py-1.5 rounded-lg text-xs transition">
              Active
            </button>
            <button
              (click)="showArchived = true; onFilterChange()"
              [ngClass]="showArchived ? 'bg-amber-600 text-white font-semibold shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3 py-1.5 rounded-lg text-xs transition">
              Archived
            </button>
          </div>

          <button (click)="loadContacts()" class="p-2 bg-white border border-slate-200 rounded-xl text-slate-500 hover:text-blue-700 hover:bg-slate-50 transition" title="Reload">
            <span class="material-symbols-outlined text-base" [ngClass]="{'animate-spin': isLoading}">sync</span>
          </button>
        </div>
      </div>

      <!-- Contacts Table -->
      <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">
        <div *ngIf="isLoading" class="p-10 text-center text-sm text-slate-500">
          <span class="material-symbols-outlined text-2xl text-blue-700 animate-spin mb-2">progress_activity</span>
          <p>Loading contacts...</p>
        </div>

        <div *ngIf="!isLoading && contacts.length === 0" class="p-12 text-center text-sm text-slate-500">
          No {{ showArchived ? 'archived' : 'active' }} contacts found.
        </div>

        <div *ngIf="!isLoading && contacts.length > 0" class="overflow-x-auto">
          <table class="w-full text-left text-xs text-slate-700">
            <thead class="text-[11px] font-semibold text-slate-500 uppercase bg-slate-50 border-b border-slate-200">
              <tr>
                <th class="py-3.5 px-5">Contact</th>
                <th class="py-3.5 px-5">Company &amp; Role</th>
                <th class="py-3.5 px-5">Owner</th>
                <th class="py-3.5 px-5">Linked</th>
                <th class="py-3.5 px-5">Status</th>
                <th class="py-3.5 px-5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr *ngFor="let c of contacts" class="hover:bg-slate-50/80 transition">
                <td class="py-3.5 px-5">
                  <div class="flex items-center gap-3">
                    <div class="w-9 h-9 rounded-full bg-blue-50 border border-blue-200 text-blue-700 font-bold text-xs flex items-center justify-center shrink-0">
                      {{ c.firstName.charAt(0) }}
                    </div>
                    <div>
                      <p class="font-semibold text-slate-900">{{ c.fullName }}</p>
                      <p class="text-[11px] text-slate-500">{{ c.email }} <span *ngIf="c.phone">· {{ c.phone }}</span></p>
                    </div>
                  </div>
                </td>
                <td class="py-3.5 px-5">
                  <p class="font-medium text-slate-800">{{ c.companyName || '—' }}</p>
                  <p class="text-[11px] text-slate-500">{{ c.designation || 'No title' }}</p>
                </td>
                <td class="py-3.5 px-5 text-slate-700">
                  {{ c.ownerName }}
                </td>
                <td class="py-3.5 px-5">
                  <button (click)="openDetailModal(c)" class="inline-flex items-center gap-1.5 bg-blue-50 text-blue-700 border border-blue-200 px-2.5 py-1 rounded-full text-[11px] font-medium hover:bg-blue-100 transition">
                    <span>{{ c.dealCount }} Deals · {{ c.activityCount }} Activities</span>
                  </button>
                </td>
                <td class="py-3.5 px-5">
                  <span *ngIf="!c.isArchived" class="inline-flex items-center gap-1 bg-emerald-50 text-emerald-700 border border-emerald-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                    <span class="material-symbols-outlined text-[13px]">check_circle</span>
                    Active
                  </span>
                  <span *ngIf="c.isArchived" class="inline-flex items-center gap-1 bg-amber-50 text-amber-700 border border-amber-200 text-[11px] px-2.5 py-0.5 rounded-full font-medium">
                    <span class="material-symbols-outlined text-[13px]">archive</span>
                    Archived
                  </span>
                </td>
                <td class="py-3.5 px-5 text-right">
                  <div class="inline-flex items-center gap-2">
                    <button (click)="openEditModal(c)" class="text-blue-700 hover:bg-blue-50 border border-blue-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold transition">
                      Edit
                    </button>
                    <button
                      *ngIf="!c.isArchived"
                      (click)="archive(c)"
                      class="text-amber-700 hover:bg-amber-50 border border-amber-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold transition">
                      Archive
                    </button>
                    <button
                      *ngIf="c.isArchived"
                      (click)="restore(c)"
                      class="text-emerald-700 hover:bg-emerald-50 border border-emerald-200 px-2.5 py-1 rounded-lg text-[11px] font-semibold transition">
                      Restore
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- Pagination -->
        <div *ngIf="totalPages > 1" class="px-5 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
          <span>Page {{ currentPage + 1 }} of {{ totalPages }} ({{ totalElements }} contacts)</span>
          <div class="flex gap-2">
            <button (click)="goToPage(currentPage - 1)" [disabled]="currentPage === 0" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Previous</button>
            <button (click)="goToPage(currentPage + 1)" [disabled]="currentPage + 1 >= totalPages" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Next</button>
          </div>
        </div>
      </div>

      <!-- CREATE / EDIT MODAL -->
      <div *ngIf="showModal" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-lg p-6 shadow-2xl text-slate-900">
          <div class="flex items-center justify-between mb-4 pb-3 border-b border-slate-200">
            <h3 class="text-lg font-semibold text-slate-950">{{ isEditMode ? 'Edit Contact' : 'New Contact' }}</h3>
            <button (click)="showModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>

          <div *ngIf="modalError" class="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs">
            {{ modalError }}
          </div>

          <form (ngSubmit)="saveContact()" class="space-y-3.5">
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">First Name *</label>
                <input type="text" [(ngModel)]="form.firstName" name="firstName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Last Name *</label>
                <input type="text" [(ngModel)]="form.lastName" name="lastName" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
            </div>

            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Email *</label>
                <input type="email" [(ngModel)]="form.email" name="email" required class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Phone</label>
                <input type="text" [(ngModel)]="form.phone" name="phone" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
            </div>

            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Company Name</label>
                <input type="text" [(ngModel)]="form.companyName" name="companyName" placeholder="e.g. Acme Corp" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Designation / Title</label>
                <input type="text" [(ngModel)]="form.designation" name="designation" placeholder="e.g. VP Engineering" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
              </div>
            </div>

            <div *ngIf="!userContext.isEmployee() && assignableOwners.length > 0">
              <label class="block text-xs font-medium text-slate-700 mb-1">Assigned Owner</label>
              <select [(ngModel)]="form.ownerId" name="ownerId" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100">
                <option [ngValue]="null">Me (Default)</option>
                <option *ngFor="let u of assignableOwners" [ngValue]="u.id">{{ u.fullName || (u.firstName + ' ' + u.lastName) }} ({{ u.role }})</option>
              </select>
            </div>

            <div>
              <label class="block text-xs font-medium text-slate-700 mb-1">Notes</label>
              <textarea [(ngModel)]="form.notes" name="notes" rows="2" class="w-full bg-white border border-slate-300 rounded-xl px-3 py-2 text-xs text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100"></textarea>
            </div>

            <div class="flex items-center justify-end gap-3 pt-3 border-t border-slate-200">
              <button type="button" (click)="showModal = false" class="px-4 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50">Cancel</button>
              <button type="submit" [disabled]="isSaving" class="bg-blue-700 hover:bg-blue-800 disabled:opacity-60 text-white text-xs font-semibold px-4 py-2 rounded-xl transition">
                {{ isSaving ? 'Saving...' : (isEditMode ? 'Update Contact' : 'Create Contact') }}
              </button>
            </div>
          </form>
        </div>
      </div>

      <!-- CONTACT DETAIL / LINKED ENTITIES MODAL -->
      <div *ngIf="showDetailModal && selectedContact" class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 backdrop-blur-xs p-4">
        <div class="bg-white border border-slate-200 rounded-2xl w-full max-w-md p-6 shadow-2xl space-y-4 text-slate-900">
          <div class="flex items-center justify-between border-b border-slate-200 pb-3">
            <div>
              <h3 class="text-base font-bold text-slate-950">{{ selectedContact.fullName }}</h3>
              <p class="text-[11px] text-slate-500">{{ selectedContact.designation || 'Contact' }} · {{ selectedContact.companyName || 'Independent' }}</p>
            </div>
            <button (click)="showDetailModal = false" class="text-slate-400 hover:text-slate-700">✕</button>
          </div>

          <div class="text-xs space-y-1.5 text-slate-700">
            <p><span class="text-slate-500 font-medium">Email:</span> {{ selectedContact.email }}</p>
            <p><span class="text-slate-500 font-medium">Phone:</span> {{ selectedContact.phone || '—' }}</p>
            <p><span class="text-slate-500 font-medium">Owner:</span> {{ selectedContact.ownerName }}</p>
            <p><span class="text-slate-500 font-medium">Notes:</span> {{ selectedContact.notes || 'None' }}</p>
          </div>

          <div *ngIf="linkedSummary" class="grid grid-cols-2 gap-3 pt-2">
            <div class="bg-slate-50 border border-slate-200 rounded-xl p-3">
              <span class="text-[11px] text-slate-500">Linked Deals</span>
              <p class="text-lg font-bold text-blue-700">{{ linkedSummary.dealCount }}</p>
            </div>
            <div class="bg-slate-50 border border-slate-200 rounded-xl p-3">
              <span class="text-[11px] text-slate-500">Logged Activities</span>
              <p class="text-lg font-bold text-slate-900">{{ linkedSummary.activityCount }}</p>
            </div>
            <div class="bg-slate-50 border border-slate-200 rounded-xl p-3">
              <span class="text-[11px] text-slate-500">Tasks</span>
              <p class="text-lg font-bold text-slate-900">{{ linkedSummary.taskCount }}</p>
            </div>
            <div class="bg-slate-50 border border-slate-200 rounded-xl p-3">
              <span class="text-[11px] text-slate-500">Meetings</span>
              <p class="text-lg font-bold text-slate-900">{{ linkedSummary.meetingCount }}</p>
            </div>
          </div>
        </div>
      </div>

    </div>
  `
})
export class ContactListComponent implements OnInit {
  private contactService = inject(ContactService);
  private userService = inject(UserService);
  private route = inject(ActivatedRoute);
  userContext = inject(UserContextService);

  contacts: ContactResponse[] = [];
  assignableOwners: User[] = [];

  searchQuery = '';
  showArchived = false;
  currentPage = 0;
  totalPages = 0;
  totalElements = 0;

  isLoading = false;
  isSaving = false;
  showModal = false;
  isEditMode = false;
  editingId: number | null = null;

  showDetailModal = false;
  selectedContact: ContactResponse | null = null;
  linkedSummary: ContactLinkedSummary | null = null;

  bannerError = '';
  bannerSuccess = '';
  modalError = '';

  form: CreateContactRequest = {
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    designation: '',
    companyName: '',
    notes: '',
    ownerId: null
  };

  ngOnInit() {
    this.route.queryParamMap.subscribe(params => {
      const q = params.get('search');
      if (q !== null) {
        this.searchQuery = q;
        this.currentPage = 0;
      }
      this.loadContacts();
    });
    if (!this.userContext.isEmployee()) {
      this.userService.getUsers(0, 100, undefined, undefined, undefined, true).subscribe({
        next: (res) => (this.assignableOwners = res?.data?.content || [])
      });
    }
  }

  loadContacts() {
    this.isLoading = true;
    this.bannerError = '';
    this.contactService.getContacts(this.currentPage, 10, this.searchQuery, this.showArchived).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.contacts = res?.data?.content || [];
        this.totalPages = res?.data?.totalPages || 0;
        this.totalElements = res?.data?.totalElements || 0;
      },
      error: (err) => {
        this.isLoading = false;
        this.bannerError = err?.error?.message || 'Failed to load contacts.';
      }
    });
  }

  onFilterChange() {
    this.currentPage = 0;
    this.loadContacts();
  }

  goToPage(page: number) {
    if (page < 0 || page >= this.totalPages) return;
    this.currentPage = page;
    this.loadContacts();
  }

  openCreateModal() {
    this.isEditMode = false;
    this.editingId = null;
    this.modalError = '';
    this.form = { firstName: '', lastName: '', email: '', phone: '', designation: '', companyName: '', notes: '', ownerId: null };
    this.showModal = true;
  }

  openEditModal(contact: ContactResponse) {
    this.isEditMode = true;
    this.editingId = contact.id;
    this.modalError = '';
    this.form = {
      firstName: contact.firstName,
      lastName: contact.lastName,
      email: contact.email,
      phone: contact.phone || '',
      designation: contact.designation || '',
      companyId: contact.companyId ?? null,
      companyName: contact.companyName || '',
      notes: contact.notes || '',
      ownerId: contact.ownerId
    };
    this.showModal = true;
  }

  saveContact() {
    this.modalError = '';
    this.isSaving = true;

    const payload: CreateContactRequest = {
      ...this.form,
      firstName: this.form.firstName.trim(),
      lastName: this.form.lastName.trim(),
      email: this.form.email.trim(),
      phone: this.form.phone?.trim() || undefined,
      designation: this.form.designation?.trim() || undefined,
      companyName: this.form.companyName?.trim() || undefined,
      notes: this.form.notes?.trim() || undefined
    };

    const req$ = this.isEditMode && this.editingId !== null
      ? this.contactService.updateContact(this.editingId, payload)
      : this.contactService.createContact(payload);

    req$.subscribe({
      next: (res) => {
        this.isSaving = false;
        this.showModal = false;
        this.bannerSuccess = res?.message || 'Contact saved.';
        this.loadContacts();
      },
      error: (err) => {
        this.isSaving = false;
        this.modalError = err?.error?.message || 'Failed to save contact.';
      }
    });
  }

  archive(contact: ContactResponse) {
    this.contactService.archiveContact(contact.id).subscribe({
      next: (res) => {
        this.bannerSuccess = res?.message || 'Contact archived.';
        this.loadContacts();
      },
      error: (err) => (this.bannerError = err?.error?.message || 'Failed to archive contact.')
    });
  }

  restore(contact: ContactResponse) {
    this.contactService.restoreContact(contact.id).subscribe({
      next: (res) => {
        this.bannerSuccess = res?.message || 'Contact restored.';
        this.loadContacts();
      },
      error: (err) => (this.bannerError = err?.error?.message || 'Failed to restore contact.')
    });
  }

  openDetailModal(contact: ContactResponse) {
    this.selectedContact = contact;
    this.linkedSummary = null;
    this.showDetailModal = true;
    this.contactService.getLinkedEntities(contact.id).subscribe({
      next: (res) => (this.linkedSummary = res?.data || null)
    });
  }
}
