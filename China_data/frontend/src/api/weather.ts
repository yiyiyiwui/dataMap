import http from './request';

export interface WeatherDTO {
  adcode: string;
  city: string;
  lng: number;
  lat: number;
  temp: number;
  feelsLike?: number;
  weather: string;
  icon: string;
  humidity?: number;
  windDir?: string;
  windSpeed?: number;
  updatedAt: number;
  source: string;
}

export async function fetchWeather(adcode: string): Promise<WeatherDTO> {
  return await http.get('/api/weather', { params: { adcode }, silent: true } as any);
}

export async function fetchWeatherOverview(): Promise<WeatherDTO[]> {
  return await http.get('/api/weather/overview', { silent: true } as any);
}
