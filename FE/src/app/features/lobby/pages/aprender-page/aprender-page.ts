import { Component, ChangeDetectionStrategy, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';

interface MechanicStep {
  title: string;
  description: string;
  badge: string;
  details: string[];
}

@Component({
  selector: 'app-aprender-page',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './aprender-page.html',
  styleUrls: ['./aprender-page.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AprenderPage {
  readonly activeTab = signal<'basic' | 'mechanics' | 'features' | 'tips'>('basic');

  readonly mechanics = signal<MechanicStep[]>([
    {
      title: 'Fase de Preparación',
      badge: 'Fase 1',
      description: 'El inicio de la partida. Ambos jugadores roban 7 cartas y colocan un Pokémon básico en la posición activa.',
      details: [
        'Se decide quién empieza (el primer jugador no puede atacar ni jugar cartas de Partidario).',
        'Si no tenés un Pokémon Básico en tu mano inicial, debés declarar "Mulligan", barajar y robar 7 cartas nuevas.',
        'Podés colocar hasta 5 Pokémon Básicos adicionales en tu Banca para prepararlos.'
      ]
    },
    {
      title: 'Estructura de Turno',
      badge: 'Fase 2',
      description: 'Durante tu turno podés realizar múltiples acciones estratégicas antes de atacar.',
      details: [
        'Robar una carta al inicio del turno de forma obligatoria.',
        'Unir UNA carta de Energía de tu mano a uno de tus Pokémon en juego.',
        'Jugar cualquier cantidad de cartas de Entrenador (Objeto) y solo una carta de Partidario.',
        'Retirar a tu Pokémon Activo pagando su costo de retirada en energías y cambiarlo por uno de la Banca.'
      ]
    },
    {
      title: 'Declarar el Ataque',
      badge: 'Fase 3',
      description: 'El ataque finaliza tu turno de forma automática. Calculá bien el daño antes de hacerlo.',
      details: [
        'Asegurate de que tu Pokémon Activo tenga las energías necesarias unidas para pagar el costo del ataque.',
        'Se aplican la Debilidad (daño multiplicado) y Resistencia (daño restado) del Pokémon Defensor.',
        'Si el Pokémon defensor recibe un daño igual o mayor a sus PS, queda Fuera de Combate.'
      ]
    }
  ]);

  readonly tips = signal([
    {
      title: 'La regla del primer turno',
      text: 'Quien empieza la partida tiene prohibido atacar y jugar cartas de Partidario. ¡Tenelo muy en cuenta al planificar tu primer movimiento!'
    },
    {
      title: 'Conservá tus energías',
      text: 'Unir energías es la acción más valiosa. No las malgastes en Pokémon que no vayas a usar en el corto plazo. Distribuilas sabiamente.'
    },
    {
      title: 'Aprovechá a los Pokémon EX',
      text: 'Los Pokémon EX tienen mucha más vida y ataques devastadores, pero cuidado: si quedan Fuera de Combate, ¡tu rival robará 2 cartas de Premio!'
    },
    {
      title: 'Limpieza de estados',
      text: 'Retirar a tu Pokémon Activo a la Banca elimina por completo condiciones especiales como Confusión, Envenenamiento o Quemaduras.'
    }
  ]);

  selectTab(tab: 'basic' | 'mechanics' | 'features' | 'tips'): void {
    this.activeTab.set(tab);
  }
}
