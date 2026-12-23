import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute } from '@angular/router';
import { Country, StateItem } from '../../../core/models/api.models';
import { CountryService } from '../../../core/services/country.service';
import { StateService } from '../../../core/services/state.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/utils/error.util';
import { ConfirmDialogComponent } from '../../../shared/confirm-dialog/confirm-dialog.component';
import { StateDialogComponent } from '../state-dialog/state-dialog.component';

@Component({
  selector: 'app-states',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatButtonToggleModule,
    MatIconModule,
    MatMenuModule,
    MatProgressBarModule
  ],
  templateUrl: './states.component.html',
  styleUrl: './states.component.scss'
})
export class StatesComponent implements OnInit {
  private readonly stateService = inject(StateService);
  private readonly countryService = inject(CountryService);
  private readonly toastService = inject(ToastService);
  private readonly route = inject(ActivatedRoute);
  private readonly dialog = inject(MatDialog);

  readonly displayedColumns = ['id', 'name', 'code', 'country', 'active', 'actions'];

  readonly loading = signal(false);
  readonly countries = signal<Country[]>([]);
  readonly states = signal<StateItem[]>([]);
  readonly selectedCountryId = signal<number | null>(null);
  readonly searchText = signal('');
  readonly activeFilter = signal<'all' | 'true' | 'false'>('all');
  readonly currentPage = signal(0);
  readonly pageSize = signal(10);

  readonly filteredStates = computed(() => {
    const query = this.searchText().trim().toLowerCase();
    const list = this.states();
    if (!query) return list;
    return list.filter(
      (s) =>
        s.name.toLowerCase().includes(query) ||
        s.code.toLowerCase().includes(query) ||
        s.countryName.toLowerCase().includes(query)
    );
  });

  readonly totalPages = computed(() =>
    Math.max(1, Math.ceil(this.filteredStates().length / this.pageSize()))
  );

  readonly safePage = computed(() =>
    Math.min(this.currentPage(), this.totalPages() - 1)
  );

  readonly pagedStates = computed(() => {
    const start = this.safePage() * this.pageSize();
    return this.filteredStates().slice(start, start + this.pageSize());
  });

  ngOnInit(): void {
    const paramId = this.route.snapshot.queryParamMap.get('countryId');
    const requestedCountryId = paramId ? Number(paramId) : null;

    this.countryService.getCountries().subscribe({
      next: (countries) => {
        this.countries.set(countries);
        if (requestedCountryId && !Number.isNaN(requestedCountryId)) {
          this.selectedCountryId.set(requestedCountryId);
        } else {
          const india = countries.find((c) => c.code === 'IN');
          this.selectedCountryId.set(india ? india.id : null);
        }
        this.loadStates();
      },
      error: (err) => {
        this.toastService.error(extractErrorMessage(err, 'Failed to load countries'));
        this.loadStates();
      }
    });
  }

  loadStates(): void {
    this.loading.set(true);
    const filter = this.activeFilter();
    const activeOnly = filter === 'all' ? undefined : filter === 'true';
    const countryId = this.selectedCountryId();

    const request$ = countryId
      ? this.stateService.getStatesByCountry(countryId, activeOnly)
      : this.stateService.getStates(activeOnly);

    request$.subscribe({
      next: (data) => {
        this.states.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.toastService.error(extractErrorMessage(err, 'Failed to load states'));
      }
    });
  }

  onCountryChange(countryId: number | null): void {
    this.selectedCountryId.set(countryId);
    this.currentPage.set(0);
    this.loadStates();
  }

  onSearchChange(value: string): void {
    this.searchText.set(value);
    this.currentPage.set(0);
  }

  onActiveFilterChange(val: 'all' | 'true' | 'false'): void {
    this.activeFilter.set(val);
    this.currentPage.set(0);
    this.loadStates();
  }

  onPage(event: PageEvent): void {
    this.currentPage.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

  openDialog(state?: StateItem): void {
    const ref = this.dialog.open(StateDialogComponent, {
      data: {
        countries: this.countries(),
        defaultCountryId: this.selectedCountryId(),
        state
      }
    });
    ref.afterClosed().subscribe((saved) => {
      if (saved) {
        this.loadStates();
      }
    });
  }

  deleteState(state: StateItem): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: 'Delete State',
        message: `Are you sure you want to delete "${state.name}" (${state.code})?`
      }
    });

    ref.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;

      this.stateService.deleteState(state.id).subscribe({
        next: (msg) => {
          this.toastService.success(msg || 'State deleted');
          this.loadStates();
        },
        error: (err) => this.toastService.error(extractErrorMessage(err, 'Failed to delete state'))
      });
    });
  }

  clearCache(): void {
    this.stateService.clearCache().subscribe({
      next: (msg) => {
        this.toastService.success(msg || 'State caches cleared');
        this.loadStates();
      },
      error: (err) => this.toastService.error(extractErrorMessage(err, 'Failed to clear cache'))
    });
  }
}
