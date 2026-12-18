import { Component } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { CommonModule } from '@angular/common';

interface MenuItem {
  id: number;
  name: string;
  price: number;
}

interface OrderRecord {
  orderId: string;
  items: MenuItem[];
  totalAmount: number;
  createdAt: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule],
  template: `
    <main>
      <header>
        <h1>Campus Eats</h1>
        <p>Online Food Ordering System — Demo Menu</p>
      </header>
      <p class="status" *ngIf="message">{{ message }}</p>
      <section>
        <article *ngFor="let item of menu">
          <h2>{{ item.name }}</h2>
          <strong>₹{{ item.price }}</strong>
          <button type="button" (click)="order(item)" [disabled]="submitting">
            {{ submitting ? 'Submitting...' : 'Place demo order' }}
          </button>
        </article>
      </section>
      <div class="orders" *ngIf="orders.length > 0">
        <h2>Recent Orders</h2>
        <ul>
          <li *ngFor="let ord of orders">
            <strong>{{ ord.orderId }}</strong> —
            {{ formatItems(ord.items) }} (₹{{ ord.totalAmount }})
          </li>
        </ul>
      </div>
    </main>
  `,
})
class AppComponent {
  menu: MenuItem[] = [];
  orders: OrderRecord[] = [];
  message = '';
  submitting = false;

  constructor(private http: HttpClient) {
    this.loadMenu();
    this.loadOrders();
  }

  loadMenu() {
    this.http.get<MenuItem[]>('/api/menu').subscribe({
      next: (data) => (this.menu = data),
      error: () => (this.message = 'Backend unavailable'),
    });
  }

  loadOrders() {
    this.http.get<OrderRecord[]>('/api/orders').subscribe({
      next: (data) => (this.orders = data),
      error: () => {},
    });
  }

  order(item: MenuItem) {
    this.submitting = true;
    this.http.post<any>('/api/orders', { items: [item] }).subscribe({
      next: (data) => {
        this.message = data.message + ' — ' + data.orderId;
        this.submitting = false;
        this.loadOrders();
      },
      error: () => {
        this.message = 'Could not place order';
        this.submitting = false;
      },
    });
  }

  formatItems(items: MenuItem[]): string {
    return (items || []).map((i) => i.name).join(', ');
  }
}

bootstrapApplication(AppComponent, { providers: [provideHttpClient()] }).catch(console.error);
