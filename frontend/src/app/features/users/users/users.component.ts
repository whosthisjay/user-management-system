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
import { PagedResponse, User } from '../../../core/models/api.models';
import { ToastService } from '../../../core/services/toast.service';
import { UserService } from '../../../core/services/user.service';
import { extractErrorMessage } from '../../../core/utils/error.util';
import { getInitials } from '../../../core/utils/form.util';
import { ConfirmDialogComponent } from '../../../shared/confirm-dialog/confirm-dialog.component';
import { UserDialogComponent } from '../user-dialog/user-dialog.component';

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
  templateUrl: './users.component.html',
  styleUrl: './users.component.scss'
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
    return getInitials(name);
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
