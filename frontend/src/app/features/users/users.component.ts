import { CommonModule, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { PagedResponse, User } from '../../core/models/api.models';
import { ToastService } from '../../core/services/toast.service';
import { UserService } from '../../core/services/user.service';
import { extractErrorMessage } from '../../core/utils/error.util';
import { ConfirmDialogComponent } from '../../shared/confirm-dialog.component';
import { UserDialogComponent } from './user-dialog.component';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    DatePipe,
    MatTableModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatProgressBarModule
  ],
  template: `
    <div class="page-shell">
      <div class="page-header">
        <div>
          <h1>Users</h1>
          <p class="page-subtitle">Manage registered profiles, pagination, and account updates</p>
        </div>
        <button mat-flat-button class="pill-cta" (click)="openDialog('create')">
          <mat-icon>add</mat-icon>
          New User
        </button>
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
                placeholder="Search name or email..."
                [ngModel]="search()"
                (ngModelChange)="search.set($event)"
                (keyup.enter)="applyFilters()"
              >
              @if (search()) {
                <button mat-icon-button matSuffix type="button" (click)="clearSearch()">
                  <mat-icon>close</mat-icon>
                </button>
              }
            </mat-form-field>

            <button mat-stroked-button (click)="applyFilters()">Search</button>
          </div>

          <div class="toolbar-group">
            <mat-form-field class="compact-select">
              <mat-label>Sort by</mat-label>
              <mat-select [ngModel]="sortBy()" (ngModelChange)="onSortChange($event)">
                <mat-option value="id">ID</mat-option>
                <mat-option value="name">Name</mat-option>
                <mat-option value="age">Age</mat-option>
                <mat-option value="email">Email</mat-option>
                <mat-option value="createdAt">Created</mat-option>
              </mat-select>
            </mat-form-field>

            <mat-form-field class="compact-select-xs">
              <mat-label>Order</mat-label>
              <mat-select [ngModel]="sortDir()" (ngModelChange)="onSortDirChange($event)">
                <mat-option value="asc">Asc</mat-option>
                <mat-option value="desc">Desc</mat-option>
              </mat-select>
            </mat-form-field>
          </div>
        </div>

        @if (!loading() && pagedData().content.length === 0) {
          <div class="empty-state">No users found matching your criteria.</div>
        } @else {
          <div class="table-scroll">
            <table mat-table [dataSource]="pagedData().content">
              <ng-container matColumnDef="user">
                <th mat-header-cell *matHeaderCellDef>User</th>
                <td mat-cell *matCellDef="let user">
                  <div class="user-cell">
                    <span class="avatar">{{ initials(user.name) }}</span>
                    <div>
                      <div class="primary-name">{{ user.name }}</div>
                      <div class="secondary-sub">{{ user.email }}</div>
                    </div>
                  </div>
                </td>
              </ng-container>

              <ng-container matColumnDef="contact">
                <th mat-header-cell *matHeaderCellDef>Contact</th>
                <td mat-cell *matCellDef="let user">
                  <div class="mono">{{ user.mobileNumber }}</div>
                  <div class="secondary-sub truncate" [title]="user.address">{{ user.address }}</div>
                </td>
              </ng-container>

              <ng-container matColumnDef="profile">
                <th mat-header-cell *matHeaderCellDef>Profile</th>
                <td mat-cell *matCellDef="let user">
                  <span class="pill pill-neutral">{{ user.gender }}</span>
                  <span class="secondary-sub" style="margin-left: 8px;">{{ user.age }} yrs</span>
                </td>
              </ng-container>

              <ng-container matColumnDef="hobbies">
                <th mat-header-cell *matHeaderCellDef>Hobbies</th>
                <td mat-cell *matCellDef="let user">
                  <div class="chips-row">
                    @for (hobby of user.hobbies.slice(0, 3); track hobby) {
                      <span class="pill pill-neutral">{{ hobby }}</span>
                    }
                    @if (user.hobbies.length > 3) {
                      <span class="secondary-sub">+{{ user.hobbies.length - 3 }}</span>
                    }
                  </div>
                </td>
              </ng-container>

              <ng-container matColumnDef="createdAt">
                <th mat-header-cell *matHeaderCellDef>Joined</th>
                <td mat-cell *matCellDef="let user" class="secondary-sub">
                  {{ user.createdAt | date:'mediumDate' }}
                </td>
              </ng-container>

              <ng-container matColumnDef="actions">
                <th mat-header-cell *matHeaderCellDef style="text-align: right;"></th>
                <td mat-cell *matCellDef="let user" style="text-align: right;">
                  <button mat-icon-button [matMenuTriggerFor]="rowMenu" aria-label="User actions">
                    <mat-icon>more_horiz</mat-icon>
                  </button>
                  <mat-menu #rowMenu="matMenu">
                    <button mat-menu-item (click)="openDialog('view', user)">
                      <mat-icon>visibility</mat-icon>
                      <span>View details</span>
                    </button>
                    <button mat-menu-item (click)="openDialog('edit', user)">
                      <mat-icon>edit</mat-icon>
                      <span>Full edit (PUT)</span>
                    </button>
                    <button mat-menu-item (click)="openDialog('patch', user)">
                      <mat-icon>tune</mat-icon>
                      <span>Quick update (PATCH)</span>
                    </button>
                    <button mat-menu-item (click)="deleteUser(user)">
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
            [length]="pagedData().totalElements"
            [pageIndex]="pagedData().pageNumber"
            [pageSize]="pageSize()"
            [pageSizeOptions]="[5, 10, 20]"
            showFirstLastButtons
            (page)="onPage($event)"
          />
        }
      </div>
    </div>
  `,
  styles: [`
    .pill-cta {
      border-radius: 999px;
      height: 40px;
      padding: 0 18px;
    }
    .search-field {
      width: 280px;
    }
    .compact-select {
      width: 136px;
    }
    .compact-select-xs {
      width: 105px;
    }
    .table-scroll {
      overflow-x: auto;
    }
    .user-cell {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 6px 0;
    }
    .avatar {
      width: 34px;
      height: 34px;
      border-radius: 50%;
      background: #e3f2ea;
      color: #1f4d37;
      border: 1px solid #c8e6d5;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: 12px;
      font-weight: 600;
      flex-shrink: 0;
    }
    .primary-name {
      font-weight: 500;
      color: #1f2723;
    }
    .secondary-sub {
      font-size: 12px;
      color: #6b7570;
    }
    .truncate {
      max-width: 190px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .chips-row {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 4px;
    }
  `]
})
export class UsersComponent implements OnInit {
  private readonly userService = inject(UserService);
  private readonly toastService = inject(ToastService);
  private readonly dialog = inject(MatDialog);

