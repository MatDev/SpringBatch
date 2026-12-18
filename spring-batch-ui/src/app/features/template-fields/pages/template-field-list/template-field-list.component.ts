import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule } from '@angular/router';

import { MaterialModule } from '../../../../shared/material/material.module';
import { Template } from '../../../../core/models/template.model';
import { TemplateField } from '../../../../core/models/template-field.model';
import { TemplateService } from '../../../../core/services/template.service';
import { TemplateFieldService } from '../../../../core/services/template-field.service';

@Component({
  selector: 'app-template-field-list',
  standalone: true,
  imports: [
    FormsModule,
    RouterModule,
    MaterialModule
  ],
  templateUrl: './template-field-list.component.html',
  styleUrl: './template-field-list.component.scss'
})
export class TemplateFieldListComponent implements OnInit {

  private readonly route = inject(ActivatedRoute);

  private readonly templateService = inject(TemplateService);

  private readonly templateFieldService = inject(TemplateFieldService);

  templates: Template[] = [];

  fields: TemplateField[] = [];

  selectedTemplateId: number | null = null;

  loading = false;

  errorMessage = '';

  selectedField: TemplateField | null = null;

  readonly transformerNames = [
    'trim', 'uppercase', 'lowercase', 'removeLeadingZeros',
    'toInteger', 'toLong', 'parseDate', 'formatDate',
    'replace', 'regexReplace', 'formatRut', 'base64encode'
  ];

  transformerName = 'trim';

  parametersJson = '';

  displayedColumns: string[] = [
    'name',
    'fieldType',
    'position',
    'required',
    'actions'
  ];

  ngOnInit(): void {

    this.loadTemplates();

  }

  onTemplateChange(event: Event): void {

    const templateId = this.parseTemplateId(
      (event.target as HTMLSelectElement).value
    );

    if (templateId === null) {
      this.selectedTemplateId = null;
      this.fields = [];
      return;
    }

    this.selectedTemplateId = templateId;
    this.loadFields(templateId);

  }

  deleteField(fieldId: number): void {

    if (this.selectedTemplateId === null) {
      this.errorMessage =
        'Debes seleccionar un template para eliminar campos.';
      return;
    }

    this.templateFieldService
      .delete(this.selectedTemplateId, fieldId)
      .subscribe({
        next: () => {
          const templateId = this.selectedTemplateId;

          if (templateId === null) {
            this.errorMessage =
              'Debes seleccionar un template para recargar.';
            return;
          }

          this.loadFields(templateId);
        },
        error: (error) => {
          console.error(
            'Error deleting template field',
            error
          );
          this.errorMessage =
            'No fue posible eliminar el campo.';
        }
      });

  }

  selectFieldForTransformations(field: TemplateField): void {
    this.selectedField = this.selectedField?.id === field.id ? null : field;
    this.transformerName = 'trim';
    this.parametersJson = '';
    this.errorMessage = '';
  }

  addTransformation(): void {
    if (this.selectedTemplateId === null || this.selectedField === null) return;

    let parameters: Record<string, string> | undefined;
    try {
      if (this.parametersJson.trim()) {
        const parsed: unknown = JSON.parse(this.parametersJson);
        if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) {
          this.errorMessage = 'Los parámetros deben ser un objeto JSON.';
          return;
        }
        parameters = Object.fromEntries(
          Object.entries(parsed).map(([key, value]) => [key, String(value)])
        );
      }
    } catch (error) {
      this.errorMessage = error instanceof Error
        ? error.message
        : 'JSON de parámetros inválido.';
      return;
    }

    this.templateFieldService.addTransformation(
      this.selectedTemplateId,
      this.selectedField.id,
      { transformerName: this.transformerName, parameters }
    ).subscribe({
      next: () => this.loadFields(this.selectedTemplateId!),
      error: () => this.errorMessage = 'No fue posible agregar la transformación.'
    });
  }

  removeTransformation(fieldId: number, transformationId: number): void {
    if (this.selectedTemplateId === null) return;
    this.templateFieldService.removeTransformation(
      this.selectedTemplateId, fieldId, transformationId
    ).subscribe({
      next: () => this.loadFields(this.selectedTemplateId!),
      error: () => this.errorMessage = 'No fue posible eliminar la transformación.'
    });
  }

  moveTransformation(field: TemplateField, index: number, offset: -1 | 1): void {
    if (this.selectedTemplateId === null) return;
    const transformations = [...(field.transformations ?? [])];
    const targetIndex = index + offset;
    if (targetIndex < 0 || targetIndex >= transformations.length) return;
    [transformations[index], transformations[targetIndex]] =
      [transformations[targetIndex], transformations[index]];
    this.templateFieldService.reorderTransformations(
      this.selectedTemplateId,
      field.id,
      transformations.map(item => item.id)
    ).subscribe({
      next: () => this.loadFields(this.selectedTemplateId!),
      error: () => this.errorMessage = 'No fue posible reordenar las transformaciones.'
    });
  }

  private loadTemplates(): void {

    this.loading = true;
    this.errorMessage = '';

    this.templateService
      .getAll()
      .subscribe({
        next: (templates) => {
          this.templates = templates;
          this.loading = false;

          if (templates.length === 0) {
            this.fields = [];
            return;
          }

          const queryTemplateId = this.parseTemplateId(
            this.route.snapshot.queryParamMap.get('templateId')
          );

          const selectedTemplate =
            templates.find(
              template => template.id === queryTemplateId
            ) ?? templates[0];

          this.selectedTemplateId = selectedTemplate.id;
          this.loadFields(selectedTemplate.id);
        },
        error: (error) => {
          console.error(
            'Error loading templates',
            error
          );
          this.errorMessage =
            'No fue posible cargar los templates.';
          this.loading = false;
        }
      });

  }

  private loadFields(templateId: number): void {

    this.loading = true;
    this.errorMessage = '';

    this.templateFieldService
      .getAll(templateId)
      .subscribe({
        next: (fields) => {
          this.fields = fields;
          if (this.selectedField) {
            this.selectedField = fields.find(
              field => field.id === this.selectedField?.id
            ) ?? null;
          }
          this.loading = false;
        },
        error: (error) => {
          console.error(
            'Error loading template fields',
            error
          );
          this.errorMessage =
            'No fue posible cargar los fields.';
          this.loading = false;
        }
      });

  }

  private parseTemplateId(
    value: string | null
  ): number | null {

    if (!value) {
      return null;
    }

    const parsed = Number(value);

    if (!Number.isInteger(parsed) || parsed <= 0) {
      return null;
    }

    return parsed;

  }

}
