import { Routes } from '@angular/router';
import { Libros } from './libros/libros';
import { Prestamos } from './prestamos/prestamos';

export const routes: Routes = [
  { path: '', redirectTo: 'libros', pathMatch: 'full' },
  { path: 'libros', component: Libros, title: 'BiblioTech · Catálogo de libros' },
  { path: 'prestamos', component: Prestamos, title: 'BiblioTech · Préstamos' },
  { path: '**', redirectTo: 'libros' },
];
