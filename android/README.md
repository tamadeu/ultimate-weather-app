# Clima (Android, Kotlin)

App de clima pessoal, sem anúncios, em Kotlin + Jetpack Compose. Os dados vêm da
[Open-Meteo](https://open-meteo.com/) (grátis pra uso não comercial, sem chave de API).

## O que tem

- Localização atual + cidades salvas, deslizando entre elas
- Céu que muda conforme o tempo e se é dia ou noite (chuva, neve e estrelas animadas)
- Resumo das próximas horas, previsão de 24 horas e de 10 dias com barra de mínima/máxima
- Sensação térmica, umidade, vento, UV, nascer/pôr do sol, precipitação, pressão e amanhã
- Widgets de tela inicial em 2x1, 2x2, 4x1 e 4x2 (redimensionáveis), atualizados a cada 30 min
- Última previsão fica salva no aparelho, então o app abre na hora (e funciona offline)

## Como instalar

**Pelo GitHub Actions:** cada push em `android/` gera o APK. Abra a aba *Actions*,
entre na última execução de "Android APK" e baixe o artefato `clima-apk`.
O release é assinado com a chave de debug, então dá pra instalar direto no celular.

**Localmente:** abra a pasta `android/` no Android Studio e rode, ou:

```
cd android
./gradlew installRelease
```

Requer JDK 17.
