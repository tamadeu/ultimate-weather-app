import { GradientConfig, WeatherCondition } from '@/types/weather';

export const weatherGradients: Record<WeatherCondition, GradientConfig> = {
  Clear: {
    colors: ['#56CCF2', '#2F80ED', '#1E3A8A'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Clouds: {
    colors: ['#757F9A', '#D7DDE8', '#8E9EAB'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Rain: {
    colors: ['#4B6CB7', '#182848', '#0F2027'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Drizzle: {
    colors: ['#5C6BC0', '#3949AB', '#283593'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Thunderstorm: {
    colors: ['#373B44', '#4A4E69', '#1A1D2E'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Snow: {
    colors: ['#E0EAFC', '#CFDEF3', '#A8C0D9'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Mist: {
    colors: ['#B0BEC5', '#90A4AE', '#78909C'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Smoke: {
    colors: ['#757575', '#616161', '#424242'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Haze: {
    colors: ['#A5B4C8', '#8697B0', '#677A93'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Dust: {
    colors: ['#C19A6B', '#A67B5B', '#8B6F47'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Fog: {
    colors: ['#95A5A6', '#7F8C8D', '#66727A'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Sand: {
    colors: ['#D4A574', '#B8926A', '#9D7A5A'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Ash: {
    colors: ['#8E8E93', '#636366', '#48484A'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Squall: {
    colors: ['#546E7A', '#37474F', '#263238'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Tornado: {
    colors: ['#3E3E3E', '#2D2D2D', '#1C1C1C'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
};

export const nightGradients: Record<WeatherCondition, GradientConfig> = {
  Clear: {
    colors: ['#0F2027', '#203A43', '#2C5364'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Clouds: {
    colors: ['#434343', '#2D3561', '#1A1E3F'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Rain: {
    colors: ['#1A2980', '#0F1D5C', '#060E38'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Drizzle: {
    colors: ['#283593', '#1A237E', '#0D1657'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Thunderstorm: {
    colors: ['#1A1D2E', '#16171F', '#0D0E14'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Snow: {
    colors: ['#334E68', '#243B53', '#102A43'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Mist: {
    colors: ['#455A64', '#37474F', '#263238'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Smoke: {
    colors: ['#424242', '#303030', '#1E1E1E'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Haze: {
    colors: ['#4A5568', '#2D3748', '#1A202C'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Dust: {
    colors: ['#5D4E37', '#4A3C28', '#362B1F'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Fog: {
    colors: ['#546E7A', '#37474F', '#263238'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Sand: {
    colors: ['#6B5D4F', '#574D3F', '#423A2F'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Ash: {
    colors: ['#48484A', '#36363A', '#24242A'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Squall: {
    colors: ['#263238', '#1B2328', '#101518'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
  Tornado: {
    colors: ['#1C1C1C', '#141414', '#0A0A0A'],
    start: { x: 0, y: 0 },
    end: { x: 0, y: 1 },
  },
};
