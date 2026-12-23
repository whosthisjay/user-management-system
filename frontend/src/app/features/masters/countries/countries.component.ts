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
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { Country } from '../../../core/models/api.models';
import { CountryService } from '../../../core/services/country.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/utils/error.util';
import { ConfirmDialogComponent } from '../../../shared/confirm-dialog/confirm-dialog.component';
import { CountryDialogComponent } from '../country-dialog/country-dialog.component';

@Component({
  selector: 'app-countries',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    MatTableModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatButtonToggleModule,
    MatIconModule,
    MatMenuModule,
    MatProgressBarModule
  ],
  templateUrl: './countries.component.html',
  styleUrl: './countries.component.scss'
})
export class CountriesComponent implements OnInit {
  private readonly countryService = inject(CountryService);
  private readonly toastService = inject(ToastService);
  private readonly dialog = inject(MatDialog);

  readonly displayedColumns = ['id', 'name', 'code', 'phoneCode', 'active', 'states', 'actions'];

  readonly loading = signal(false);
  readonly countries = signal<Country[]>([]);
  readonly searchText = signal('');
  readonly activeFilter = signal<'all' | 'true' | 'false'>('all');
  readonly currentPage = signal(0);
  readonly pageSize = signal(10);

  readonly filteredCountries = computed(() => {
    const query = this.searchText().trim().toLowerCase();
    const list = this.countries();
    if (!query) return list;
    return list.filter(
      (c) =>
        c.name.toLowerCase().includes(query) ||
        c.code.toLowerCase().includes(query) ||
        c.phoneCode.toLowerCase().includes(query)
    );
  });

  readonly totalPages = computed(() =>
    Math.max(1, Math.ceil(this.filteredCountries().length / this.pageSize()))
  );

  readonly safePage = computed(() =>
    Math.min(this.currentPage(), this.totalPages() - 1)
  );

  readonly pagedCountries = computed(() => {
    const start = this.safePage() * this.pageSize();
    return this.filteredCountries().slice(start, start + this.pageSize());
  });

  ngOnInit(): void {
    this.loadCountries();
  }

  loadCountries(): void {
    this.loading.set(true);
    const filter = this.activeFilter();
    const activeOnly = filter === 'all' ? undefined : filter === 'true';

    this.countryService.getCountries(activeOnly).subscribe({
      next: (data) => {
        this.countries.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.toastService.error(extractErrorMessage(err, 'Failed to load countries'));
      }
    });
  }

  onSearchChange(value: string): void {
    this.searchText.set(value);
    this.currentPage.set(0);
  }

  onActiveFilterChange(val: 'all' | 'true' | 'false'): void {
    this.activeFilter.set(val);
    this.currentPage.set(0);
    this.loadCountries();
  }

  onPage(event: PageEvent): void {
    this.currentPage.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

  openDialog(country?: Country): void {
    const ref = this.dialog.open(CountryDialogComponent, {
      data: { country }
    });
    ref.afterClosed().subscribe((saved) => {
      if (saved) {
        this.loadCountries();
      }
    });
  }

  deleteCountry(country: Country): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: 'Delete Country',
        message: `Delete "${country.name}" (${country.code})? Countries with existing states cannot be deleted.`
      }
    });

    ref.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;

      this.countryService.deleteCountry(country.id).subscribe({
        next: (msg) => {
          this.toastService.success(msg || 'Country deleted');
          this.loadCountries();
        },
        error: (err) => this.toastService.error(extractErrorMessage(err, 'Failed to delete country'))
      });
    });
  }

  clearCache(): void {
    this.countryService.clearCache().subscribe({
      next: (msg) => {
        this.toastService.success(msg || 'Country caches cleared');
        this.loadCountries();
      },
      error: (err) => this.toastService.error(extractErrorMessage(err, 'Failed to clear cache'))
    });
  }
}
