import AsyncStorage from '@react-native-async-storage/async-storage';
import createContextHook from '@nkzw/create-context-hook';
import { useCallback, useEffect, useMemo, useState } from 'react';

export interface FavoriteLocation {
  name: string;
  country: string;
  lat: number;
  lon: number;
}

const FAVORITES_STORAGE_KEY = '@weather_app_favorites';

export const [FavoritesProvider, useFavorites] = createContextHook(() => {
  const [favorites, setFavorites] = useState<FavoriteLocation[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  useEffect(() => {
    loadFavorites();
  }, []);

  async function loadFavorites() {
    try {
      console.log('[Favorites] Loading favorites from storage');
      const stored = await AsyncStorage.getItem(FAVORITES_STORAGE_KEY);
      if (stored) {
        const parsed = JSON.parse(stored);
        setFavorites(parsed);
        console.log('[Favorites] Loaded', parsed.length, 'favorites');
      }
    } catch (error) {
      console.error('[Favorites] Error loading favorites:', error);
    } finally {
      setIsLoading(false);
    }
  }

  async function saveFavorites(newFavorites: FavoriteLocation[]) {
    try {
      console.log('[Favorites] Saving', newFavorites.length, 'favorites');
      await AsyncStorage.setItem(FAVORITES_STORAGE_KEY, JSON.stringify(newFavorites));
    } catch (error) {
      console.error('[Favorites] Error saving favorites:', error);
    }
  }

  const addFavorite = useCallback((location: FavoriteLocation) => {
    const exists = favorites.some(
      (fav) => fav.lat === location.lat && fav.lon === location.lon
    );

    if (exists) {
      console.log('[Favorites] Location already in favorites');
      return false;
    }

    const updated = [...favorites, location];
    setFavorites(updated);
    saveFavorites(updated);
    console.log('[Favorites] Added favorite:', location.name);
    return true;
  }, [favorites]);

  const removeFavorite = useCallback((lat: number, lon: number) => {
    const updated = favorites.filter((fav) => !(fav.lat === lat && fav.lon === lon));
    setFavorites(updated);
    saveFavorites(updated);
    console.log('[Favorites] Removed favorite');
  }, [favorites]);

  const isFavorite = useCallback((lat: number, lon: number): boolean => {
    return favorites.some((fav) => fav.lat === lat && fav.lon === lon);
  }, [favorites]);

  return useMemo(
    () => ({
      favorites,
      isLoading,
      addFavorite,
      removeFavorite,
      isFavorite,
    }),
    [favorites, isLoading, addFavorite, removeFavorite, isFavorite]
  );
});
