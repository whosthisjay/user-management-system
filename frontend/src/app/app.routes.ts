import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'users'
  },
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/login/login.component').then((m) => m.LoginComponent)
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/register/register.component').then((m) => m.RegisterComponent)
  },
  {
    path: 'users',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/users/users/users.component').then((m) => m.UsersComponent)
  },
  {
    path: 'countries',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/masters/countries/countries.component').then((m) => m.CountriesComponent)
  },
  {
    path: 'states',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/masters/states/states.component').then((m) => m.StatesComponent)
  },
  {
    path: '**',
    redirectTo: 'users'
  }
];
