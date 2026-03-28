import { useQuery } from '@tanstack/react-query';
import { LinearGradient } from 'expo-linear-gradient';
import * as Location from 'expo-location';
import { Stack } from 'expo-router';
import {
  Cloud,
  CloudRain,
  Droplets,
  Heart,
  List,
  MapPin,
  Search,
  Sun,
  Wind,
  X,
} from 'lucide-react-native';
import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Animated,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { nightGradients, weatherGradients } from '@/constants/weatherGradients';
import { FavoriteLocation, useFavorites } from '@/contexts/FavoritesContext';
import { fetchWeatherByLocation } from '@/services/weatherApi';
import { PlacePrediction, searchPlaces } from '@/services/placesApi';
import { WeatherCondition } from '@/types/weather';

export default function WeatherScreen() {
  const { favorites, addFavorite, removeFavorite, isFavorite } = useFavorites();
  const [location, setLocation] = useState<{ lat: number; lon: number } | null>(null);
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [isSearching, setIsSearching] = useState<boolean>(false);
  const [showFavorites, setShowFavorites] = useState<boolean>(false);
  const [predictions, setPredictions] = useState<PlacePrediction[]>([]);
  const [isLoadingPredictions, setIsLoadingPredictions] = useState<boolean>(false);
  const fadeAnim = useState(new Animated.Value(0))[0];
  const slideAnim = useState(new Animated.Value(50))[0];

  useEffect(() => {
    requestLocationPermission();
  }, []);

  async function requestLocationPermission() {
    try {
      console.log('[Weather] Requesting location permission');
      const { status } = await Location.requestForegroundPermissionsAsync();

      if (status !== 'granted') {
        console.log('[Weather] Permission denied, using default location');
        setLocation({ lat: 40.7128, lon: -74.006 });
        return;
      }

      console.log('[Weather] Getting current location');
      const currentLocation = await Location.getCurrentPositionAsync({});
      setLocation({
        lat: currentLocation.coords.latitude,
        lon: currentLocation.coords.longitude,
      });
      console.log('[Weather] Location set:', currentLocation.coords);
    } catch (error) {
      console.error('[Weather] Error getting location:', error);
      setLocation({ lat: 40.7128, lon: -74.006 });
    }
  }

  const weatherQuery = useQuery({
    queryKey: ['weather', location?.lat, location?.lon],
    queryFn: () => fetchWeatherByLocation(location!.lat, location!.lon),
    enabled: !!location,
  });

  useEffect(() => {
    if (!searchQuery || searchQuery.trim().length < 2) {
      setPredictions([]);
      return;
    }

    const timeoutId = setTimeout(async () => {
      try {
        setIsLoadingPredictions(true);
        const results = await searchPlaces(searchQuery);
        setPredictions(results);
      } catch (error) {
        console.error('[Weather] Error fetching predictions:', error);
        setPredictions([]);
      } finally {
        setIsLoadingPredictions(false);
      }
    }, 300);

    return () => clearTimeout(timeoutId);
  }, [searchQuery]);

  useEffect(() => {
    if (weatherQuery.data) {
      Animated.parallel([
        Animated.timing(fadeAnim, {
          toValue: 1,
          duration: 800,
          useNativeDriver: true,
        }),
        Animated.timing(slideAnim, {
          toValue: 0,
          duration: 600,
          useNativeDriver: true,
        }),
      ]).start();
    }
  }, [weatherQuery.data, fadeAnim, slideAnim]);

  function handleSelectPlace(prediction: PlacePrediction) {
    console.log('[Weather] Selecting place:', prediction.description);
    setLocation({ lat: prediction.lat, lon: prediction.lon });
    setSearchQuery('');
    setPredictions([]);
    setIsSearching(false);
  }

  function handleToggleFavorite() {
    if (!displayData) return;

    const currentLocation: FavoriteLocation = {
      name: displayData.location.name,
      country: displayData.location.country,
      lat: displayData.location.lat,
      lon: displayData.location.lon,
    };

    if (isFavorite(displayData.location.lat, displayData.location.lon)) {
      removeFavorite(displayData.location.lat, displayData.location.lon);
    } else {
      addFavorite(currentLocation);
    }
  }

  function handleSelectFavorite(fav: FavoriteLocation) {
    setLocation({ lat: fav.lat, lon: fav.lon });
    setShowFavorites(false);
    setSearchQuery('');
  }

  const displayData = weatherQuery.data;
  const isLoading = weatherQuery.isLoading;
  const error = weatherQuery.error;

  const currentHour = new Date().getHours();
  const isNight = currentHour < 6 || currentHour > 20;

  const gradient =
    displayData && displayData.current.condition
      ? isNight
        ? nightGradients[displayData.current.condition as WeatherCondition]
        : weatherGradients[displayData.current.condition as WeatherCondition]
      : weatherGradients.Clear;

  function getWeatherIcon(condition: string, size: number = 48) {
    const iconProps = { size, color: '#FFFFFF', strokeWidth: 1.5 };

    switch (condition) {
      case 'Clear':
        return <Sun {...iconProps} />;
      case 'Clouds':
        return <Cloud {...iconProps} />;
      case 'Rain':
      case 'Drizzle':
        return <CloudRain {...iconProps} />;
      default:
        return <Cloud {...iconProps} />;
    }
  }

  if (error) {
    const errorMessage = error instanceof Error ? error.message : 'Failed to load weather data';
    const isAPIKeyError = errorMessage.includes('API key');
    
    return (
      <View style={styles.container}>
        <Stack.Screen options={{ headerShown: false }} />
        <LinearGradient
          colors={weatherGradients.Clear.colors}
          start={weatherGradients.Clear.start}
          end={weatherGradients.Clear.end}
          style={styles.gradient}
        >
          <SafeAreaView style={styles.safeArea} edges={['top', 'bottom']}>
            <View style={styles.errorContainer}>
              <Text style={styles.errorText}>{isAPIKeyError ? '🔑 API Key Issue' : '⚠️ Error'}</Text>
              <Text style={styles.errorSubtext}>{errorMessage}</Text>
              {!isAPIKeyError && (
                <Pressable
                  style={styles.retryButton}
                  onPress={() => {
                    weatherQuery.refetch();
                  }}
                >
                  <Text style={styles.retryButtonText}>Retry</Text>
                </Pressable>
              )}
            </View>
          </SafeAreaView>
        </LinearGradient>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <Stack.Screen options={{ headerShown: false }} />
      <LinearGradient
        colors={gradient.colors}
        start={gradient.start}
        end={gradient.end}
        style={styles.gradient}
      >
        <SafeAreaView style={styles.safeArea} edges={['top']}>
        {isLoading ? (
          <View style={styles.loadingContainer}>
            <ActivityIndicator size="large" color="#FFFFFF" />
            <Text style={styles.loadingText}>Loading weather...</Text>
          </View>
        ) : (
          <ScrollView
            style={styles.scrollView}
            contentContainerStyle={styles.scrollContent}
            showsVerticalScrollIndicator={false}
          >
            <Animated.View
              style={[
                styles.content,
                {
                  opacity: fadeAnim,
                  transform: [{ translateY: slideAnim }],
                },
              ]}
            >
              <View style={styles.header}>
                <Pressable
                  style={styles.iconButton}
                  onPress={() => setShowFavorites(!showFavorites)}
                >
                  <List size={24} color="#FFFFFF" strokeWidth={2} />
                </Pressable>
                <Pressable
                  style={styles.iconButton}
                  onPress={() => setIsSearching(!isSearching)}
                >
                  <Search size={24} color="#FFFFFF" strokeWidth={2} />
                </Pressable>
              </View>

              {isSearching && (
                <View style={styles.searchWrapper}>
                  <View style={styles.searchContainer}>
                    <TextInput
                      style={styles.searchInput}
                      placeholder="Search location..."
                      placeholderTextColor="rgba(255, 255, 255, 0.6)"
                      value={searchQuery}
                      onChangeText={setSearchQuery}
                      autoFocus
                    />
                    <Pressable
                      style={styles.searchCloseButton}
                      onPress={() => {
                        setSearchQuery('');
                        setPredictions([]);
                        setIsSearching(false);
                      }}
                    >
                      <X size={20} color="#FFFFFF" strokeWidth={2} />
                    </Pressable>
                  </View>

                  {(predictions.length > 0 || isLoadingPredictions) && (
                    <View style={styles.predictionsContainer}>
                      {isLoadingPredictions ? (
                        <View style={styles.loadingPredictions}>
                          <ActivityIndicator size="small" color="#FFFFFF" />
                        </View>
                      ) : (
                        <ScrollView
                          style={styles.predictionsScroll}
                          keyboardShouldPersistTaps="handled"
                        >
                          {predictions.map((prediction, index) => (
                            <Pressable
                              key={`${prediction.lat}-${prediction.lon}-${index}`}
                              style={styles.predictionItem}
                              onPress={() => handleSelectPlace(prediction)}
                            >
                              <MapPin
                                size={18}
                                color="#FFFFFF"
                                strokeWidth={2}
                              />
                              <View style={styles.predictionText}>
                                <Text style={styles.predictionMainText}>
                                  {prediction.mainText}
                                </Text>
                                <Text style={styles.predictionSecondaryText}>
                                  {prediction.secondaryText}
                                </Text>
                              </View>
                            </Pressable>
                          ))}
                        </ScrollView>
                      )}
                    </View>
                  )}
                </View>
              )}

              {showFavorites && (
                <View style={styles.favoritesPanel}>
                  <View style={styles.favoritesPanelHeader}>
                    <Text style={styles.favoritesPanelTitle}>
                      Favorite Locations ({favorites.length})
                    </Text>
                    <Pressable onPress={() => setShowFavorites(false)}>
                      <X size={24} color="#FFFFFF" strokeWidth={2} />
                    </Pressable>
                  </View>
                  <ScrollView style={styles.favoritesScroll}>
                    {favorites.length === 0 ? (
                      <Text style={styles.favoritesEmptyText}>
                        No favorites yet. Tap the heart icon to save a location!
                      </Text>
                    ) : (
                      favorites.map((fav, index) => (
                        <Pressable
                          key={index}
                          style={styles.favoriteItem}
                          onPress={() => handleSelectFavorite(fav)}
                        >
                          <View style={styles.favoriteInfo}>
                            <MapPin size={18} color="#FFFFFF" strokeWidth={2} />
                            <Text style={styles.favoriteText}>
                              {fav.name}, {fav.country}
                            </Text>
                          </View>
                          <Pressable
                            onPress={(e) => {
                              e.stopPropagation();
                              removeFavorite(fav.lat, fav.lon);
                            }}
                            style={styles.favoriteRemove}
                          >
                            <X size={18} color="rgba(255, 255, 255, 0.8)" strokeWidth={2} />
                          </Pressable>
                        </Pressable>
                      ))
                    )}
                  </ScrollView>
                </View>
              )}

              {displayData && (
                <>
                  <View style={styles.locationContainer}>
                    <MapPin size={20} color="#FFFFFF" strokeWidth={2} />
                    <Text style={styles.locationText}>
                      {displayData.location.name}, {displayData.location.country}
                    </Text>
                    <Pressable
                      style={styles.favoriteButton}
                      onPress={handleToggleFavorite}
                    >
                      <Heart
                        size={22}
                        color="#FFFFFF"
                        strokeWidth={2}
                        fill={
                          isFavorite(displayData.location.lat, displayData.location.lon)
                            ? '#FFFFFF'
                            : 'transparent'
                        }
                      />
                    </Pressable>
                  </View>

                  <View style={styles.mainWeather}>
                    <View style={styles.iconContainer}>
                      {getWeatherIcon(displayData.current.condition, 120)}
                    </View>

                    <Text style={styles.temperature}>{displayData.current.temp}°</Text>
                    <Text style={styles.condition}>
                      {displayData.current.description}
                    </Text>
                    <Text style={styles.feelsLike}>
                      Feels like {displayData.current.feelsLike}°
                    </Text>
                  </View>

                  <View style={styles.detailsCard}>
                    <View style={styles.detailRow}>
                      <View style={styles.detailItem}>
                        <Droplets size={24} color="#FFFFFF" strokeWidth={2} />
                        <Text style={styles.detailLabel}>Humidity</Text>
                        <Text style={styles.detailValue}>
                          {displayData.current.humidity}%
                        </Text>
                      </View>
                      <View style={styles.detailItem}>
                        <Wind size={24} color="#FFFFFF" strokeWidth={2} />
                        <Text style={styles.detailLabel}>Wind</Text>
                        <Text style={styles.detailValue}>
                          {displayData.current.windSpeed} km/h
                        </Text>
                      </View>
                    </View>
                  </View>

                  <View style={styles.section}>
                    <Text style={styles.sectionTitle}>Hourly Forecast</Text>
                    <ScrollView
                      horizontal
                      showsHorizontalScrollIndicator={false}
                      contentContainerStyle={styles.hourlyContainer}
                    >
                      {displayData.hourly.map((hour, index) => (
                        <View key={index} style={styles.hourlyCard}>
                          <Text style={styles.hourlyTime}>{hour.time}</Text>
                          <View style={styles.hourlyIcon}>
                            {getWeatherIcon(hour.condition, 28)}
                          </View>
                          <Text style={styles.hourlyTemp}>{hour.temp}°</Text>
                        </View>
                      ))}
                    </ScrollView>
                  </View>

                  <View style={styles.section}>
                    <Text style={styles.sectionTitle}>7-Day Forecast</Text>
                    <View style={styles.dailyContainer}>
                      {displayData.daily.map((day, index) => (
                        <View key={index} style={styles.dailyCard}>
                          <Text style={styles.dailyDate}>{day.date}</Text>
                          <View style={styles.dailyMiddle}>
                            {getWeatherIcon(day.condition, 24)}
                            <Text style={styles.dailyDescription}>
                              {day.description}
                            </Text>
                          </View>
                          <View style={styles.dailyTemps}>
                            <Text style={styles.dailyTempMax}>{day.tempMax}°</Text>
                            <Text style={styles.dailyTempMin}>{day.tempMin}°</Text>
                          </View>
                        </View>
                      ))}
                    </View>
                  </View>
                </>
              )}
            </Animated.View>
          </ScrollView>
        )}
        </SafeAreaView>
      </LinearGradient>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
  safeArea: {
    flex: 1,
  },
  gradient: {
    flex: 1,
  },
  scrollView: {
    flex: 1,
  },
  scrollContent: {
    flexGrow: 1,
  },
  content: {
    flex: 1,
    paddingHorizontal: 20,
    paddingTop: 20,
    paddingBottom: 40,
  },
  loadingContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    gap: 16,
  },
  loadingText: {
    fontSize: 18,
    color: '#FFFFFF',
    fontWeight: '500' as const,
  },
  errorContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    paddingHorizontal: 40,
    gap: 12,
  },
  errorText: {
    fontSize: 24,
    fontWeight: '700' as const,
    color: '#FFFFFF',
    textAlign: 'center',
  },
  errorSubtext: {
    fontSize: 16,
    color: 'rgba(255, 255, 255, 0.8)',
    textAlign: 'center',
  },
  retryButton: {
    marginTop: 20,
    paddingHorizontal: 32,
    paddingVertical: 16,
    backgroundColor: 'rgba(255, 255, 255, 0.3)',
    borderRadius: 25,
  },
  retryButtonText: {
    fontSize: 16,
    fontWeight: '600' as const,
    color: '#FFFFFF',
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
    gap: 12,
    marginBottom: 20,
  },
  iconButton: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: 'rgba(255, 255, 255, 0.2)',
    justifyContent: 'center',
    alignItems: 'center',
  },
  searchWrapper: {
    marginBottom: 24,
  },
  searchContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  searchInput: {
    flex: 1,
    height: 48,
    backgroundColor: 'rgba(255, 255, 255, 0.2)',
    borderRadius: 24,
    paddingHorizontal: 20,
    fontSize: 16,
    color: '#FFFFFF',
  },
  searchCloseButton: {
    width: 48,
    height: 48,
    backgroundColor: 'rgba(255, 255, 255, 0.2)',
    borderRadius: 24,
    justifyContent: 'center',
    alignItems: 'center',
  },
  predictionsContainer: {
    marginTop: 12,
    backgroundColor: 'rgba(255, 255, 255, 0.2)',
    borderRadius: 20,
    maxHeight: 300,
    overflow: 'hidden',
  },
  predictionsScroll: {
    maxHeight: 300,
  },
  loadingPredictions: {
    padding: 20,
    alignItems: 'center',
  },
  predictionItem: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 16,
    gap: 12,
    borderBottomWidth: 1,
    borderBottomColor: 'rgba(255, 255, 255, 0.1)',
  },
  predictionText: {
    flex: 1,
  },
  predictionMainText: {
    fontSize: 16,
    color: '#FFFFFF',
    fontWeight: '600' as const,
  },
  predictionSecondaryText: {
    fontSize: 14,
    color: 'rgba(255, 255, 255, 0.7)',
    marginTop: 2,
  },
  favoritesPanel: {
    backgroundColor: 'rgba(255, 255, 255, 0.2)',
    borderRadius: 20,
    padding: 20,
    marginBottom: 24,
    maxHeight: 300,
  },
  favoritesPanelHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 16,
  },
  favoritesPanelTitle: {
    fontSize: 18,
    fontWeight: '700' as const,
    color: '#FFFFFF',
  },
  favoritesScroll: {
    maxHeight: 220,
  },
  favoritesEmptyText: {
    fontSize: 14,
    color: 'rgba(255, 255, 255, 0.8)',
    textAlign: 'center',
    paddingVertical: 20,
  },
  favoriteItem: {
    backgroundColor: 'rgba(255, 255, 255, 0.2)',
    borderRadius: 16,
    padding: 16,
    marginBottom: 10,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  favoriteInfo: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    flex: 1,
  },
  favoriteText: {
    fontSize: 16,
    color: '#FFFFFF',
    fontWeight: '600' as const,
  },
  favoriteRemove: {
    padding: 4,
  },
  locationContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    marginBottom: 32,
  },
  locationText: {
    fontSize: 20,
    fontWeight: '600' as const,
    color: '#FFFFFF',
  },
  favoriteButton: {
    marginLeft: 8,
    padding: 4,
  },
  mainWeather: {
    alignItems: 'center',
    marginBottom: 32,
  },
  iconContainer: {
    marginBottom: 16,
  },
  temperature: {
    fontSize: 96,
    fontWeight: '200' as const,
    color: '#FFFFFF',
    letterSpacing: -4,
  },
  condition: {
    fontSize: 28,
    fontWeight: '500' as const,
    color: '#FFFFFF',
    textTransform: 'capitalize',
    marginTop: 8,
  },
  feelsLike: {
    fontSize: 16,
    color: 'rgba(255, 255, 255, 0.8)',
    marginTop: 4,
  },
  detailsCard: {
    backgroundColor: 'rgba(255, 255, 255, 0.15)',
    borderRadius: 24,
    padding: 24,
    marginBottom: 32,
    ...Platform.select({
      ios: {
        shadowColor: '#000',
        shadowOffset: { width: 0, height: 4 },
        shadowOpacity: 0.1,
        shadowRadius: 12,
      },
      android: {
        elevation: 4,
      },
    }),
  },
  detailRow: {
    flexDirection: 'row',
    justifyContent: 'space-around',
  },
  detailItem: {
    alignItems: 'center',
    gap: 8,
  },
  detailLabel: {
    fontSize: 14,
    color: 'rgba(255, 255, 255, 0.8)',
    fontWeight: '500' as const,
  },
  detailValue: {
    fontSize: 18,
    color: '#FFFFFF',
    fontWeight: '600' as const,
  },
  section: {
    marginBottom: 32,
  },
  sectionTitle: {
    fontSize: 20,
    fontWeight: '700' as const,
    color: '#FFFFFF',
    marginBottom: 16,
  },
  hourlyContainer: {
    gap: 12,
    paddingRight: 20,
  },
  hourlyCard: {
    backgroundColor: 'rgba(255, 255, 255, 0.15)',
    borderRadius: 20,
    padding: 16,
    alignItems: 'center',
    gap: 8,
    minWidth: 80,
  },
  hourlyTime: {
    fontSize: 14,
    color: 'rgba(255, 255, 255, 0.9)',
    fontWeight: '500' as const,
  },
  hourlyIcon: {
    marginVertical: 4,
  },
  hourlyTemp: {
    fontSize: 18,
    color: '#FFFFFF',
    fontWeight: '600' as const,
  },
  dailyContainer: {
    gap: 12,
  },
  dailyCard: {
    backgroundColor: 'rgba(255, 255, 255, 0.15)',
    borderRadius: 20,
    padding: 16,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  dailyDate: {
    fontSize: 16,
    color: '#FFFFFF',
    fontWeight: '600' as const,
    flex: 1,
  },
  dailyMiddle: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    flex: 2,
  },
  dailyDescription: {
    fontSize: 14,
    color: 'rgba(255, 255, 255, 0.9)',
    textTransform: 'capitalize',
    flex: 1,
  },
  dailyTemps: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  dailyTempMax: {
    fontSize: 18,
    color: '#FFFFFF',
    fontWeight: '700' as const,
  },
  dailyTempMin: {
    fontSize: 18,
    color: 'rgba(255, 255, 255, 0.6)',
    fontWeight: '500' as const,
  },
});
