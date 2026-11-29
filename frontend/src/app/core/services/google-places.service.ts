import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root',
})
export class GooglePlacesService {
  private readonly http = inject(HttpClient);

  private readonly apiUrl = 'http://localhost:8081/api/v1/cafes';

  findNearbyCafes(
    latitude: number,
    longitude: number,
    radius: number = 5000
  ): Observable<any> {
    return this.http.get(`${this.apiUrl}/nearby`, {
      params: {
        latitude: latitude.toString(),
        longitude: longitude.toString(),
        radius: radius.toString(),
      },
    });
  }
}