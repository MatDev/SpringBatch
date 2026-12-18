import { Component, OnInit, inject } from '@angular/core';
import { forkJoin, of } from 'rxjs';
import { map, switchMap } from 'rxjs/operators';

import { MaterialModule } from '../../../shared/material/material.module';
import { DestinationService } from '../../../core/services/destination.service';
import { JobService } from '../../../core/services/job.service';
import { TemplateFieldService } from '../../../core/services/template-field.service';
import { TemplateService } from '../../../core/services/template.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    MaterialModule
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {

  private readonly destinationService = inject(DestinationService);

  private readonly jobService = inject(JobService);

  private readonly templateFieldService = inject(TemplateFieldService);

  private readonly templateService = inject(TemplateService);

  templateCount: number | null = null;

  fieldCount: number | null = null;

  destinationCount: number | null = null;

  jobCount: number | null = null;

  loading = true;

  errorMessage = '';

  ngOnInit(): void {
    forkJoin({
      templates: this.templateService.getAll(),
      jobs: this.jobService.getAll()
    }).pipe(
      switchMap(({ templates, jobs }) => {
        if (templates.length === 0) {
          return of({
            templateCount: 0,
            fieldCount: 0,
            destinationCount: 0,
            jobCount: jobs.length
          });
        }

        return forkJoin(templates.map(template => forkJoin({
          fields: this.templateFieldService.getAll(template.id),
          destinations: this.destinationService.getAll(template.id)
        }))).pipe(
          map(configurations => ({
            templateCount: templates.length,
            fieldCount: configurations.reduce((total, configuration) => total + configuration.fields.length, 0),
            destinationCount: configurations.reduce((total, configuration) => total + configuration.destinations.length, 0),
            jobCount: jobs.length
          }))
        );
      })
    ).subscribe({
      next: counts => {
        this.templateCount = counts.templateCount;
        this.fieldCount = counts.fieldCount;
        this.destinationCount = counts.destinationCount;
        this.jobCount = counts.jobCount;
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'No fue posible cargar las métricas del Dashboard.';
        this.loading = false;
      }
    });
  }

}
