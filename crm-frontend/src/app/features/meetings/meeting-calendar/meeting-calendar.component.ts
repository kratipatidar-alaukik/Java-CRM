import { Component, DestroyRef, OnInit, computed, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, Subscription, debounceTime, distinctUntilChanged, finalize } from 'rxjs';
import { MeetingService } from '../../../core/services/meeting.service';
import { ContactService } from '../../../core/services/contact.service';
import { UserService } from '../../../core/services/user.service';
import { UserContextService } from '../../../core/services/user-context.service';
import { ContactSummaryResponse } from '../../../core/models/contact.model';
import { User } from '../../../core/models/user.model';
import {
  CalendarEventResponse,
  CreateMeetingRequest,
  MeetingParticipantRequest,
  MeetingResponse,
  MeetingStatus,
  MeetingSummaryResponse,
  MeetingType,
  ParticipantStatus,
  UpdateMeetingRequest
} from '../../../core/models/meeting.model';

interface CalendarDayCell {
  date: Date;
  isoDate: string;
  dayNumber: number;
  isCurrentMonth: boolean;
  isToday: boolean;
  events: CalendarEventResponse[];
}

@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-meeting-calendar',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="space-y-6 max-w-[1400px] mx-auto text-slate-900">

      <!-- HEADER -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-sm font-medium text-blue-700">Schedule</p>
          <h2 class="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Meetings &amp; Calendar</h2>
          <p class="mt-1 text-sm text-slate-500">
            Schedule client calls, detect organizer conflicts, manage RSVPs, and view unified CRM events.
          </p>
        </div>

        <div class="flex items-center gap-3">
          <div class="inline-flex rounded-xl bg-slate-100 border border-slate-200 p-1">
            <button
              (click)="switchView('CALENDAR')"
              [ngClass]="activeView() === 'CALENDAR' ? 'bg-white text-blue-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition flex items-center gap-1.5">
              <span class="material-symbols-outlined text-base">calendar_month</span>
              Calendar
            </button>
            <button
              (click)="switchView('LIST')"
              [ngClass]="activeView() === 'LIST' ? 'bg-white text-blue-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'"
              class="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition flex items-center gap-1.5">
              <span class="material-symbols-outlined text-base">view_list</span>
              Meetings List
            </button>
          </div>

          <button
            (click)="openCreateModal()"
            class="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-blue-700 hover:bg-blue-800 text-white text-sm font-semibold shadow-sm transition">
            <span class="material-symbols-outlined text-base">add</span>
            Schedule Meeting
          </button>
        </div>
      </div>

      <!-- ALERTS -->
      @if (errorMessage()) {
        <div class="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center justify-between">
          <span>{{ errorMessage() }}</span>
          <button (click)="errorMessage.set('')" class="text-rose-600 hover:text-rose-900 font-semibold">✕</button>
        </div>
      }
      @if (successMessage()) {
        <div class="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between">
          <span>{{ successMessage() }}</span>
          <button (click)="successMessage.set('')" class="text-emerald-700 hover:text-emerald-950 font-semibold">✕</button>
        </div>
      }

      <!-- KPI SUMMARY CARDS -->
      <div class="grid grid-cols-2 lg:grid-cols-5 gap-4">
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Total Meetings</p>
          <p class="text-2xl font-bold text-slate-950 mt-1">{{ summary().totalMeetings }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Today's Schedule</p>
          <p class="text-2xl font-bold text-blue-700 mt-1">{{ summary().todayMeetings }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Scheduled</p>
          <p class="text-2xl font-bold text-sky-700 mt-1">{{ summary().scheduledMeetings }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Completed</p>
          <p class="text-2xl font-bold text-emerald-700 mt-1">{{ summary().completedMeetings }}</p>
        </div>
        <div class="bg-white border border-slate-200/80 rounded-2xl p-4 shadow-xs">
          <p class="text-xs text-slate-500 font-medium">Cancelled</p>
          <p class="text-2xl font-bold text-rose-700 mt-1">{{ summary().cancelledMeetings }}</p>
        </div>
      </div>

      <!-- CALENDAR VIEW -->
      @if (activeView() === 'CALENDAR') {
        <div class="grid grid-cols-1 xl:grid-cols-3 gap-5">

          <!-- MONTHLY GRID -->
          <div class="xl:col-span-2 bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs space-y-4">
            <div class="flex flex-wrap items-center justify-between gap-3">
              <div class="flex items-center gap-2">
                <button (click)="changeMonth(-1)" class="p-2 rounded-xl bg-slate-50 border border-slate-200 hover:bg-slate-100 text-slate-700">
                  <span class="material-symbols-outlined text-base">chevron_left</span>
                </button>
                <h3 class="text-base font-semibold text-slate-950 min-w-[160px] text-center">{{ currentMonthLabel() }}</h3>
                <button (click)="changeMonth(1)" class="p-2 rounded-xl bg-slate-50 border border-slate-200 hover:bg-slate-100 text-slate-700">
                  <span class="material-symbols-outlined text-base">chevron_right</span>
                </button>
                <button (click)="goToToday()" class="ml-2 px-3 py-1.5 rounded-xl bg-slate-50 border border-slate-200 hover:border-blue-300 hover:text-blue-700 text-xs font-semibold text-slate-700">
                  Today
                </button>
              </div>

              <div class="flex items-center gap-4 text-xs">
                <label class="flex items-center gap-1.5 cursor-pointer text-slate-700">
                  <input type="checkbox" [ngModel]="includeTasks()" (ngModelChange)="toggleCalendarFilter('TASKS', $event)" class="accent-amber-600">
                  <span class="w-2 h-2 rounded-full bg-amber-500"></span>
                  Tasks
                </label>
                <label class="flex items-center gap-1.5 cursor-pointer text-slate-700">
                  <input type="checkbox" [ngModel]="includeFollowUps()" (ngModelChange)="toggleCalendarFilter('FOLLOW_UPS', $event)" class="accent-emerald-600">
                  <span class="w-2 h-2 rounded-full bg-emerald-500"></span>
                  Follow-Ups
                </label>
                <span class="flex items-center gap-1.5 text-slate-700">
                  <span class="w-2 h-2 rounded-full bg-blue-600"></span>
                  Meetings
                </span>
              </div>
            </div>

            <div class="grid grid-cols-7 gap-1.5 text-center text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              @for (dayName of weekDays; track dayName) {
                <div class="py-1.5">{{ dayName }}</div>
              }
            </div>

            <div class="grid grid-cols-7 gap-1.5">
              @for (cell of calendarCells(); track cell.isoDate) {
                <button
                  type="button"
                  (click)="selectDay(cell.isoDate)"
                  [ngClass]="{
                    'border-blue-500 bg-blue-50/70 ring-1 ring-blue-200': selectedDayIso() === cell.isoDate,
                    'border-slate-200 bg-white hover:border-blue-300 hover:bg-slate-50/60': selectedDayIso() !== cell.isoDate && cell.isCurrentMonth,
                    'border-slate-100 bg-slate-50 opacity-55': selectedDayIso() !== cell.isoDate && !cell.isCurrentMonth
                  }"
                  class="min-h-[88px] rounded-xl border p-2 text-left flex flex-col justify-between transition">
                  <div class="flex items-center justify-between w-full">
                    <span
                      [ngClass]="cell.isToday ? 'bg-blue-700 text-white px-1.5 py-0.5 rounded-md' : 'text-slate-700'"
                      class="text-xs font-semibold">
                      {{ cell.dayNumber }}
                    </span>
                    @if (cell.events.length > 0) {
                      <span class="text-[10px] text-slate-500 font-medium">{{ cell.events.length }}</span>
                    }
                  </div>

                  <div class="space-y-1 mt-1.5 w-full">
                    @for (ev of cell.events.slice(0, 2); track ev.eventKey) {
                      <div [ngClass]="getCalendarBadgeClass(ev.eventType)" class="text-[10px] px-1.5 py-0.5 rounded truncate font-medium">
                        {{ ev.title }}
                      </div>
                    }
                    @if (cell.events.length > 2) {
                      <div class="text-[10px] text-slate-500 font-medium pl-1">+{{ cell.events.length - 2 }} more</div>
                    }
                  </div>
                </button>
              }
            </div>
          </div>

          <!-- SELECTED DAY AGENDA PANEL -->
          <div class="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs flex flex-col justify-between space-y-4">
            <div class="space-y-4">
              <div class="flex items-center justify-between pb-3 border-b border-slate-200">
                <div>
                  <p class="text-[11px] text-slate-500 uppercase tracking-wider font-semibold">Day Agenda</p>
                  <h3 class="text-base font-bold text-slate-950 mt-0.5">{{ selectedDayLabel() }}</h3>
                </div>
                <button
                  (click)="openCreateModalForDate(selectedDayIso())"
                  class="px-3 py-1.5 rounded-xl bg-blue-50 hover:bg-blue-100 border border-blue-200 text-blue-700 text-xs font-semibold transition">
                  + Schedule
                </button>
              </div>

              @if (loadingCalendar()) {
                <p class="text-xs text-slate-500 py-8 text-center">Loading calendar events...</p>
              } @else if (selectedDayEvents().length === 0) {
                <div class="py-10 text-center border border-dashed border-slate-300 rounded-xl bg-slate-50/50">
                  <span class="material-symbols-outlined text-3xl text-slate-400">event_available</span>
                  <p class="text-xs text-slate-500 mt-2">No events scheduled for this date.</p>
                </div>
              } @else {
                <div class="space-y-2.5 max-h-[500px] overflow-y-auto pr-1">
                  @for (ev of selectedDayEvents(); track ev.eventKey) {
                    <div class="p-3.5 rounded-xl bg-slate-50/80 border border-slate-200 space-y-1.5">
                      <div class="flex items-center justify-between gap-2">
                        <span [ngClass]="getCalendarBadgeClass(ev.eventType)" class="text-[10px] px-2 py-0.5 rounded-full font-semibold">
                          {{ formatLabel(ev.eventType) }}
                        </span>
                        <span class="text-[11px] text-slate-500">{{ ev.startTime | date:'shortTime' }}</span>
                      </div>
                      <p class="text-xs font-semibold text-slate-950">{{ ev.title }}</p>
                      @if (ev.subtitle) {
                        <p class="text-[11px] text-slate-600 line-clamp-2">{{ ev.eventType === 'FOLLOW_UP' ? ev.subtitle : formatLabel(ev.subtitle) }}</p>
                      }
                      <div class="flex items-center justify-between text-[11px] text-slate-500 pt-1">
                        <span>Owner: {{ ev.ownerName || '—' }}</span>
                        <span>{{ formatLabel(ev.status) }}</span>
                      </div>
                      @if (ev.eventType === 'MEETING') {
                        <div class="pt-1 flex items-center justify-between gap-2">
                          @if (safeExternalUrl(ev.locationOrLink); as joinHref) {
                            <a [href]="joinHref" target="_blank" rel="noopener" class="text-[11px] text-blue-700 hover:underline font-semibold">Join Link</a>
                          } @else if (ev.locationOrLink) {
                            <span class="text-[11px] text-slate-500 truncate">{{ ev.locationOrLink }}</span>
                          } @else {
                            <span></span>
                          }
                          <button (click)="editMeetingById(ev.sourceId)" class="text-xs text-blue-700 hover:text-blue-900 font-semibold">
                            Edit / View →
                          </button>
                        </div>
                      }
                    </div>
                  }
                </div>
              }
            </div>
          </div>
        </div>

        <!-- MEETINGS LIST PREVIEW BELOW CALENDAR -->
        <div class="bg-white border border-slate-200/80 rounded-2xl p-5 shadow-xs space-y-4">
          <div class="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-slate-200">
            <div>
              <h3 class="text-base font-semibold text-slate-950">Meetings List</h3>
              <p class="text-xs text-slate-500">All scheduled and completed CRM meetings ({{ totalElements() }}).</p>
            </div>
            <button (click)="switchView('LIST')" class="px-3.5 py-1.5 rounded-xl bg-blue-50 hover:bg-blue-100 border border-blue-200 text-blue-700 text-xs font-semibold transition">
              Open Full Meetings List →
            </button>
          </div>

          @if (loadingList()) {
            <p class="text-xs text-slate-500 py-6 text-center">Loading meetings...</p>
          } @else if (meetings().length === 0) {
            <p class="text-xs text-slate-500 py-6 text-center">No meetings scheduled yet. Click "Schedule Meeting" to add one.</p>
          } @else {
            <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-3">
              @for (m of meetings().slice(0, 6); track m.id) {
                <div class="p-3.5 rounded-xl border border-slate-200 bg-slate-50/60 hover:bg-white hover:border-blue-300 transition flex flex-col justify-between gap-2">
                  <div class="space-y-1.5">
                    <div class="flex items-center justify-between gap-2">
                      <span class="px-2 py-0.5 rounded bg-white border border-slate-200 text-[10px] font-semibold text-slate-700">{{ formatLabel(m.meetingType) }}</span>
                      <span [ngClass]="getStatusBadgeClass(m.status)" class="px-2 py-0.5 rounded-full text-[10px] font-semibold">{{ formatLabel(m.status) }}</span>
                    </div>
                    <p class="text-sm font-semibold text-slate-950 truncate">{{ m.title }}</p>
                    <p class="text-[11px] text-slate-600">{{ m.startTime | date:'MMM d, y, h:mm a' }} – {{ m.endTime | date:'shortTime' }}</p>
                    <p class="text-[11px] text-slate-500 truncate">Organizer: {{ m.organizerName }}@if (m.contactName) { · {{ m.contactName }} }</p>
                  </div>
                  <div class="flex items-center justify-end gap-2 pt-1 border-t border-slate-200/70">
                    @if (safeExternalUrl(m.meetingLink); as joinHref) {
                      <a [href]="joinHref" target="_blank" rel="noopener" class="text-[11px] text-blue-700 hover:underline font-semibold mr-auto">Join Link</a>
                    }
                    <button (click)="openEditModal(m)" class="text-[11px] text-blue-700 hover:text-blue-900 font-semibold">Edit / View</button>
                  </div>
                </div>
              }
            </div>
          }
        </div>
      }

      <!-- MEETINGS LIST VIEW -->
      @if (activeView() === 'LIST') {
        <div class="bg-white border border-slate-200/80 rounded-2xl overflow-hidden shadow-xs">

          <div class="p-4 border-b border-slate-200 flex flex-wrap items-center gap-3">
            <div class="relative flex-1 min-w-[220px]">
              <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-lg">search</span>
              <input
                type="text"
                [ngModel]="searchQuery()"
                (ngModelChange)="onSearchInput($event)"
                (keyup.enter)="loadMeetings(0)"
                placeholder="Search title, description, or location..."
                class="w-full bg-white border border-slate-200 rounded-xl pl-10 pr-3 py-2 text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:border-blue-500" />
            </div>

            <select
              [ngModel]="statusFilter()"
              (ngModelChange)="statusFilter.set($event); loadMeetings(0)"
              class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
              <option value="">All Statuses</option>
              @for (st of meetingStatuses; track st) {
                <option [value]="st">{{ formatLabel(st) }}</option>
              }
            </select>

            <select
              [ngModel]="typeFilter()"
              (ngModelChange)="typeFilter.set($event); loadMeetings(0)"
              class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
              <option value="">All Formats</option>
              @for (tp of meetingTypes; track tp) {
                <option [value]="tp">{{ formatLabel(tp) }}</option>
              }
            </select>

            <select
              [ngModel]="sortDir()"
              (ngModelChange)="sortDir.set($event); loadMeetings(0)"
              class="bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs text-slate-700">
              <option value="desc">Newest / Latest First</option>
              <option value="asc">Oldest / Soonest First</option>
            </select>

            <button (click)="resetListFilters()" class="px-3.5 py-2 rounded-xl bg-white hover:bg-slate-50 border border-slate-200 text-xs font-semibold text-slate-600 transition">
              Reset
            </button>
          </div>

          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="border-b border-slate-200 text-[11px] font-semibold uppercase tracking-wider text-slate-500 bg-slate-50">
                  <th class="py-3.5 px-4">Meeting</th>
                  <th class="py-3.5 px-4">Schedule</th>
                  <th class="py-3.5 px-4">Organizer &amp; Contact</th>
                  <th class="py-3.5 px-4">Participants &amp; RSVP</th>
                  <th class="py-3.5 px-4">Status</th>
                  <th class="py-3.5 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                @if (loadingList()) {
                  <tr><td colspan="6" class="py-10 text-center text-slate-500">Loading meetings...</td></tr>
                } @else if (meetings().length === 0) {
                  <tr><td colspan="6" class="py-10 text-center text-slate-500">No meetings match your filters.</td></tr>
                } @else {
                  @for (m of meetings(); track m.id) {
                    <tr class="hover:bg-slate-50/80 transition">
                      <td class="py-3.5 px-4">
                        <div class="font-semibold text-slate-950 text-sm">{{ m.title }}</div>
                        <div class="text-[11px] text-slate-500 mt-1 flex items-center gap-2">
                          <span class="px-2 py-0.5 rounded bg-slate-100 border border-slate-200 text-slate-700 font-semibold">{{ formatLabel(m.meetingType) }}</span>
                          @if (safeExternalUrl(m.meetingLink); as joinHref) {
                            <a [href]="joinHref" target="_blank" rel="noopener" class="text-blue-700 hover:underline font-medium">Join Link</a>
                          } @else if (m.location) {
                            <span>{{ m.location }}</span>
                          }
                        </div>
                      </td>

                      <td class="py-3.5 px-4 text-slate-700 whitespace-nowrap">
                        <div>{{ m.startTime | date:'MMM d, y, h:mm a' }}</div>
                        <div class="text-slate-500">to {{ m.endTime | date:'shortTime' }}</div>
                      </td>

                      <td class="py-3.5 px-4">
                        <div class="text-slate-900 font-medium">{{ m.organizerName }}</div>
                        <div class="text-slate-500">{{ m.contactName || 'No contact linked' }}</div>
                      </td>

                      <td class="py-3.5 px-4">
                        @if ((m.participants || []).length === 0) {
                          <span class="text-slate-400">None</span>
                        } @else {
                          <div class="space-y-1">
                            @for (p of m.participants; track p.id) {
                              <div class="flex items-center gap-2">
                                <span class="text-slate-700 truncate max-w-[140px]">
                                  {{ p.userName || p.contactName || p.externalName || p.externalEmail }}
                                </span>
                                @if (canRespondRsvp(m, p.userId)) {
                                  <select
                                    [ngModel]="p.rsvpStatus"
                                    (ngModelChange)="onRsvpChange(m.id, p.id, $event)"
                                    class="bg-white border border-slate-300 rounded px-1.5 py-0.5 text-[10px] text-slate-700">
                                    @for (rsvp of participantStatuses; track rsvp) {
                                      <option [value]="rsvp">{{ formatLabel(rsvp) }}</option>
                                    }
                                  </select>
                                } @else {
                                  <span [ngClass]="getRsvpBadgeClass(p.rsvpStatus)" class="px-1.5 py-0.5 rounded text-[10px] font-semibold">
                                    {{ formatLabel(p.rsvpStatus) }}
                                  </span>
                                }
                              </div>
                            }
                          </div>
                        }
                      </td>

                      <td class="py-3.5 px-4">
                        <span [ngClass]="getStatusBadgeClass(m.status)" class="px-2.5 py-0.5 rounded-full text-[11px] font-semibold">
                          {{ formatLabel(m.status) }}
                        </span>
                      </td>

                      <td class="py-3.5 px-4 text-right whitespace-nowrap">
                        <div class="inline-flex items-center gap-1.5">
                          @if (m.status === 'SCHEDULED' || m.status === 'RESCHEDULED') {
                            <button (click)="quickStatus(m, 'COMPLETED')" title="Mark Completed"
                                    class="p-1.5 rounded-lg bg-emerald-50 hover:bg-emerald-100 text-emerald-700 border border-emerald-200">
                              <span class="material-symbols-outlined text-base">check_circle</span>
                            </button>
                            <button (click)="quickStatus(m, 'CANCELLED')" title="Cancel Meeting"
                                    class="p-1.5 rounded-lg bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200">
                              <span class="material-symbols-outlined text-base">cancel</span>
                            </button>
                          }
                          <button (click)="openEditModal(m)" title="Edit Meeting" class="p-1.5 rounded-lg bg-white border border-slate-200 hover:bg-slate-50 text-slate-600">
                            <span class="material-symbols-outlined text-base">edit</span>
                          </button>
                          @if (confirmDeleteId() === m.id) {
                            <button (click)="deleteMeeting(m)" class="px-2 py-1 rounded-lg bg-rose-600 hover:bg-rose-700 text-white text-[11px] font-semibold">
                              Confirm
                            </button>
                            <button (click)="confirmDeleteId.set(null)" class="px-2 py-1 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold">
                              Cancel
                            </button>
                          } @else {
                            <button (click)="confirmDeleteId.set(m.id)" title="Delete Meeting" class="p-1.5 rounded-lg bg-rose-50 hover:bg-rose-100 text-rose-600 border border-rose-200">
                              <span class="material-symbols-outlined text-base">delete</span>
                            </button>
                          }
                        </div>
                      </td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>

          @if (totalPages() > 1) {
            <div class="p-4 border-t border-slate-200 bg-slate-50 flex items-center justify-between text-xs text-slate-600">
              <span>Page {{ currentPage() + 1 }} of {{ totalPages() }} ({{ totalElements() }} meetings)</span>
              <div class="flex items-center gap-2">
                <button [disabled]="currentPage() === 0" (click)="loadMeetings(currentPage() - 1)" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Previous</button>
                <button [disabled]="currentPage() + 1 >= totalPages()" (click)="loadMeetings(currentPage() + 1)" class="px-3 py-1.5 rounded-lg bg-white border border-slate-200 disabled:opacity-40 text-slate-700 hover:bg-slate-100">Next</button>
              </div>
            </div>
          }
        </div>
      }

      <!-- CREATE / EDIT MODAL -->
      @if (showModal()) {
        <div class="fixed inset-0 z-50 bg-slate-950/45 backdrop-blur-xs flex items-center justify-center p-4">
          <div class="w-full max-w-2xl bg-white border border-slate-200 rounded-2xl shadow-2xl max-h-[90vh] flex flex-col overflow-hidden text-slate-900">
            <div class="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <h3 class="text-lg font-semibold text-slate-950">{{ editingId() ? 'Edit Meeting' : 'Schedule Meeting' }}</h3>
              <button (click)="closeModal()" class="text-slate-400 hover:text-slate-700">✕</button>
            </div>

            <div class="p-6 overflow-y-auto space-y-5 text-xs">
              @if (modalError()) {
                <div class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700">
                  {{ modalError() }}
                </div>
              }

              @if (conflicts().length > 0) {
                <div class="p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 space-y-1">
                  <div class="font-semibold flex items-center gap-1.5">
                    <span class="material-symbols-outlined text-base">warning</span>
                    Organizer Schedule Conflict Detected ({{ conflicts().length }})
                  </div>
                  @for (c of conflicts(); track c.id) {
                    <div>• {{ c.title }} ({{ c.startTime | date:'shortTime' }} – {{ c.endTime | date:'shortTime' }})</div>
                  }
                </div>
              }

              <!-- Section 1: Core & Timing -->
              <div class="space-y-3">
                <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">1. Meeting Details &amp; Timing</p>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                  <div class="md:col-span-2">
                    <label class="block text-slate-700 mb-1 font-medium">Meeting Title *</label>
                    <input type="text" [(ngModel)]="form.title" placeholder="e.g. Q4 Enterprise Product Demo"
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-100" />
                  </div>

                  <div>
                    <label class="block text-slate-700 mb-1 font-medium">Format *</label>
                    <select [(ngModel)]="form.meetingType" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600">
                      @for (tp of meetingTypes; track tp) {
                        <option [value]="tp">{{ formatLabel(tp) }}</option>
                      }
                    </select>
                  </div>

                  @if (editingId()) {
                    <div>
                      <label class="block text-slate-700 mb-1 font-medium">Status *</label>
                      <select [(ngModel)]="form.status" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600">
                        @for (st of meetingStatuses; track st) {
                          <option [value]="st">{{ formatLabel(st) }}</option>
                        }
                      </select>
                    </div>
                  } @else {
                    <div>
                      <label class="block text-slate-700 mb-1 font-medium">Reminder (minutes before)</label>
                      <input type="number" [(ngModel)]="form.reminderMinutesBefore" min="0" max="10080"
                             class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                    </div>
                  }

                  <div>
                    <label class="block text-slate-700 mb-1 font-medium">Start Time *</label>
                    <input type="datetime-local" [(ngModel)]="form.startLocal" (ngModelChange)="runConflictCheck()"
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                  </div>

                  <div>
                    <label class="block text-slate-700 mb-1 font-medium">End Time *</label>
                    <input type="datetime-local" [(ngModel)]="form.endLocal" (ngModelChange)="runConflictCheck()"
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                  </div>
                </div>
              </div>

              <!-- Section 2: Location & Ownership -->
              <div class="space-y-3 pt-3 border-t border-slate-200">
                <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">2. Location &amp; CRM Linkage</p>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                  @if (!userContext.isEmployee()) {
                    <div>
                      <label class="block text-slate-700 mb-1 font-medium">Organizer</label>
                      <select [(ngModel)]="form.organizerId" (ngModelChange)="runConflictCheck()"
                              class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600">
                        <option [ngValue]="null">Myself (Current User)</option>
                        @for (u of usersList(); track u.id) {
                          <option [ngValue]="u.id">{{ u.firstName }} {{ u.lastName }}</option>
                        }
                      </select>
                    </div>
                  }

                  <div>
                    <label class="block text-slate-700 mb-1 font-medium">Linked Contact</label>
                    <select [(ngModel)]="form.contactId" class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600">
                      <option [ngValue]="null">None</option>
                      @for (c of contactsList(); track c.id) {
                        <option [ngValue]="c.id">{{ c.fullName }} ({{ c.email }})</option>
                      }
                    </select>
                  </div>

                  <div>
                    <label class="block text-slate-700 mb-1 font-medium">Video Meeting Link</label>
                    <input type="text" [(ngModel)]="form.meetingLink" placeholder="https://meet.google.com/..."
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                  </div>

                  <div>
                    <label class="block text-slate-700 mb-1 font-medium">Physical Location / Room</label>
                    <input type="text" [(ngModel)]="form.location" placeholder="Conference Room B / Client Office"
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                  </div>

                  <div class="md:col-span-2">
                    <label class="block text-slate-700 mb-1 font-medium">Description</label>
                    <input type="text" [(ngModel)]="form.description" placeholder="Short summary or meeting objective..."
                           class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600" />
                  </div>

                  <div class="md:col-span-2">
                    <label class="block text-slate-700 mb-1 font-medium">Agenda</label>
                    <textarea rows="2" [(ngModel)]="form.agenda" placeholder="Key discussion topics..."
                              class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600"></textarea>
                  </div>

                  @if (editingId()) {
                    <div class="md:col-span-2">
                      <label class="block text-slate-700 mb-1 font-medium">Outcome Notes</label>
                      <textarea rows="2" [(ngModel)]="form.outcomeNotes" placeholder="Summary, decisions, or next steps..."
                                class="w-full bg-white border border-slate-300 rounded-xl px-3.5 py-2 text-slate-900 focus:outline-none focus:border-blue-600"></textarea>
                    </div>
                  }
                </div>
              </div>

              <!-- Section 3: Participants -->
              <div class="pt-3 border-t border-slate-200 space-y-3">
                <div class="flex items-center justify-between">
                  <span class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">3. Participants</span>
                  <span class="text-slate-500">{{ formParticipants.length }} added</span>
                </div>

                <div class="grid grid-cols-1 md:grid-cols-3 gap-2">
                  <select [(ngModel)]="selectedUserParticipantId" class="bg-white border border-slate-300 rounded-xl px-3 py-2 text-slate-800">
                    <option [ngValue]="null">+ Add Team User...</option>
                    @for (u of usersList(); track u.id) {
                      <option [ngValue]="u.id">{{ u.firstName }} {{ u.lastName }}</option>
                    }
                  </select>
                  <button type="button" (click)="addUserParticipant()" class="px-3 py-2 rounded-xl bg-slate-100 hover:bg-slate-200 border border-slate-200 font-semibold text-slate-700">
                    Add User
                  </button>
                  <div class="flex gap-2">
                    <input type="email" [(ngModel)]="externalGuestEmail" (keyup.enter)="addExternalParticipant()" placeholder="External guest email"
                           class="flex-1 bg-white border border-slate-300 rounded-xl px-3 py-2 text-slate-900" />
                    <button type="button" (click)="addExternalParticipant()" class="px-3 py-2 rounded-xl bg-slate-100 hover:bg-slate-200 border border-slate-200 font-semibold text-slate-700">
                      Add
                    </button>
                  </div>
                </div>

                @if (formParticipants.length > 0) {
                  <div class="flex flex-wrap gap-2">
                    @for (p of formParticipants; track $index) {
                      <span class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-slate-100 border border-slate-200 text-slate-800">
                        {{ p.label }}
                        <button type="button" (click)="removeParticipant($index)" class="text-rose-600 hover:text-rose-800 font-bold">×</button>
                      </span>
                    }
                  </div>
                }
              </div>
            </div>

            <div class="px-6 py-4 border-t border-slate-200 flex items-center justify-end gap-3">
              <button type="button" (click)="closeModal()" class="px-4 py-2 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-600">
                Cancel
              </button>
              <button type="button" [disabled]="saving()" (click)="saveMeeting()"
                      class="px-5 py-2 rounded-xl bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-xs font-semibold text-white">
                {{ saving() ? 'Saving...' : (editingId() ? 'Save Changes' : 'Schedule Meeting') }}
              </button>
            </div>
          </div>
        </div>
      }
    </div>
  `
})
export class MeetingCalendarComponent implements OnInit {
  private readonly meetingService = inject(MeetingService);
  private readonly contactService = inject(ContactService);
  private readonly userService = inject(UserService);
  private readonly route = inject(ActivatedRoute);
  readonly userContext = inject(UserContextService);

  private readonly destroyRef = inject(DestroyRef);
  private readonly search$ = new Subject<string>();
  private readonly conflict$ = new Subject<{ start: string; end: string; organizerId: number | null; excludeId: number | null }>();
  private calendarSub?: Subscription;
  private listSub?: Subscription;
  private conflictSub?: Subscription;

  readonly meetingTypes: MeetingType[] = ['VIDEO_CALL', 'IN_PERSON', 'PHONE_CALL', 'DEMO', 'DISCOVERY', 'FOLLOW_UP'];
  readonly meetingStatuses: MeetingStatus[] = ['SCHEDULED', 'RESCHEDULED', 'COMPLETED', 'CANCELLED', 'NO_SHOW'];
  readonly participantStatuses: ParticipantStatus[] = ['INVITED', 'ACCEPTED', 'TENTATIVE', 'DECLINED'];
  readonly weekDays = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

  readonly activeView = signal<'CALENDAR' | 'LIST'>('CALENDAR');
  readonly errorMessage = signal<string>('');
  readonly successMessage = signal<string>('');
  readonly modalError = signal<string>('');

  readonly summary = signal<MeetingSummaryResponse>({
    totalMeetings: 0,
    todayMeetings: 0,
    scheduledMeetings: 0,
    completedMeetings: 0,
    cancelledMeetings: 0
  });

  readonly currentMonthDate = signal<Date>(new Date(new Date().getFullYear(), new Date().getMonth(), 1));
  readonly selectedDayIso = signal<string>(this.toIsoDate(new Date()));
  readonly includeTasks = signal<boolean>(true);
  readonly includeFollowUps = signal<boolean>(true);
  readonly calendarEvents = signal<CalendarEventResponse[]>([]);
  readonly loadingCalendar = signal<boolean>(false);

  readonly meetings = signal<MeetingResponse[]>([]);
  readonly loadingList = signal<boolean>(false);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<MeetingStatus | ''>('');
  readonly typeFilter = signal<MeetingType | ''>('');
  readonly sortDir = signal<'desc' | 'asc'>('desc');
  readonly currentPage = signal<number>(0);
  readonly totalPages = signal<number>(0);
  readonly totalElements = signal<number>(0);
  readonly confirmDeleteId = signal<number | null>(null);

  readonly usersList = signal<User[]>([]);
  readonly contactsList = signal<ContactSummaryResponse[]>([]);

  readonly showModal = signal<boolean>(false);
  readonly editingId = signal<number | null>(null);
  readonly saving = signal<boolean>(false);
  readonly conflicts = signal<MeetingResponse[]>([]);

  selectedUserParticipantId: number | null = null;
  externalGuestEmail = '';
  formParticipants: Array<{ request: MeetingParticipantRequest; label: string }> = [];

  form = {
    title: '',
    description: '',
    meetingType: 'VIDEO_CALL' as MeetingType,
    status: 'SCHEDULED' as MeetingStatus,
    startLocal: '',
    endLocal: '',
    location: '',
    meetingLink: '',
    agenda: '',
    outcomeNotes: '',
    reminderMinutesBefore: 15,
    organizerId: null as number | null,
    contactId: null as number | null
  };

  readonly currentMonthLabel = computed(() =>
    this.currentMonthDate().toLocaleDateString(undefined, { month: 'long', year: 'numeric' })
  );

  readonly selectedDayLabel = computed(() => {
    const parts = this.selectedDayIso().split('-').map(Number);
    if (parts.length !== 3 || parts.some(isNaN)) return this.selectedDayIso();
    const d = new Date(parts[0], parts[1] - 1, parts[2]);
    return d.toLocaleDateString(undefined, { weekday: 'short', month: 'short', day: 'numeric', year: 'numeric' });
  });

  private readonly eventsByDate = computed<Map<string, CalendarEventResponse[]>>(() => {
    const map = new Map<string, CalendarEventResponse[]>();
    for (const ev of this.calendarEvents()) {
      const iso = this.toIsoDate(new Date(ev.startTime));
      const list = map.get(iso);
      if (list) list.push(ev);
      else map.set(iso, [ev]);
    }
    return map;
  });

  readonly calendarCells = computed<CalendarDayCell[]>(() => {
    const monthStart = this.currentMonthDate();
    const year = monthStart.getFullYear();
    const month = monthStart.getMonth();

    const firstDayOfWeek = new Date(year, month, 1).getDay();
    const gridStart = new Date(year, month, 1 - firstDayOfWeek);
    const todayIso = this.toIsoDate(new Date());
    const eventMap = this.eventsByDate();

    const cells: CalendarDayCell[] = [];
    for (let i = 0; i < 42; i++) {
      const cellDate = new Date(gridStart.getFullYear(), gridStart.getMonth(), gridStart.getDate() + i);
      const iso = this.toIsoDate(cellDate);

      cells.push({
        date: cellDate,
        isoDate: iso,
        dayNumber: cellDate.getDate(),
        isCurrentMonth: cellDate.getMonth() === month,
        isToday: iso === todayIso,
        events: eventMap.get(iso) ?? []
      });
    }
    return cells;
  });

  readonly selectedDayEvents = computed(() =>
    this.eventsByDate().get(this.selectedDayIso()) ?? []
  );

  ngOnInit(): void {
    this.search$.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => this.loadMeetings(0));

    this.conflict$.pipe(
      debounceTime(250),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(req => {
      this.conflictSub?.unsubscribe();
      this.conflictSub = this.meetingService
        .checkConflicts(req.start, req.end, req.organizerId, req.excludeId)
        .subscribe({
          next: res => this.conflicts.set(res.data || []),
          error: () => this.conflicts.set([])
        });
    });

    this.loadSummary();
    this.loadCalendar();
    this.loadLookups();
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(params => {
      const q = params.get('search');
      if (q !== null) {
        this.searchQuery.set(q);
        this.activeView.set('LIST');
      }
      this.loadMeetings(0);
    });
  }

  onSearchInput(value: string): void {
    this.searchQuery.set(value);
    this.search$.next(value);
  }

  resetListFilters(): void {
    this.searchQuery.set('');
    this.statusFilter.set('');
    this.typeFilter.set('');
    this.sortDir.set('desc');
    this.loadMeetings(0);
  }

  formatLabel(raw?: string | null): string {
    if (!raw) return '';
    return raw
      .toLowerCase()
      .split('_')
      .map(w => w.charAt(0).toUpperCase() + w.slice(1))
      .join(' ');
  }

  switchView(view: 'CALENDAR' | 'LIST'): void {
    this.activeView.set(view);
    if (view === 'LIST') {
      this.loadMeetings(0);
    } else {
      this.loadCalendar();
    }
  }

  loadSummary(): void {
    this.meetingService.getSummary().subscribe({
      next: res => {
        if (res.data) this.summary.set(res.data);
      }
    });
  }

  loadCalendar(): void {
    this.calendarSub?.unsubscribe();
    const monthStart = this.currentMonthDate();
    const gridStart = new Date(monthStart.getFullYear(), monthStart.getMonth(), 1 - monthStart.getDay(), 0, 0, 0, 0);
    const gridEnd = new Date(gridStart.getFullYear(), gridStart.getMonth(), gridStart.getDate() + 41, 23, 59, 59, 999);

    this.loadingCalendar.set(true);
    this.calendarSub = this.meetingService
      .getCalendarEvents(gridStart.toISOString(), gridEnd.toISOString(), this.includeTasks(), this.includeFollowUps())
      .pipe(finalize(() => this.loadingCalendar.set(false)))
      .subscribe({
        next: res => this.calendarEvents.set(res.data || []),
        error: err => this.errorMessage.set(err?.error?.message || 'Failed to load calendar events')
      });
  }

  loadMeetings(page: number = 0): void {
    this.listSub?.unsubscribe();
    this.loadingList.set(true);
    this.listSub = this.meetingService
      .getMeetings(page, 20, this.searchQuery(), this.statusFilter(), this.typeFilter(), this.sortDir())
      .pipe(finalize(() => this.loadingList.set(false)))
      .subscribe({
        next: res => {
          this.meetings.set(res.data.content || []);
          this.currentPage.set(res.data.page ?? res.data.pageNumber ?? 0);
          this.totalPages.set(res.data.totalPages);
          this.totalElements.set(res.data.totalElements);
        },
        error: err => this.errorMessage.set(err?.error?.message || 'Failed to load meetings')
      });
  }

  loadLookups(): void {
    this.contactService.getContactSummaries().subscribe({
      next: res => this.contactsList.set(res.data || [])
    });
    if (!this.userContext.isEmployee()) {
      this.userService.getUsers(0, 100, undefined, undefined, undefined, true).subscribe({
        next: res => this.usersList.set(res.data?.content || [])
      });
    }
  }

  changeMonth(delta: number): void {
    const cur = this.currentMonthDate();
    this.currentMonthDate.set(new Date(cur.getFullYear(), cur.getMonth() + delta, 1));
    this.loadCalendar();
  }

  goToToday(): void {
    const now = new Date();
    this.currentMonthDate.set(new Date(now.getFullYear(), now.getMonth(), 1));
    this.selectedDayIso.set(this.toIsoDate(now));
    this.loadCalendar();
  }

  selectDay(isoDate: string): void {
    this.selectedDayIso.set(isoDate);
  }

  toggleCalendarFilter(kind: 'TASKS' | 'FOLLOW_UPS', checked: boolean): void {
    if (kind === 'TASKS') this.includeTasks.set(checked);
    else this.includeFollowUps.set(checked);
    this.loadCalendar();
  }

  openCreateModal(): void {
    this.openCreateModalForDate(this.toIsoDate(new Date()));
  }

  openCreateModalForDate(isoDate: string): void {
    this.editingId.set(null);
    this.modalError.set('');
    this.conflicts.set([]);
    this.formParticipants = [];
    this.form = {
      title: '',
      description: '',
      meetingType: 'VIDEO_CALL',
      status: 'SCHEDULED',
      startLocal: `${isoDate}T10:00`,
      endLocal: `${isoDate}T10:30`,
      location: '',
      meetingLink: '',
      agenda: '',
      outcomeNotes: '',
      reminderMinutesBefore: 15,
      organizerId: null,
      contactId: null
    };
    this.showModal.set(true);
    this.runConflictCheck();
  }

  editMeetingById(id: number): void {
    this.meetingService.getMeetingById(id).subscribe({
      next: res => {
        if (res.data) this.openEditModal(res.data);
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Unable to load meeting')
    });
  }

  openEditModal(m: MeetingResponse): void {
    this.editingId.set(m.id);
    this.modalError.set('');
    this.conflicts.set([]);
    this.form = {
      title: m.title,
      description: m.description || '',
      meetingType: m.meetingType,
      status: m.status,
      startLocal: this.toLocalInputValue(m.startTime),
      endLocal: this.toLocalInputValue(m.endTime),
      location: m.location || '',
      meetingLink: m.meetingLink || '',
      agenda: m.agenda || '',
      outcomeNotes: m.outcomeNotes || '',
      reminderMinutesBefore: m.reminderMinutesBefore ?? 15,
      organizerId: m.organizerId,
      contactId: m.contactId ?? null
    };
    this.formParticipants = (m.participants || []).map(p => ({
      request: {
        userId: p.userId ?? undefined,
        contactId: p.contactId ?? undefined,
        externalEmail: p.externalEmail ?? undefined,
        externalName: p.externalName ?? undefined,
        isRequired: p.isRequired
      },
      label: p.userName || p.contactName || p.externalName || p.externalEmail || 'Participant'
    }));
    this.showModal.set(true);
    this.runConflictCheck();
  }

  closeModal(): void {
    this.showModal.set(false);
  }

  addUserParticipant(): void {
    if (!this.selectedUserParticipantId) return;
    if (this.formParticipants.some(p => p.request.userId === this.selectedUserParticipantId)) return;

    const user = this.usersList().find(u => u.id === this.selectedUserParticipantId);
    if (!user) return;

    this.formParticipants.push({
      request: { userId: user.id, isRequired: true },
      label: `${user.firstName} ${user.lastName}`
    });
    this.selectedUserParticipantId = null;
  }

  addExternalParticipant(): void {
    this.modalError.set('');
    const email = this.externalGuestEmail.trim().toLowerCase();
    if (!email) return;
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      this.modalError.set('Please enter a valid external guest email address.');
      return;
    }
    if (this.formParticipants.some(p => (p.request.externalEmail || '').toLowerCase() === email)) {
      this.externalGuestEmail = '';
      return;
    }
    this.formParticipants.push({
      request: { externalEmail: email, externalName: email.split('@')[0], isRequired: true },
      label: email
    });
    this.externalGuestEmail = '';
  }

  removeParticipant(index: number): void {
    this.formParticipants.splice(index, 1);
  }

  runConflictCheck(): void {
    if (!this.form.startLocal || !this.form.endLocal) {
      this.conflicts.set([]);
      return;
    }
    const start = new Date(this.form.startLocal);
    const end = new Date(this.form.endLocal);
    if (isNaN(start.getTime()) || isNaN(end.getTime()) || end <= start) {
      this.conflicts.set([]);
      return;
    }

    this.conflict$.next({
      start: start.toISOString(),
      end: end.toISOString(),
      organizerId: this.form.organizerId,
      excludeId: this.editingId()
    });
  }

  saveMeeting(): void {
    this.modalError.set('');
    if (this.selectedUserParticipantId) {
      this.addUserParticipant();
    }
    if (this.externalGuestEmail.trim()) {
      this.addExternalParticipant();
      if (this.modalError()) return;
    }

    if (!this.form.title.trim() || !this.form.startLocal || !this.form.endLocal) {
      this.modalError.set('Title, start time, and end time are required.');
      return;
    }

    const startDate = new Date(this.form.startLocal);
    const endDate = new Date(this.form.endLocal);
    if (endDate <= startDate) {
      this.modalError.set('End time must be after start time.');
      return;
    }

    const participantsPayload = this.formParticipants.map(p => p.request);
    this.saving.set(true);
    const id = this.editingId();

    const req$ = id
      ? this.meetingService.updateMeeting(id, {
          title: this.form.title.trim(),
          description: this.form.description || undefined,
          meetingType: this.form.meetingType,
          status: this.form.status,
          startTime: startDate.toISOString(),
          endTime: endDate.toISOString(),
          location: this.form.location || undefined,
          meetingLink: this.form.meetingLink || undefined,
          agenda: this.form.agenda || undefined,
          outcomeNotes: this.form.outcomeNotes || undefined,
          reminderMinutesBefore: this.form.reminderMinutesBefore,
          organizerId: this.form.organizerId,
          contactId: this.form.contactId,
          participants: participantsPayload
        } as UpdateMeetingRequest)
      : this.meetingService.createMeeting({
          title: this.form.title.trim(),
          description: this.form.description || undefined,
          meetingType: this.form.meetingType,
          startTime: startDate.toISOString(),
          endTime: endDate.toISOString(),
          location: this.form.location || undefined,
          meetingLink: this.form.meetingLink || undefined,
          agenda: this.form.agenda || undefined,
          reminderMinutesBefore: this.form.reminderMinutesBefore,
          organizerId: this.form.organizerId,
          contactId: this.form.contactId,
          participants: participantsPayload
        } as CreateMeetingRequest);

    req$.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: () => {
        this.showModal.set(false);
        this.successMessage.set(id ? 'Meeting updated successfully.' : 'Meeting scheduled successfully.');
        this.refreshAll();
      },
      error: err => {
        this.modalError.set(err?.error?.message || 'Failed to save meeting.');
      }
    });
  }

  quickStatus(m: MeetingResponse, status: MeetingStatus): void {
    this.meetingService.updateMeetingStatus(m.id, { status }).subscribe({
      next: () => {
        this.successMessage.set(`Meeting marked ${this.formatLabel(status)}.`);
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to update status')
    });
  }

  canRespondRsvp(m: MeetingResponse, participantUserId?: number | null): boolean {
    const me = this.userContext.currentUser()?.id;
    return !this.userContext.isEmployee() || (!!me && (me === participantUserId || me === m.organizerId));
  }

  onRsvpChange(meetingId: number, participantId: number, rsvpStatus: ParticipantStatus): void {
    this.meetingService.updateParticipantRsvp(meetingId, participantId, { rsvpStatus }).subscribe({
      next: () => {
        this.successMessage.set('RSVP updated.');
        this.loadMeetings(this.currentPage());
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to update RSVP')
    });
  }

  deleteMeeting(m: MeetingResponse): void {
    this.confirmDeleteId.set(null);
    this.meetingService.deleteMeeting(m.id).subscribe({
      next: () => {
        this.successMessage.set('Meeting deleted.');
        this.refreshAll();
      },
      error: err => this.errorMessage.set(err?.error?.message || 'Failed to delete meeting')
    });
  }

  safeExternalUrl(url?: string | null): string | null {
    const trimmed = (url || '').trim();
    if (!trimmed) return null;
    if (/^https?:\/\//i.test(trimmed)) return trimmed;
    if (trimmed.includes('.')) return `https://${trimmed}`;
    return null;
  }

  refreshAll(): void {
    this.loadSummary();
    this.loadCalendar();
    this.loadMeetings(this.currentPage());
  }

  getCalendarBadgeClass(type: string): string {
    if (type === 'TASK') return 'bg-amber-50 text-amber-700 border border-amber-200';
    if (type === 'FOLLOW_UP') return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
    return 'bg-blue-50 text-blue-700 border border-blue-200';
  }

  getStatusBadgeClass(status: MeetingStatus): string {
    switch (status) {
      case 'COMPLETED':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'CANCELLED':
      case 'NO_SHOW':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
      case 'RESCHEDULED':
        return 'bg-amber-50 text-amber-700 border border-amber-200';
      default:
        return 'bg-blue-50 text-blue-700 border border-blue-200';
    }
  }

  getRsvpBadgeClass(rsvp: ParticipantStatus): string {
    switch (rsvp) {
      case 'ACCEPTED':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'DECLINED':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
      case 'TENTATIVE':
        return 'bg-amber-50 text-amber-700 border border-amber-200';
      default:
        return 'bg-slate-100 text-slate-700 border border-slate-200';
    }
  }

  private toIsoDate(d: Date): string {
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  private toLocalInputValue(iso: string): string {
    const d = new Date(iso);
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }
}
