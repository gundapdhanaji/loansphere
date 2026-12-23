import { Component, Input } from '@angular/core';
@Component({selector:'app-report-view',imports:[],template:`
@if (isArray(value)) { @if (items(value).length) {
  <div class="scroll"><table><thead><tr>@for (key of keys(items(value)[0]); track key) {<th>{{ label(key) }}</th>}</tr></thead><tbody>
    @for (item of items(value); track $index) {<tr>@for(key of keys(items(value)[0]);track key) {<td>@if(isObject(field(item,key)) || isArray(field(item,key))) {<details><summary>Details</summary><app-report-view [value]="field(item,key)"/></details>} @else { {{ display(field(item,key)) }} }</td>}</tr>}
  </tbody></table></div>
} @else {<p>No records.</p>} } @else if(isObject(value)) {
  <dl class="fields">@for(key of keys(value);track key) { @if(!isObject(field(value,key)) && !isArray(field(value,key))) { <div><dt>{{label(key)}}</dt><dd>{{display(field(value,key))}}</dd></div> } }</dl>
  @for(key of keys(value);track key) { @if(isObject(field(value,key)) || isArray(field(value,key))) {<h3>{{label(key)}}</h3><app-report-view [value]="field(value,key)"/>} }
} @else { {{display(value)}} }
`})
export class ReportViewComponent {
  @Input() value: unknown;
  isArray(v:unknown):boolean{return Array.isArray(v);}
  isObject(v:unknown):boolean{return v!==null && typeof v==='object' && !Array.isArray(v);}
  items(v:unknown):unknown[]{return Array.isArray(v)?v:[];}
  keys(v:unknown):string[]{return this.isObject(v)?Object.keys(v as object):[];}
  field(v:unknown,k:string):unknown{return this.isObject(v)?(v as Record<string,unknown>)[k]:null;}
  display(v:unknown):string{return v==null?'—':String(v);}
  label(k:string):string{return k.replace(/([a-z])([A-Z])/g,'$1 $2').replace(/^./,s=>s.toUpperCase());}
}
