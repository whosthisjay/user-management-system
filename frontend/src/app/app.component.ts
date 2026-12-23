import { CommonModule } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/services/auth.service';
import { ToastService } from './core/services/toast.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatDividerModule
  ],
  template: `
    @if (authService.isAuthenticated()) {
      <header class="topbar">
        <div class="topbar-inner">
          <div class="left-group">
            <a routerLink="/users" class="brand">
              <span class="brand-dot"></span>
              <span>UserHub</span>
            </a>

            <nav class="nav-pills" aria-label="Primary navigation">
              <a routerLink="/users" routerLinkActive="active" mat-button>Users</a>
              <a routerLink="/countries" routerLinkActive="active" mat-button>Countries</a>
              <a routerLink="/states" routerLinkActive="active" mat-button>States</a>
            </nav>
          </div>

          <div class="right-group">
            @if (authService.currentUser(); as user) {
              <button mat-button [matMenuTriggerFor]="accountMenu" class="account-trigger">
                <span class="avatar">{{ initials() }}</span>
                <span class="account-name">{{ user.name }}</span>
                <mat-icon>expand_more</mat-icon>
              </button>

              <mat-menu #accountMenu="matMenu" xPosition="before">
                <div class="menu-header" (click)="$event.stopPropagation()">
                  <div class="menu-name">{{ user.name }}</div>
                  <div class="menu-email">{{ user.email }}</div>
                </div>
                <mat-divider />
                <button mat-menu-item (click)="logout()">
                  <mat-icon>logout</mat-icon>
                  <span>Sign out</span>
                </button>
              </mat-menu>
            } @else {
              <button mat-stroked-button (click)="logout()">Sign out</button>
            }
          </div>
        </div>
      </header>

      <main class="page-container">
        <router-outlet />
      </main>
    } @else {
      <main>
        <router-outlet />
      </main>
    }
  `,
  styles: [`
    .topbar {
      position: sticky;
      top: 0;
      z-index: 30;
      background: #ffffff;
      border-bottom: 1px solid #e1e6e2;
    }
    .topbar-inner {
      max-width: 1120px;
      margin: 0 auto;
      height: 60px;
      padding: 0 24px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
    }
    .left-group {
      display: flex;
      align-items: center;
      gap: 24px;
      flex-wrap: wrap;
    }
    .brand {
      display: inline-flex;
      align-items: center;
      gap: 9px;
      font-weight: 600;
      font-size: 15.5px;
      letter-spacing: -0.02em;
      color: #1f2723;
    }
    .brand-dot {
      width: 18px;
      height: 18px;
      border-radius: 50%;
      background: #4e8d6f;
    }
    .nav-pills {
      display: flex;
      align-items: center;
      gap: 4px;
    }
    .nav-pills a {
      color: #6b7570;
      font-weight: 500;
      border-radius: 999px;
      height: 34px;
      padding: 0 14px;
    }
    .nav-pills a.active {
      background: #e3f2ea;
      color: #1f4d37;
      font-weight: 600;
    }
    .account-trigger {
      border-radius: 999px;
      padding: 4px 10px 4px 6px;
      height: 38px;
      border: 1px solid #e1e6e2;
      background: #f7f9f7;
    }
    .avatar {
      width: 26px;
      height: 26px;
      border-radius: 50%;
      background: #4e8d6f;
      color: #ffffff;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: 11px;
      font-weight: 600;
      margin-right: 8px;
    }
    .account-name {
      font-size: 13px;
      font-weight: 500;
      color: #1f2723;
    }
    .menu-header {
      padding: 10px 16px;
    }
    .menu-name {
      font-weight: 600;
      font-size: 13.5px;
      color: #1f2723;
    }
    .menu-email {
      font-size: 12px;
      color: #6b7570;
    }
    .page-container {
      max-width: 1120px;
      margin: 0 auto;
      padding: 32px 24px 64px;
    }
    @media (max-width: 640px) {
      .topbar-inner {
        padding: 8px 16px;
        height: auto;
      }
      .account-name {
        display: none;
      }
      .page-container {
        padding: 20px 16px 48px;
      }
    }
  `]
})
export class AppComponent {
  readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);

  readonly initials = computed(() => {
    const name = this.authService.currentUser()?.name?.trim() || 'U';
    return name
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() ?? '')
      .join('');
  });

  logout(): void {
    this.authService.logout().subscribe(() => {
      this.toastService.show('Signed out successfully', 'info');
    });
  }
}
