import { Component, input } from '@angular/core';
import { Driver } from './drivers';

@Component({
  selector: 'app-driver-list',
  templateUrl: './driver-list.html',
  styleUrl: './driver-list.css',
})
export class DriverList {
  readonly drivers = input.required<Driver[]>();
}
