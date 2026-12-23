import { Component, inject } from '@angular/core';
import { JsonPipe } from '@angular/common';
import { PortalStore } from '../../../core/store/portal.store';
@Component({ selector: 'app-submission-list', imports: [JsonPipe], templateUrl: './submission-list.component.html' })
export class SubmissionListComponent { readonly store = inject(PortalStore); }
