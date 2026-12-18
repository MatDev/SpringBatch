import { Component, OnInit, inject } from '@angular/core';
import { RouterModule } from '@angular/router';
import { MaterialModule } from '../../../../shared/material/material.module';

import {
  Template
} from '../../../../core/models/template.model';

import {
  TemplateService
} from '../../../../core/services/template.service';

@Component({
  selector: 'app-template-list',
  standalone: true,
  imports: [
    RouterModule,
    MaterialModule
  ],
  templateUrl: './template-list.component.html',
  styleUrl: './template-list.component.scss'
})
export class TemplateListComponent implements OnInit {

  private readonly templateService = inject(TemplateService);

  templates: Template[] = [];

  loading = false;

  errorMessage = '';

  displayedColumns: string[] = [
    'name',
    'fileType',
    'encoding',
    'active',
    'actions'
  ];

  ngOnInit(): void {

    this.loading = true;

    this.templateService.getAll().subscribe({
      next: (data: Template[]) => {
        this.templates = data;
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Error al cargar los templates';
        this.loading = false;
      }
    });

  }

}
