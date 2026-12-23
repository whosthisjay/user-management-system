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
import { Country } from '../../core/models/api.models';
import { CountryService } from '../../core/services/country.service';
import { ToastService } from '../../core/services/toast.service';
import { extractErrorMessage } from '../../core/utils/error.util';
import { ConfirmDialogComponent } from '../../shared/confirm-dialog.component';
import { CountryDialogComponent } from './country-dialog.component';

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
  template: `
    <div class="page-shell">
      <div class="page-header">
        <div>
          <h1>Countries</h1>
          <p class="page-subtitle">Redis-cached ISO country directory ({{ filteredCountries().length }} records)</p>
        </div>

        <div class="header-actions">
          <button mat-stroked-button class="pill-btn" (click)="clearCache()">
            <mat-icon>cached</mat-icon>
            Flush Cache
          </button>
          <button mat-flat-button class="pill-btn" (click)="openDialog()">
            <mat-icon>add</mat-icon>
            New Country
          </button>
        </div>
      </div>

      <div class="surface-card">
        @if (loading()) {
          <mat-progress-bar mode="indeterminate" />
        }

        <div class="toolbar-row">
          <div class="toolbar-group">
            <mat-form-field class="search-field">
              <mat-icon matPrefix>search</mat-icon>
              <input
                matInput
                placeholder="Filter by name, ISO, or phone code..."
                [ngModel]="searchText()"
                (ngModelChange)="onSearchChange($event)"
              >
              @if (searchText()) {
                <button mat-icon-button matSuffix type="button" (click)="onSearchChange('')">
                  <mat-icon>close</mat-icon>
                </button>
              }
            </mat-form-field>
          </div>

          <mat-button-toggle-group
            [ngModel]="activeFilter()"
            (ngModelChange)="onActiveFilterChange($event)"
            aria-label="Status filter"
          >
            <mat-button-toggle value="all">All</mat-button-toggle>
            <mat-button-toggle value="true">Active</mat-button-toggle>
            <mat-button-toggle value="false">Inactive</mat-button-toggle>
          </mat-button-toggle-group>
        </div>

        @if (!loading() && filteredCountries().length === 0) {
          <div class="empty-state">No countries found.</div>
        } @else {
          <div class="table-scroll">
            <table mat-table [dataSource]="pagedCountries()">
              <ng-container matColumnDef="id">
                <th mat-header-cell *matHeaderCellDef>ID</th>
                <td mat-cell *matCellDef="let country" class="mono">#{{ country.id }}</td>
              </ng-container>

              <ng-container matColumnDef="name">
                <th mat-header-cell *matHeaderCellDef>Country</th>
                <td mat-cell *matCellDef="let country">
                  <strong class="primary-name">{{ country.name }}</strong>
                </td>
              </ng-container>

              <ng-container matColumnDef="code">
                <th mat-header-cell *matHeaderCellDef>ISO Code</th>
                <td mat-cell *matCellDef="let country">
                  <span class="pill pill-neutral">{{ country.code }}</span>
                </td>
              </ng-container>

              <ng-container matColumnDef="phoneCode">
                <th mat-header-cell *matHeaderCellDef>Phone Code</th>
                <td mat-cell *matCellDef="let country" class="mono">{{ country.phoneCode }}</td>
              </ng-container>

              <ng-container matColumnDef="active">
                <th mat-header-cell *matHeaderCellDef>Status</th>
                <td mat-cell *matCellDef="let country">
                  <span class="pill" [class]="country.active ? 'pill-active' : 'pill-inactive'">
                    {{ country.active ? 'Active' : 'Inactive' }}
                  </span>
                </td>
              </ng-container>

              <ng-container matColumnDef="states">
                <th mat-header-cell *matHeaderCellDef>States</th>
                <td mat-cell *matCellDef="let country">
                  <a [routerLink]="['/states']" [queryParams]="{ countryId: country.id }" class="view-link">
                    View states →
                  </a>
                </td>
              </ng-container>

              <ng-container matColumnDef="actions">
                <th mat-header-cell *matHeaderCellDef style="text-align: right;"></th>
                <td mat-cell *matCellDef="let country" style="text-align: right;">
                  <button mat-icon-button [matMenuTriggerFor]="rowMenu" aria-label="Country actions">
                    <mat-icon>more_horiz</mat-icon>
                  </button>
                  <mat-menu #rowMenu="matMenu">
                    <button mat-menu-item (click)="openDialog(country)">
                      <mat-icon>edit</mat-icon>
                      <span>Edit</span>
                    </button>
                    <button mat-menu-item (click)="deleteCountry(country)">
                      <mat-icon color="warn">delete</mat-icon>
                      <span>Delete</span>
                    </button>
                  </mat-menu>
                </td>
              </ng-container>

              <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
              <tr mat-row *matRowDef="let row; columns: displayedColumns;"></tr>
            </table>
          </div>

          <mat-paginator
            [length]="filteredCountries().length"
            [pageIndex]="safePage()"
            [pageSize]="pageSize()"
            [pageSizeOptions]="[10, 20, 50]"
            showFirstLastButtons
            (page)="onPage($event)"
          />
        }
      </div>
    </div>
  `,
  styles: [`
    .header-actions {
      display: flex;
      gap: 10px;
      flex-wrap: wrap;
    }
    .pill-btn {
      border-radius: 999px;
      height: 40px;
    }
    .search-field {
      width: 300px;
    }
    .table-scroll {
      overflow-x: auto;
    }
    .primary-name {
      font-weight: 500;
      color: #1f2723;
    }
    .view-link {
      font-size: 12.5px;
      font-weight: 500;
      color: #3d755a;
      text-decoration: underline;
    }
    .view-link:hover {
      color: #1f4d37;
    }
  `]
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
