import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { Destination } from '../../../core/models/destination.model';
import { JobExecution } from '../../../core/models/job.model';
import { TemplateField } from '../../../core/models/template-field.model';
import { Template } from '../../../core/models/template.model';
import { DestinationService } from '../../../core/services/destination.service';
import { JobService } from '../../../core/services/job.service';
import { TemplateFieldService } from '../../../core/services/template-field.service';
import { TemplateService } from '../../../core/services/template.service';
import { DashboardComponent } from './dashboard.component';

describe('DashboardComponent', () => {
  let templateService: jasmine.SpyObj<TemplateService>;
  let templateFieldService: jasmine.SpyObj<TemplateFieldService>;
  let destinationService: jasmine.SpyObj<DestinationService>;
  let jobService: jasmine.SpyObj<JobService>;

  beforeEach(async () => {
    templateService = jasmine.createSpyObj('TemplateService', ['getAll']);
    templateFieldService = jasmine.createSpyObj('TemplateFieldService', ['getAll']);
    destinationService = jasmine.createSpyObj('DestinationService', ['getAll']);
    jobService = jasmine.createSpyObj('JobService', ['getAll']);

    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [
        { provide: TemplateService, useValue: templateService },
        { provide: TemplateFieldService, useValue: templateFieldService },
        { provide: DestinationService, useValue: destinationService },
        { provide: JobService, useValue: jobService }
      ]
    }).compileComponents();
  });

  it('loads aggregate counts from the APIs', () => {
    templateService.getAll.and.returnValue(of([
      { id: 1 } as unknown as Template,
      { id: 2 } as unknown as Template
    ]));
    jobService.getAll.and.returnValue(of(Array.from({ length: 3 }) as JobExecution[]));
    templateFieldService.getAll.and.callFake((templateId: number) =>
      of((templateId === 1 ? [{}, {}] : [{}]) as TemplateField[])
    );
    destinationService.getAll.and.callFake((templateId: number) =>
      of((templateId === 1 ? [{}] : [{}, {}]) as Destination[])
    );

    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance.templateCount).toBe(2);
    expect(fixture.componentInstance.fieldCount).toBe(3);
    expect(fixture.componentInstance.destinationCount).toBe(3);
    expect(fixture.componentInstance.jobCount).toBe(3);
  });

  it('shows zero configuration counts when no templates exist', () => {
    templateService.getAll.and.returnValue(of([]));
    jobService.getAll.and.returnValue(of([]));

    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance.templateCount).toBe(0);
    expect(fixture.componentInstance.fieldCount).toBe(0);
    expect(fixture.componentInstance.destinationCount).toBe(0);
    expect(fixture.componentInstance.jobCount).toBe(0);
    expect(templateFieldService.getAll).not.toHaveBeenCalled();
    expect(destinationService.getAll).not.toHaveBeenCalled();
  });
});
