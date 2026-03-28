const OPENWEATHER_API_KEY = '0c1550a631b0bd2b12b1277a9f89f789';

export interface PlacePrediction {
  description: string;
  lat: number;
  lon: number;
  mainText: string;
  secondaryText: string;
}

export async function searchPlaces(input: string): Promise<PlacePrediction[]> {
  if (!input || input.trim().length < 2) {
    return [];
  }

  try {
    console.log('[PlacesAPI] Searching for:', input);
    
    const url = `https://api.openweathermap.org/geo/1.0/direct?q=${encodeURIComponent(
      input
    )}&limit=5&appid=${OPENWEATHER_API_KEY}`;

    const response = await fetch(url);
    
    if (!response.ok) {
      console.error('[PlacesAPI] API request failed:', response.status);
      throw new Error('Failed to fetch place suggestions');
    }

    const data = await response.json();

    const predictions: PlacePrediction[] = data.map((location: any) => {
      const mainText = location.name;
      const secondaryParts = [];
      
      if (location.state) {
        secondaryParts.push(location.state);
      }
      if (location.country) {
        secondaryParts.push(location.country);
      }
      
      const secondaryText = secondaryParts.join(', ');
      const description = secondaryText ? `${mainText}, ${secondaryText}` : mainText;

      return {
        description,
        lat: location.lat,
        lon: location.lon,
        mainText,
        secondaryText,
      };
    });

    console.log('[PlacesAPI] Found', predictions.length, 'predictions');
    return predictions;
  } catch (error) {
    console.error('[PlacesAPI] Error searching places:', error);
    throw error;
  }
}
