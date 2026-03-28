import { WeatherData, WeatherCondition, HourlyForecast, DailyForecast } from '@/types/weather';

const OPENWEATHER_API_KEY = '0c1550a631b0bd2b12b1277a9f89f789';
const BASE_URL = 'https://api.openweathermap.org/data/2.5';

interface OpenWeatherResponse {
  coord: { lat: number; lon: number };
  weather: Array<{ main: string; description: string; icon: string }>;
  main: { temp: number; feels_like: number; humidity: number };
  wind: { speed: number };
  name: string;
  sys: { country: string };
}

interface ForecastResponse {
  list: Array<{
    dt: number;
    main: { temp: number; temp_max: number; temp_min: number };
    weather: Array<{ main: string; description: string; icon: string }>;
  }>;
}

export async function fetchWeatherByLocation(
  lat: number,
  lon: number
): Promise<WeatherData> {
  console.log('[WeatherAPI] Fetching weather for coordinates:', { lat, lon });

  try {
    const currentURL = `${BASE_URL}/weather?lat=${lat}&lon=${lon}&units=metric&appid=${OPENWEATHER_API_KEY}`;
    const forecastURL = `${BASE_URL}/forecast?lat=${lat}&lon=${lon}&units=metric&appid=${OPENWEATHER_API_KEY}`;
    console.log('[WeatherAPI] Current URL:', currentURL.replace(OPENWEATHER_API_KEY, 'API_KEY_HIDDEN'));
    console.log('[WeatherAPI] Forecast URL:', forecastURL.replace(OPENWEATHER_API_KEY, 'API_KEY_HIDDEN'));

    const [currentResponse, forecastResponse] = await Promise.all([
      fetch(currentURL),
      fetch(forecastURL),
    ]);

    if (!currentResponse.ok || !forecastResponse.ok) {
      const currentError = !currentResponse.ok ? await currentResponse.text() : null;
      const forecastError = !forecastResponse.ok ? await forecastResponse.text() : null;
      console.error('[WeatherAPI] API request failed:', {
        currentStatus: currentResponse.status,
        forecastStatus: forecastResponse.status,
        currentError,
        forecastError,
      });
      
      if (currentResponse.status === 401 || forecastResponse.status === 401) {
        throw new Error(
          'Invalid API key. OpenWeather API keys can take up to 2 hours to activate after registration. Please wait and try again, or verify your API key at https://home.openweathermap.org/api_keys'
        );
      }
      
      throw new Error(`Failed to fetch weather data: ${currentError || forecastError}`);
    }

    const currentData: OpenWeatherResponse = await currentResponse.json();
    const forecastData: ForecastResponse = await forecastResponse.json();

    console.log('[WeatherAPI] Weather data fetched successfully');

    const hourly: HourlyForecast[] = forecastData.list.slice(0, 24).map((item) => ({
      time: new Date(item.dt * 1000).toLocaleTimeString('en-US', {
        hour: 'numeric',
        hour12: true,
      }),
      temp: Math.round(item.main.temp),
      condition: item.weather[0].main as WeatherCondition,
      icon: item.weather[0].icon,
    }));

    const dailyMap = new Map<string, typeof forecastData.list[0]>();
    forecastData.list.forEach((item) => {
      const date = new Date(item.dt * 1000).toDateString();
      if (!dailyMap.has(date)) {
        dailyMap.set(date, item);
      }
    });

    const daily: DailyForecast[] = Array.from(dailyMap.values())
      .slice(0, 7)
      .map((item) => ({
        date: new Date(item.dt * 1000).toLocaleDateString('en-US', {
          weekday: 'short',
          month: 'short',
          day: 'numeric',
        }),
        tempMax: Math.round(item.main.temp_max),
        tempMin: Math.round(item.main.temp_min),
        condition: item.weather[0].main as WeatherCondition,
        icon: item.weather[0].icon,
        description: item.weather[0].description,
      }));

    return {
      location: {
        name: currentData.name,
        country: currentData.sys.country,
        lat: currentData.coord.lat,
        lon: currentData.coord.lon,
      },
      current: {
        temp: Math.round(currentData.main.temp),
        feelsLike: Math.round(currentData.main.feels_like),
        humidity: currentData.main.humidity,
        windSpeed: Math.round(currentData.wind.speed * 3.6),
        condition: currentData.weather[0].main as WeatherCondition,
        description: currentData.weather[0].description,
        icon: currentData.weather[0].icon,
      },
      hourly,
      daily,
    };
  } catch (error) {
    console.error('[WeatherAPI] Error fetching weather:', error);
    throw error;
  }
}

export async function fetchWeatherByCity(city: string): Promise<WeatherData> {
  console.log('[WeatherAPI] Fetching weather for city:', city);

  try {
    const geocodeResponse = await fetch(
      `https://api.openweathermap.org/geo/1.0/direct?q=${encodeURIComponent(
        city
      )}&limit=1&appid=${OPENWEATHER_API_KEY}`
    );

    if (!geocodeResponse.ok) {
      if (geocodeResponse.status === 401) {
        throw new Error(
          'Invalid API key. OpenWeather API keys can take up to 2 hours to activate after registration. Please wait and try again, or verify your API key at https://home.openweathermap.org/api_keys'
        );
      }
      throw new Error('Failed to geocode city');
    }

    const geocodeData = await geocodeResponse.json();
    if (!geocodeData || geocodeData.length === 0) {
      throw new Error('City not found');
    }

    const { lat, lon } = geocodeData[0];
    return fetchWeatherByLocation(lat, lon);
  } catch (error) {
    console.error('[WeatherAPI] Error fetching weather by city:', error);
    throw error;
  }
}
