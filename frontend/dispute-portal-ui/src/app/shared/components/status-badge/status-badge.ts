import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-status-badge',
  template: '<span class="status-badge" [class]="statusClass()">{{ label() }}</span>',
  styleUrl: './status-badge.css',
})
export class StatusBadgeComponent {
  readonly status = input.required<string>();
  readonly label = input('');
  protected readonly statusClass = computed(() => this.status().toLowerCase().replaceAll('_', '-'));
}
