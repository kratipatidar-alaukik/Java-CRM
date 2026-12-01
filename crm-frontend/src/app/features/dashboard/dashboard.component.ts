import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { UserContextService } from '../../core/services/user-context.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule],
  styles: [`
    @keyframes shimmer {
      0% { transform: translateX(-100%); }
      100% { transform: translateX(200%); }
    }
    .shimmer-bar {
      position: relative;
      overflow: hidden;
    }
    .shimmer-bar::after {
      content: '';
      position: absolute;
      top: 0; left: 0; right: 0; bottom: 0;
      background: linear-gradient(90deg, transparent, rgba(255,255,255,0.25), transparent);
      animation: shimmer 3s infinite;
    }
    .card-glass {
      background: linear-gradient(135deg, rgba(14, 23, 46, 0.95), rgba(9, 17, 36, 0.85));
      backdrop-filter: blur(12px);
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    }
    .card-glass:hover {
      transform: translateY(-3px);
      box-shadow: 0 12px 28px -6px rgba(6, 182, 212, 0.15), 0 0 0 1px rgba(6, 182, 212, 0.4);
    }
  `],
  template: `
    <div class="space-y-6 max-w-[1500px] mx-auto text-slate-100 font-sans pb-8">

      <!-- ============================================================== -->
      <!-- VIEW 1: SUPER ADMIN DASHBOARD (PIPELINE & RANKINGS)            -->
      <!-- ============================================================== -->
      <div *ngIf="userContext.isSuperAdmin()" class="space-y-6">
        
        <!-- 4 TOP KPI CARDS WITH HOVER LIFT & GLOW -->
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          
          <!-- Closed Revenue -->
          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5 relative overflow-hidden group">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider mb-2">
              <span>Closed Revenue</span>
              <span class="text-emerald-400 font-bold bg-emerald-500/10 border border-emerald-500/30 px-2 py-0.5 rounded-md text-[10px] group-hover:scale-105 transition-transform duration-200">+14.2%</span>
            </div>
            <div class="text-2xl font-black text-white tracking-tight mb-3 group-hover:text-cyan-300 transition-colors">$1.8M</div>
            <div class="w-full bg-[#18233f] h-2 rounded-full overflow-hidden shimmer-bar">
              <div class="bg-gradient-to-r from-cyan-400 to-emerald-400 h-full rounded-full transition-all duration-700" style="width: 65%"></div>
            </div>
            <p class="text-[10px] text-slate-400 mt-2 flex items-center justify-between">
              <span>Target: $2.8M</span>
              <span class="text-cyan-400 font-semibold">65% Achieved</span>
            </p>
          </div>

          <!-- Active Pipeline -->
          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5 relative overflow-hidden group">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider mb-2">
              <span>Active Pipeline</span>
              <span class="material-symbols-outlined text-blue-400 text-sm group-hover:rotate-12 transition-transform duration-300">trending_up</span>
            </div>
            <div class="text-2xl font-black text-white tracking-tight mb-3 group-hover:text-blue-300 transition-colors">$4.1M</div>
            <div class="w-full bg-[#18233f] h-2 rounded-full overflow-hidden shimmer-bar">
              <div class="bg-gradient-to-r from-blue-500 to-cyan-400 h-full rounded-full transition-all duration-700" style="width: 82%"></div>
            </div>
            <p class="text-[10px] text-slate-400 mt-2 flex items-center justify-between">
              <span>128 Opportunities</span>
              <span class="text-blue-400 font-semibold">Velocity: High</span>
            </p>
          </div>

          <!-- Win Rate -->
          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5 relative overflow-hidden group">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider mb-2">
              <span>Win Rate</span>
              <span class="text-emerald-400 font-bold bg-emerald-500/10 border border-emerald-500/30 px-2 py-0.5 rounded-md text-[10px] group-hover:scale-105 transition-transform duration-200">+4.8%</span>
            </div>
            <div class="text-2xl font-black text-white tracking-tight mb-3 group-hover:text-emerald-300 transition-colors">32.6%</div>
            <div class="w-full bg-[#18233f] h-2 rounded-full overflow-hidden shimmer-bar">
              <div class="bg-gradient-to-r from-teal-400 to-emerald-400 h-full rounded-full transition-all duration-700" style="width: 32.6%"></div>
            </div>
            <p class="text-[10px] text-slate-400 mt-2 flex items-center justify-between">
              <span>Benchmark: 28%</span>
              <span class="text-emerald-400 font-semibold">+4.6% Above</span>
            </p>
          </div>

          <!-- Active Users -->
          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5 relative overflow-hidden group">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider mb-2">
              <span>Active Reps</span>
              <span class="material-symbols-outlined text-violet-400 text-sm group-hover:scale-110 transition-transform duration-200">group</span>
            </div>
            <div class="text-2xl font-black text-white tracking-tight mb-3 group-hover:text-violet-300 transition-colors">48 Reps</div>
            <div class="w-full bg-[#18233f] h-2 rounded-full overflow-hidden shimmer-bar">
              <div class="bg-gradient-to-r from-violet-500 to-fuchsia-400 h-full rounded-full transition-all duration-700" style="width: 96%"></div>
            </div>
            <p class="text-[10px] text-slate-400 mt-2 flex items-center justify-between">
              <span>4 Teams / 2 Regions</span>
              <span class="text-violet-400 font-semibold">100% Online</span>
            </p>
          </div>

        </div>

        <!-- FUNNEL & LEADERBOARD WITH INTERACTIVE HOVER SCALING -->
        <div class="grid grid-cols-1 lg:grid-cols-12 gap-5">
          
          <!-- Funnel Card -->
          <div class="lg:col-span-7 bg-[#0e172e]/90 border border-[#1b284a] rounded-2xl p-5 sm:p-6 shadow-lg backdrop-blur-md">
            <div class="flex items-center justify-between pb-3.5 mb-4 border-b border-[#1b284a]">
              <div>
                <h3 class="text-sm font-bold text-white tracking-tight flex items-center gap-2">
                  <span class="w-2 h-2 rounded-full bg-cyan-400 animate-ping"></span>
                  Sales Pipeline Conversion Funnel
                </h3>
                <p class="text-[11px] text-slate-400 mt-0.5">Stage velocity and drop-off ratios</p>
              </div>
              <span class="text-[11px] font-semibold text-cyan-300 bg-cyan-500/10 border border-cyan-500/30 px-3 py-1 rounded-full">
                Q4 Live Funnel
              </span>
            </div>
            
            <div class="space-y-3.5 pt-2">
              <!-- Stage 1 -->
              <div class="flex items-center gap-3 group cursor-pointer">
                <span class="w-20 text-xs text-slate-300 font-medium group-hover:text-cyan-300 transition-colors">Qualified</span>
                <div class="flex-1 flex justify-center">
                  <div class="w-full bg-gradient-to-r from-blue-600 via-blue-500 to-cyan-400 h-9 rounded-xl flex items-center justify-center font-bold text-xs text-white shadow-md group-hover:scale-[1.02] group-hover:brightness-110 transition-all duration-300">
                    100%
                  </div>
                </div>
                <span class="w-16 text-xs text-right text-slate-200 font-bold group-hover:text-cyan-300 transition-colors">$4.1M</span>
              </div>

              <!-- Stage 2 -->
              <div class="flex items-center gap-3 group cursor-pointer">
                <span class="w-20 text-xs text-slate-300 font-medium group-hover:text-cyan-300 transition-colors">Discovery</span>
                <div class="flex-1 flex justify-center">
                  <div class="w-[84%] bg-gradient-to-r from-blue-600 via-blue-500 to-cyan-400 h-9 rounded-xl flex items-center justify-center font-bold text-xs text-white shadow-md group-hover:scale-[1.02] group-hover:brightness-110 transition-all duration-300">
                    76%
                  </div>
                </div>
                <span class="w-16 text-xs text-right text-slate-200 font-bold group-hover:text-cyan-300 transition-colors">$3.1M</span>
              </div>

              <!-- Stage 3 -->
              <div class="flex items-center gap-3 group cursor-pointer">
                <span class="w-20 text-xs text-slate-300 font-medium group-hover:text-cyan-300 transition-colors">Proposal</span>
                <div class="flex-1 flex justify-center">
                  <div class="w-[68%] bg-gradient-to-r from-blue-600 via-blue-500 to-cyan-400 h-9 rounded-xl flex items-center justify-center font-bold text-xs text-white shadow-md group-hover:scale-[1.02] group-hover:brightness-110 transition-all duration-300">
                    54%
                  </div>
                </div>
                <span class="w-16 text-xs text-right text-slate-200 font-bold group-hover:text-cyan-300 transition-colors">$2.2M</span>
              </div>

              <!-- Stage 4 -->
              <div class="flex items-center gap-3 group cursor-pointer">
                <span class="w-20 text-xs text-slate-300 font-medium group-hover:text-cyan-300 transition-colors">Negotiation</span>
                <div class="flex-1 flex justify-center">
                  <div class="w-[52%] bg-gradient-to-r from-blue-600 via-blue-500 to-cyan-400 h-9 rounded-xl flex items-center justify-center font-bold text-xs text-white shadow-md group-hover:scale-[1.02] group-hover:brightness-110 transition-all duration-300">
                    38%
                  </div>
                </div>
                <span class="w-16 text-xs text-right text-slate-200 font-bold group-hover:text-cyan-300 transition-colors">$1.6M</span>
              </div>

              <!-- Stage 5 -->
              <div class="flex items-center gap-3 group cursor-pointer">
                <span class="w-20 text-xs text-emerald-400 font-semibold group-hover:text-emerald-300 transition-colors">Closed Won</span>
                <div class="flex-1 flex justify-center">
                  <div class="w-[42%] bg-gradient-to-r from-cyan-400 to-emerald-400 h-9 rounded-xl flex items-center justify-center font-bold text-xs text-white shadow-lg shadow-emerald-500/20 group-hover:scale-[1.03] group-hover:brightness-110 transition-all duration-300">
                    32%
                  </div>
                </div>
                <span class="w-16 text-xs text-right text-emerald-400 font-black group-hover:scale-105 transition-transform">$1.8M</span>
              </div>
            </div>
          </div>

          <!-- Leaderboard Card with Slide & Glow -->
          <div class="lg:col-span-5 bg-[#0e172e]/90 border border-[#1b284a] rounded-2xl p-5 sm:p-6 shadow-lg backdrop-blur-md">
            <div class="flex items-center justify-between pb-3.5 mb-4 border-b border-[#1b284a]">
              <div>
                <h3 class="text-sm font-bold text-white tracking-tight">Top Performing Reps</h3>
                <p class="text-[11px] text-slate-400 mt-0.5">Quota leaders by closed revenue</p>
              </div>
              <span class="text-[10px] uppercase font-bold text-slate-400 tracking-wider">Deals Won</span>
            </div>

            <div class="space-y-3">
              <!-- Rep 1 -->
              <div class="flex items-center justify-between p-2.5 rounded-xl border border-transparent hover:border-cyan-500/30 hover:bg-[#131f3f] hover:translate-x-1.5 transition-all duration-200 cursor-pointer">
                <div class="flex items-center gap-3">
                  <span class="w-5 text-center text-xs font-black text-amber-400">#1</span>
                  <div class="w-8 h-8 rounded-full bg-cyan-500/20 text-cyan-300 font-black text-xs flex items-center justify-center border border-cyan-500/40">SC</div>
                  <div>
                    <p class="text-xs font-bold text-white">Sarah Chen</p>
                    <p class="text-[10px] text-slate-400">18 Deals Closed</p>
                  </div>
                </div>
                <div class="text-right">
                  <p class="text-xs font-black text-emerald-400">$640K</p>
                  <div class="w-16 bg-[#18233f] h-1.5 rounded-full mt-1 overflow-hidden">
                    <div class="bg-cyan-400 h-full rounded-full" style="width: 92%"></div>
                  </div>
                </div>
              </div>

              <!-- Rep 2 -->
              <div class="flex items-center justify-between p-2.5 rounded-xl border border-transparent hover:border-blue-500/30 hover:bg-[#131f3f] hover:translate-x-1.5 transition-all duration-200 cursor-pointer">
                <div class="flex items-center gap-3">
                  <span class="w-5 text-center text-xs font-bold text-slate-300">#2</span>
                  <div class="w-8 h-8 rounded-full bg-blue-500/20 text-blue-300 font-black text-xs flex items-center justify-center border border-blue-500/40">MV</div>
                  <div>
                    <p class="text-xs font-bold text-white">Marcus Vance</p>
                    <p class="text-[10px] text-slate-400">14 Deals Closed</p>
                  </div>
                </div>
                <div class="text-right">
                  <p class="text-xs font-black text-white">$510K</p>
                  <div class="w-16 bg-[#18233f] h-1.5 rounded-full mt-1 overflow-hidden">
                    <div class="bg-blue-400 h-full rounded-full" style="width: 78%"></div>
                  </div>
                </div>
              </div>

              <!-- Rep 3 -->
              <div class="flex items-center justify-between p-2.5 rounded-xl border border-transparent hover:border-violet-500/30 hover:bg-[#131f3f] hover:translate-x-1.5 transition-all duration-200 cursor-pointer">
                <div class="flex items-center gap-3">
                  <span class="w-5 text-center text-xs font-bold text-amber-600">#3</span>
                  <div class="w-8 h-8 rounded-full bg-violet-500/20 text-violet-300 font-black text-xs flex items-center justify-center border border-violet-500/40">ER</div>
                  <div>
                    <p class="text-xs font-bold text-white">Elena Rostova</p>
                    <p class="text-[10px] text-slate-400">12 Deals Closed</p>
                  </div>
                </div>
                <div class="text-right">
                  <p class="text-xs font-black text-white">$390K</p>
                  <div class="w-16 bg-[#18233f] h-1.5 rounded-full mt-1 overflow-hidden">
                    <div class="bg-violet-400 h-full rounded-full" style="width: 60%"></div>
                  </div>
                </div>
              </div>

              <!-- Rep 4 -->
              <div class="flex items-center justify-between p-2.5 rounded-xl border border-transparent hover:border-emerald-500/30 hover:bg-[#131f3f] hover:translate-x-1.5 transition-all duration-200 cursor-pointer">
                <div class="flex items-center gap-3">
                  <span class="w-5 text-center text-xs font-bold text-slate-500">#4</span>
                  <div class="w-8 h-8 rounded-full bg-emerald-500/20 text-emerald-300 font-black text-xs flex items-center justify-center border border-emerald-500/40">DK</div>
                  <div>
                    <p class="text-xs font-bold text-white">David Kim</p>
                    <p class="text-[10px] text-slate-400">9 Deals Closed</p>
                  </div>
                </div>
                <div class="text-right">
                  <p class="text-xs font-black text-white">$260K</p>
                  <div class="w-16 bg-[#18233f] h-1.5 rounded-full mt-1 overflow-hidden">
                    <div class="bg-emerald-400 h-full rounded-full" style="width: 44%"></div>
                  </div>
                </div>
              </div>

            </div>
          </div>

        </div>

      </div>

      <!-- ============================================================== -->
      <!-- VIEW 2: ADMIN DASHBOARD (REGIONAL LOAD BALANCING)               -->
      <!-- ============================================================== -->
      <div *ngIf="userContext.isAdmin()" class="space-y-6">
        
        <div class="flex items-center justify-between pb-2 border-b border-[#1b284a]">
          <div>
            <h2 class="text-xl font-bold text-white tracking-tight flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-blue-400 animate-pulse"></span>
              Regional Operations & Pod Capacity
            </h2>
            <p class="text-xs text-slate-400">Department allocation and cross-team workload management</p>
          </div>
          <div class="bg-[#0e172e] border border-[#1b284a] px-3.5 py-1.5 rounded-xl text-xs text-slate-300 font-medium hover:border-cyan-500/40 transition cursor-pointer">
            Region: <strong class="text-cyan-400 ml-1">North America Commercial ▾</strong>
          </div>
        </div>

        <!-- 4 Metric Cards -->
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5">
            <span class="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">Assigned Teams</span>
            <div class="text-2xl font-bold text-white mt-1.5">4 Pods</div>
            <p class="text-[10px] text-slate-400 mt-1">22 active field representatives</p>
          </div>

          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>Department Pipeline</span>
              <span class="text-emerald-400 font-bold bg-emerald-500/10 px-1.5 py-0.5 rounded text-[10px]">+8%</span>
            </div>
            <div class="text-2xl font-bold text-white mt-1.5">$1.98M</div>
            <p class="text-[10px] text-slate-400 mt-1">118 open commercial deals</p>
          </div>

          <div class="card-glass border border-rose-500/30 rounded-2xl p-4 sm:p-5 hover:border-rose-500/60">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>Stalled Deals Alert</span>
              <span class="bg-rose-500/20 text-rose-300 text-[10px] px-2 py-0.5 rounded-full font-bold">Action Needed</span>
            </div>
            <div class="text-2xl font-bold text-rose-400 mt-1.5">9 Deals</div>
            <p class="text-[10px] text-slate-400 mt-1">> 30 days without activity</p>
          </div>

          <div class="card-glass border border-amber-500/30 rounded-2xl p-4 sm:p-5 hover:border-amber-500/60">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>Unassigned Leads Pool</span>
              <span class="bg-amber-500/20 text-amber-300 text-[10px] px-2 py-0.5 rounded-full font-bold">Pending</span>
            </div>
            <div class="text-2xl font-bold text-amber-300 mt-1.5">14 Leads</div>
            <p class="text-[10px] text-slate-400 mt-1">Ready for Lead assignment</p>
          </div>
        </div>

        <!-- Table with Interactive Row Hovers -->
        <div class="bg-[#0e172e]/90 border border-[#1b284a] rounded-2xl overflow-hidden shadow-lg backdrop-blur-md">
          <div class="p-4 border-b border-[#1b284a] flex items-center justify-between">
            <h3 class="text-xs font-bold text-white uppercase tracking-wider">Team Load Balancing & Velocity Grid</h3>
            <span class="text-[11px] text-slate-400">Live Team Allocation</span>
          </div>
          <div class="overflow-x-auto">
            <table class="w-full text-left text-xs text-slate-300">
              <thead class="text-[11px] text-slate-400 uppercase bg-[#091124] border-b border-[#1b284a]">
                <tr>
                  <th class="py-3 px-5">Team Pod</th>
                  <th class="py-3 px-5">Team Lead</th>
                  <th class="py-3 px-5">Reps</th>
                  <th class="py-3 px-5">Open Deals</th>
                  <th class="py-3 px-5">Pipeline Value</th>
                  <th class="py-3 px-5">Avg Cycle</th>
                  <th class="py-3 px-5">Status</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-[#1b284a]/60">
                <tr class="hover:bg-[#131f3f] hover:translate-x-1 transition-all duration-200 cursor-pointer">
                  <td class="py-3 px-5 font-bold text-white">Enterprise East</td>
                  <td class="py-3 px-5">Sarah Chen</td>
                  <td class="py-3 px-5">6</td>
                  <td class="py-3 px-5">28</td>
                  <td class="py-3 px-5 font-bold text-emerald-400">$750K</td>
                  <td class="py-3 px-5">65 days</td>
                  <td class="py-3 px-5"><span class="bg-emerald-500/10 text-emerald-400 border border-emerald-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">On Track</span></td>
                </tr>
                <tr class="hover:bg-[#131f3f] hover:translate-x-1 transition-all duration-200 cursor-pointer">
                  <td class="py-3 px-5 font-bold text-white">Mid-Market West</td>
                  <td class="py-3 px-5">Mike Ross</td>
                  <td class="py-3 px-5">5</td>
                  <td class="py-3 px-5">35</td>
                  <td class="py-3 px-5 font-bold text-emerald-400">$520K</td>
                  <td class="py-3 px-5">70 days</td>
                  <td class="py-3 px-5"><span class="bg-amber-500/10 text-amber-400 border border-amber-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">High Load</span></td>
                </tr>
                <tr class="hover:bg-[#131f3f] hover:translate-x-1 transition-all duration-200 cursor-pointer">
                  <td class="py-3 px-5 font-bold text-white">Strategic Accounts</td>
                  <td class="py-3 px-5">Anita Desai</td>
                  <td class="py-3 px-5">4</td>
                  <td class="py-3 px-5">15</td>
                  <td class="py-3 px-5 font-bold text-emerald-400">$980K</td>
                  <td class="py-3 px-5">110 days</td>
                  <td class="py-3 px-5"><span class="bg-emerald-500/10 text-emerald-400 border border-emerald-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">On Track</span></td>
                </tr>
                <tr class="hover:bg-[#131f3f] hover:translate-x-1 transition-all duration-200 cursor-pointer">
                  <td class="py-3 px-5 font-bold text-white">Commercial North</td>
                  <td class="py-3 px-5">Kenji Tanaka</td>
                  <td class="py-3 px-5">7</td>
                  <td class="py-3 px-5">42</td>
                  <td class="py-3 px-5 font-bold text-emerald-400">$610K</td>
                  <td class="py-3 px-5">55 days</td>
                  <td class="py-3 px-5"><span class="bg-amber-500/10 text-amber-400 border border-amber-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">High Load</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

      </div>

      <!-- ============================================================== -->
      <!-- VIEW 3: TEAM LEAD DASHBOARD (OPERATIONAL & COACHING BOARD)     -->
      <!-- ============================================================== -->
      <div *ngIf="userContext.isTeamLead()" class="space-y-6">
        
        <div class="flex items-center justify-between pb-2 border-b border-[#1b284a]">
          <div>
            <h2 class="text-xl font-bold text-white tracking-tight flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-teal-400 animate-pulse"></span>
              Team Operational Board — Enterprise East
            </h2>
            <p class="text-xs text-slate-400">Pod Coaching, SLA Tracking & Rep Quota Attainment</p>
          </div>
          <button class="bg-gradient-to-r from-blue-600 to-cyan-500 hover:from-blue-500 hover:to-cyan-400 text-white font-semibold text-xs px-4 py-2.5 rounded-xl shadow-lg shadow-cyan-500/20 hover:scale-105 transition-all duration-200 flex items-center gap-1.5">
            <span class="material-symbols-outlined text-sm">person_add</span>
            Assign Leads to Reps
          </button>
        </div>

        <!-- 4 Metric Cards -->
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5">
            <span class="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">Team Target</span>
            <div class="text-xl font-bold text-white mt-1">$410k / $500k</div>
            <div class="flex items-center justify-between text-xs text-slate-400 mt-2.5">
              <div class="w-3/4 bg-[#18233f] h-2 rounded-full overflow-hidden shimmer-bar">
                <div class="bg-gradient-to-r from-cyan-400 to-emerald-400 h-full rounded-full" style="width: 82%"></div>
              </div>
              <span class="font-bold text-emerald-400 text-xs">82%</span>
            </div>
          </div>

          <div class="card-glass border border-rose-500/30 rounded-2xl p-4 sm:p-5 hover:border-rose-500/60">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>SLA Breached Leads</span>
              <span class="material-symbols-outlined text-rose-400 text-sm">warning</span>
            </div>
            <div class="text-2xl font-bold text-rose-400 mt-1">5 Leads</div>
            <p class="text-[10px] text-slate-400 mt-1">First contact > 24 hrs overdue</p>
          </div>

          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>Calls & Meetings</span>
              <span class="material-symbols-outlined text-cyan-400 text-sm">call</span>
            </div>
            <div class="text-2xl font-bold text-cyan-300 mt-1">42 Logged</div>
            <p class="text-[10px] text-slate-400 mt-1">Today's outbound pod volume</p>
          </div>

          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>Deals in Closing</span>
              <span class="material-symbols-outlined text-violet-400 text-sm">work</span>
            </div>
            <div class="text-xl font-bold text-white mt-1">7 Deals · $180k</div>
            <p class="text-[10px] text-slate-400 mt-1">Avg. close probability: 74%</p>
          </div>
        </div>

        <!-- Coaching Grid -->
        <div class="bg-[#0e172e]/90 border border-[#1b284a] rounded-2xl overflow-hidden shadow-lg backdrop-blur-md">
          <div class="p-4 border-b border-[#1b284a] flex items-center justify-between">
            <h3 class="text-xs font-bold text-white uppercase tracking-wider">Individual Sales Rep Coaching Grid</h3>
            <span class="text-[11px] text-slate-400">Coaching & Quota Flags</span>
          </div>
          <div class="overflow-x-auto">
            <table class="w-full text-left text-xs text-slate-300">
              <thead class="text-[11px] text-slate-400 uppercase bg-[#091124] border-b border-[#1b284a]">
                <tr>
                  <th class="py-3 px-5">Sales Rep</th>
                  <th class="py-3 px-5">Leads</th>
                  <th class="py-3 px-5">Won Revenue</th>
                  <th class="py-3 px-5">Attainment</th>
                  <th class="py-3 px-5">Coaching Flags</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-[#1b284a]/60">
                <tr class="hover:bg-[#131f3f] hover:translate-x-1 transition-all duration-200 cursor-pointer">
                  <td class="py-3 px-5 font-bold text-white flex items-center gap-2.5">
                    <div class="w-7 h-7 rounded-full bg-emerald-500/20 text-emerald-400 text-xs font-bold flex items-center justify-center">EV</div>
                    Elena Vance
                  </td>
                  <td class="py-3 px-5">38</td>
                  <td class="py-3 px-5 font-bold text-emerald-400">$147k</td>
                  <td class="py-3 px-5">
                    <div class="flex items-center gap-2">
                      <div class="w-24 bg-[#18233f] h-1.5 rounded-full overflow-hidden shimmer-bar">
                        <div class="bg-emerald-400 h-full rounded-full" style="width: 98%"></div>
                      </div>
                      <span class="text-xs font-bold text-emerald-400">98%</span>
                    </div>
                  </td>
                  <td class="py-3 px-5"><span class="bg-emerald-500/10 text-emerald-400 border border-emerald-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">Top Performer</span></td>
                </tr>

                <tr class="hover:bg-[#131f3f] hover:translate-x-1 transition-all duration-200 cursor-pointer">
                  <td class="py-3 px-5 font-bold text-white flex items-center gap-2.5">
                    <div class="w-7 h-7 rounded-full bg-cyan-500/20 text-cyan-400 text-xs font-bold flex items-center justify-center">MC</div>
                    Marcus Chen
                  </td>
                  <td class="py-3 px-5">44</td>
                  <td class="py-3 px-5 font-bold text-emerald-400">$123k</td>
                  <td class="py-3 px-5">
                    <div class="flex items-center gap-2">
                      <div class="w-24 bg-[#18233f] h-1.5 rounded-full overflow-hidden shimmer-bar">
                        <div class="bg-cyan-400 h-full rounded-full" style="width: 82%"></div>
                      </div>
                      <span class="text-xs font-bold text-cyan-400">82%</span>
                    </div>
                  </td>
                  <td class="py-3 px-5"><span class="bg-cyan-500/10 text-cyan-400 border border-cyan-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">On Track</span></td>
                </tr>

                <tr class="hover:bg-[#131f3f] hover:translate-x-1 transition-all duration-200 cursor-pointer">
                  <td class="py-3 px-5 font-bold text-white flex items-center gap-2.5">
                    <div class="w-7 h-7 rounded-full bg-amber-500/20 text-amber-400 text-xs font-bold flex items-center justify-center">SJ</div>
                    Sarah Jenkins
                  </td>
                  <td class="py-3 px-5">51</td>
                  <td class="py-3 px-5 font-bold text-slate-200">$81k</td>
                  <td class="py-3 px-5">
                    <div class="flex items-center gap-2">
                      <div class="w-24 bg-[#18233f] h-1.5 rounded-full overflow-hidden shimmer-bar">
                        <div class="bg-amber-400 h-full rounded-full" style="width: 54%"></div>
                      </div>
                      <span class="text-xs font-bold text-amber-400">54%</span>
                    </div>
                  </td>
                  <td class="py-3 px-5"><span class="bg-rose-500/10 text-rose-400 border border-rose-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-semibold">3 Overdue Follow-ups</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

      </div>

      <!-- ============================================================== -->
      <!-- VIEW 4: EMPLOYEE DASHBOARD (DAILY ACTION CENTER)               -->
      <!-- ============================================================== -->
      <div *ngIf="userContext.isEmployee()" class="space-y-6">
        
        <div class="flex items-center justify-between pb-2 border-b border-[#1b284a]">
          <div>
            <h2 class="text-xl font-bold text-white tracking-tight flex items-center gap-2">
              <span class="w-2.5 h-2.5 rounded-full bg-emerald-400 animate-pulse"></span>
              Daily Action Center — Sales Execution View
            </h2>
            <p class="text-xs text-slate-400">Priority Follow-ups & Deals Closing This Month</p>
          </div>
          <div class="bg-[#0e172e] border border-cyan-500/30 px-3.5 py-1.5 rounded-xl text-xs font-semibold flex items-center gap-2 shadow-sm">
            <span class="text-slate-400">Monthly Quota:</span>
            <span class="text-cyan-300 font-bold">$98,000 / $100,000 (98%)</span>
          </div>
        </div>

        <!-- 4 Action Cards -->
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div class="card-glass border border-amber-500/30 rounded-2xl p-4 sm:p-5 hover:border-amber-500/60">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>Fresh Leads</span>
              <span class="text-amber-400 text-sm">🔥</span>
            </div>
            <div class="text-2xl font-bold text-amber-300 mt-1.5">4 Leads</div>
            <p class="text-[10px] text-slate-400 mt-1">Awaiting first response</p>
          </div>

          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5">
            <span class="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">Meetings Today</span>
            <div class="text-2xl font-bold text-white mt-1.5">3 Demos</div>
            <p class="text-[10px] text-cyan-400 mt-1">Next call at 2:30 PM</p>
          </div>

          <div class="card-glass border border-rose-500/30 rounded-2xl p-4 sm:p-5 hover:border-rose-500/60">
            <div class="flex items-center justify-between text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
              <span>Tasks Due Today</span>
              <span class="text-rose-400 text-sm">⚠️</span>
            </div>
            <div class="text-2xl font-bold text-rose-400 mt-1.5">6 Tasks</div>
            <p class="text-[10px] text-slate-400 mt-1">Quotes & MSA follow-ups</p>
          </div>

          <div class="card-glass border border-[#1b284a] rounded-2xl p-4 sm:p-5">
            <span class="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">My Active Deals</span>
            <div class="text-2xl font-bold text-emerald-400 mt-1.5">$240,000</div>
            <p class="text-[10px] text-slate-400 mt-1">Across 8 prospects</p>
          </div>
        </div>

        <!-- Priority Agenda + Deals Closing -->
        <div class="grid grid-cols-1 lg:grid-cols-12 gap-5">
          
          <!-- Agenda -->
          <div class="lg:col-span-6 bg-[#0e172e]/90 border border-[#1b284a] rounded-2xl p-5 shadow-lg backdrop-blur-md">
            <h3 class="text-xs font-bold text-white uppercase tracking-wider mb-3.5">Priority Execution Checklist</h3>
            <div class="space-y-3">
              <div class="p-3.5 bg-[#091124] border border-[#1b284a] hover:border-cyan-500/40 rounded-xl flex items-center justify-between transition-all duration-200">
                <div class="flex items-center gap-3">
                  <input type="checkbox" class="w-4 h-4 rounded bg-[#18233f] border-slate-600 text-cyan-500 focus:ring-0">
                  <span class="text-xs text-slate-200 font-medium">Call Johnathan Vance — Apex Logistics</span>
                </div>
                <div class="flex items-center gap-2">
                  <span class="bg-rose-500/15 text-rose-300 border border-rose-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-bold">Urgent</span>
                  <button class="bg-blue-600 hover:bg-blue-500 text-white text-xs px-3 py-1 rounded-lg font-semibold hover:scale-105 transition-transform">Call</button>
                </div>
              </div>

              <div class="p-3.5 bg-[#091124] border border-[#1b284a] hover:border-cyan-500/40 rounded-xl flex items-center justify-between transition-all duration-200">
                <div class="flex items-center gap-3">
                  <input type="checkbox" class="w-4 h-4 rounded bg-[#18233f] border-slate-600 text-cyan-500 focus:ring-0">
                  <span class="text-xs text-slate-200 font-medium">Product Demo with Acme Global</span>
                </div>
                <div class="flex items-center gap-2">
                  <span class="bg-cyan-500/15 text-cyan-300 border border-cyan-500/30 text-[10px] px-2.5 py-0.5 rounded-full font-bold">2:30 PM</span>
                  <button class="bg-indigo-600 hover:bg-indigo-500 text-white text-xs px-3 py-1 rounded-lg font-semibold hover:scale-105 transition-transform">Join</button>
                </div>
              </div>

              <div class="p-3.5 bg-[#091124] border border-[#1b284a] hover:border-cyan-500/40 rounded-xl flex items-center justify-between transition-all duration-200">
                <div class="flex items-center gap-3">
                  <input type="checkbox" class="w-4 h-4 rounded bg-[#18233f] border-slate-600 text-cyan-500 focus:ring-0">
                  <span class="text-xs text-slate-200 font-medium">Send revised MSA to CloudScale Inc</span>
                </div>
                <span class="text-[10px] text-slate-400">Due 5:00 PM</span>
              </div>
            </div>
          </div>

          <!-- Closing Deals -->
          <div class="lg:col-span-6 bg-[#0e172e]/90 border border-[#1b284a] rounded-2xl p-5 shadow-lg backdrop-blur-md">
            <h3 class="text-xs font-bold text-white uppercase tracking-wider mb-3.5">My Deals Closing This Month</h3>
            <div class="space-y-3">
              <div class="p-3.5 bg-[#091124] border border-[#1b284a] hover:border-emerald-500/40 rounded-xl flex items-center justify-between transition-all duration-200">
                <div>
                  <h4 class="text-xs font-bold text-white">CloudScale Inc</h4>
                  <div class="flex items-center gap-2 mt-1">
                    <span class="text-emerald-400 font-black text-xs">$48,000</span>
                    <span class="bg-emerald-500/10 text-emerald-300 border border-emerald-500/30 text-[10px] px-2 py-0.5 rounded-full">Contract Review</span>
                  </div>
                </div>
                <div class="text-right">
                  <p class="text-sm font-black text-white">90%</p>
                  <p class="text-[10px] text-slate-400">Close: Nov 28</p>
                </div>
              </div>

              <div class="p-3.5 bg-[#091124] border border-[#1b284a] hover:border-blue-500/40 rounded-xl flex items-center justify-between transition-all duration-200">
                <div>
                  <h4 class="text-xs font-bold text-white">Nova Tech</h4>
                  <div class="flex items-center gap-2 mt-1">
                    <span class="text-emerald-400 font-black text-xs">$36,000</span>
                    <span class="bg-blue-500/10 text-blue-300 border border-blue-500/30 text-[10px] px-2 py-0.5 rounded-full">Negotiation</span>
                  </div>
                </div>
                <div class="text-right">
                  <p class="text-sm font-black text-white">85%</p>
                  <p class="text-[10px] text-slate-400">Close: Nov 30</p>
                </div>
              </div>
            </div>
          </div>

        </div>

      </div>

    </div>
  `
})
export class DashboardComponent {
  userContext = inject(UserContextService);
}