  readonly displayedColumns = ['user', 'contact', 'profile', 'hobbies', 'createdAt', 'actions'];

  readonly loading = signal(false);
  readonly search = signal('');
  readonly sortBy = signal('id');
  readonly sortDir = signal<'asc' | 'desc'>('asc');
  readonly pageSize = signal(10);
  readonly currentPage = signal(0);

  readonly pagedData = signal<PagedResponse<User>>({
    content: [],
    pageNumber: 0,
    pageSize: 10,
    totalElements: 0,
    totalPages: 0,
    last: true
  });

  ngOnInit(): void {
    this.loadUsers();
  }

  initials(name: string): string {
    return (name || 'U')
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() ?? '')
      .join('');
  }

  loadUsers(): void {
    this.loading.set(true);
    this.userService
      .getUsers({
        page: this.currentPage(),
        size: this.pageSize(),
        sortBy: this.sortBy(),
        sortDir: this.sortDir(),
        search: this.search()
      })
      .subscribe({
        next: (data) => {
          this.pagedData.set(data);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.toastService.error(extractErrorMessage(err, 'Failed to load users'));
        }
      });
  }

  applyFilters(): void {
    this.currentPage.set(0);
    this.loadUsers();
  }

  clearSearch(): void {
    this.search.set('');
    this.currentPage.set(0);
    this.loadUsers();
  }

  onSortChange(value: string): void {
    this.sortBy.set(value);
    this.currentPage.set(0);
    this.loadUsers();
  }

  onSortDirChange(value: 'asc' | 'desc'): void {
    this.sortDir.set(value);
    this.currentPage.set(0);
    this.loadUsers();
  }

  onPage(event: PageEvent): void {
    this.currentPage.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.loadUsers();
  }

  openDialog(mode: 'create' | 'edit' | 'patch' | 'view', user?: User): void {
    const ref = this.dialog.open(UserDialogComponent, {
      data: { mode, user }
    });
    ref.afterClosed().subscribe((saved) => {
      if (saved) {
        this.loadUsers();
      }
    });
  }

  deleteUser(user: User): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: 'Delete User',
        message: `Are you sure you want to delete "${user.name}" (${user.email})? This action cannot be undone.`
      }
    });

    ref.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;

      this.userService.deleteUser(user.id).subscribe({
        next: (msg) => {
          this.toastService.success(msg || 'User deleted');
          this.loadUsers();
        },
        error: (err) => this.toastService.error(extractErrorMessage(err, 'Failed to delete user'))
      });
    });
  }
}
