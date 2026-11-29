import { Component, computed, input } from '@angular/core';
import { TimelinePoint } from '../core/models';

/** Dependency-free SVG chart: bars = requests published per day, line = requests fulfilled per day. */
@Component({
  selector: 'app-timeline-chart', standalone: true,
  template: `
    @if (g(); as c) {
      <figure class="chart">
        <svg [attr.viewBox]="'0 0 ' + c.W + ' ' + c.H" role="img" [attr.aria-label]="'Blood requests per day, ' + c.total + ' published in total'">
          @for (t of c.ticks; track t.v) {
            <g>
              <line [attr.x1]="c.L" [attr.x2]="c.W - c.R" [attr.y1]="t.y" [attr.y2]="t.y" class="grid" />
              <text [attr.x]="c.L - 6" [attr.y]="t.y + 4" text-anchor="end" class="axis">{{ t.v }}</text>
            </g>
          }
          @for (b of c.bars; track b.date) {
            <g>
              <rect [attr.x]="b.x" [attr.width]="b.w" [attr.y]="b.y" [attr.height]="b.h" rx="2" class="bar-pub"><title>{{ b.title }}</title></rect>
              @if (b.label) { <text [attr.x]="b.cx" [attr.y]="c.H - 8" text-anchor="middle" class="axis">{{ b.label }}</text> }
            </g>
          }
          <path [attr.d]="c.line" class="line-ful" />
          @for (d of c.dots; track d.date) { <circle [attr.cx]="d.cx" [attr.cy]="d.cy" r="3" class="dot-ful" /> }
        </svg>
        <figcaption class="legend">
          <span><i class="sw pub"></i> Published</span>
          <span><i class="sw ful"></i> Fulfilled</span>
          <span class="muted small">{{ c.total }} published in this period</span>
        </figcaption>
      </figure>
    }`,
})
export class TimelineChartComponent {
  points = input<TimelinePoint[]>([]);

  g = computed(() => {
    const points = this.points();
    if (!points?.length) return null;
    const W = 640, H = 220, L = 34, R = 10, T = 14, B = 28;
    const iw = W - L - R, ih = H - T - B;
    const max = Math.max(1, ...points.map((p) => Math.max(p.published, p.fulfilled)));
    const step = iw / points.length;
    const x = (i: number) => L + step * i + step / 2;
    const y = (v: number) => T + ih - (v / max) * ih;
    const label = (d: string) => new Date(d + 'T00:00:00').toLocaleDateString('en-GB', { day: '2-digit', month: 'short' });
    const every = Math.ceil(points.length / 6);
    return {
      W, H, L, R,
      total: points.reduce((s, p) => s + p.published, 0),
      ticks: [0, Math.ceil(max / 2), max].filter((v, i, a) => a.indexOf(v) === i).map((v) => ({ v, y: y(v) })),
      bars: points.map((p, i) => ({
        date: p.date, cx: x(i), x: x(i) - Math.max(1.5, step * 0.32), w: Math.max(3, step * 0.64),
        y: y(p.published), h: ih - (y(p.published) - T),
        title: `${label(p.date)}: ${p.published} published, ${p.fulfilled} fulfilled, ${p.cancelled} cancelled`,
        label: i % every === 0 ? label(p.date) : '',
      })),
      line: points.map((p, i) => `${i ? 'L' : 'M'}${x(i).toFixed(1)},${y(p.fulfilled).toFixed(1)}`).join(' '),
      dots: points.map((p, i) => ({ date: p.date, cx: x(i), cy: y(p.fulfilled), n: p.fulfilled })).filter((d) => d.n > 0),
    };
  });
}
