import { Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';

import { COFFEE_SHOPS } from '../../core/data/coffee-shops.data';
import { CoffeeShopService } from '../../core/services/coffee-shop.service';
import { QuestionnaireService } from '../../core/services/questionnaire.service';
import { GooglePlacesService } from '../../core/services/google-places.service';

import { BrandComponent } from '../../shared/brand/brand.component';
import { IconComponent } from '../../shared/icon/icon.component';
import { ThemeToggleComponent } from '../../shared/theme-toggle/theme-toggle.component';

@Component({
  selector: 'app-welcome',
  imports: [BrandComponent, IconComponent, ThemeToggleComponent],
  templateUrl: './welcome.component.html',
  styleUrl: './welcome.component.css',
})
export class WelcomeComponent {
  private readonly router = inject(Router);
  private readonly questionnaire = inject(QuestionnaireService);
  private readonly coffeeShops = inject(CoffeeShopService);
  private readonly googlePlaces = inject(GooglePlacesService);

  readonly hasProgress = computed(() => this.questionnaire.answeredCount() > 0);

  readonly featured = COFFEE_SHOPS[1];
  readonly heroSmallOne = COFFEE_SHOPS[3];
  readonly heroSmallTwo = COFFEE_SHOPS[4];

  start(): void {
    this.getCurrentLocation();

    if (!this.hasProgress()) {
      this.questionnaire.reset();
    }

    void this.router.navigate(['/quiz']);
  }

  freshStart(): void {
    this.questionnaire.reset();
    this.coffeeShops.clear();
    void this.router.navigate(['/quiz']);
  }

  getCurrentLocation(): void {
    if (!navigator.geolocation) {
      console.error('Geolocation is not supported by this browser.');
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        const latitude = position.coords.latitude;
        const longitude = position.coords.longitude;

        console.log('User location:', { latitude, longitude });

        // Call Spring Boot endpoint
        this.googlePlaces.findNearbyCafes(latitude, longitude).subscribe({
          next: (response) => {
            console.log('Nearby cafes response:', response);
          },
          error: (error) => {
            console.error('Error fetching nearby cafes:', error);
          },
        });
      },
      (error) => {
        console.error('Unable to retrieve location:', error.message);
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 0,
      }
    );
  }
}