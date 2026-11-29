import { Component, computed, input, output } from '@angular/core';
import { Page } from '../core/models';

/** Prev / Next controls for server-paginated lists ({ page, size, totalElements, totalPages }). */
@Component({
  selector: 'app-pagination', standalone: true,
  template: `
    @if (data(); as d) {
      @if (d.totalElements > 0) {
        <nav class="pager" aria-label="Pagination">
          <span class="muted small">{{ from() }}–{{ to() }} of {{ d.totalElements }}</span>
          <div>
            <button class="btn btn-outline btn-sm" [disabled]="d.page <= 0" (click)="changed.emit(d.page - 1)">← Previous</button>
            <span class="pager-n">Page {{ d.page + 1 }} / {{ Math.max(1, d.totalPages) }}</span>
            <button class="btn btn-outline btn-sm" [disabled]="d.page + 1 >= d.totalPages" (click)="changed.emit(d.page + 1)">Next →</button>
          </div>
        </nav>
      }
    }`,
})
export class PaginationComponent {
  data = input<Page<unknown> | null>(null);
  changed = output<number>();
  Math = Math;
  from = computed(() => { const d = this.data(); return d ? d.page * d.size + 1 : 0; });
  to = computed(() => { const d = this.data(); return d ? Math.min((d.page + 1) * d.size, d.totalElements) : 0; });
}
