import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { DisputeHistory } from '../../../core/api.models';

@Component({
  selector: 'app-dispute-timeline',
  imports: [DatePipe],
  templateUrl: './dispute-timeline.html',
  styleUrl: './dispute-timeline.css',
})
export class DisputeTimelineComponent {
  readonly history = input.required<DisputeHistory[]>();
}
