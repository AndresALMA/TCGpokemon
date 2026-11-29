import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { PetViewerComponent } from '../../../../shared/components/pet-viewer/pet-viewer';
import { AvatarViewerComponent } from '../../../../shared/components/avatar-viewer/avatar-viewer';
import { isAnimatedPetPath } from '../../../../shared/models/pet.model';

/**
 * Pantalla "VS" mostrada durante el countdown de waiting-room-page (Fase 1C,
 * docs/MASCOTAS_3D_PLAN.md). Presentacional: todo entra por @Input.
 */
@Component({
  selector: 'app-match-found',
  standalone: true,
  imports: [PetViewerComponent, AvatarViewerComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './match-found.html',
  styleUrl: './match-found.css',
})
export class MatchFoundComponent {
  readonly myName = input.required<string>();
  readonly myAvatar = input<string | null>(null);
  readonly myPetPath = input<string | null>(null);
  readonly opponentName = input.required<string>();
  readonly opponentAvatar = input<string | null>(null);
  readonly opponentPetPath = input<string | null>(null);
  readonly countdown = input<number | null>(null);

  readonly isAnimatedPetPath = isAnimatedPetPath;
}
