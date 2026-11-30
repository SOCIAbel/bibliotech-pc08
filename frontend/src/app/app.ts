import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { InicioSesion } from './sesion/inicio-sesion';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, InicioSesion],
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {}
