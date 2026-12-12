# BioRaznoobrazie

Проект по кроссплатформенной разработке на тему «Биоразнообразие» — каталог биологических видов на данных [GBIF Species API](https://api.gbif.org/v1/species/search).
Реализован на Kotlin Multiplatform (Compose Multiplatform) и собирается под 3 таргета: веб (`wasmJs` и `js`), Android, десктоп (`jvm`).

## Возможности

- Список таксонов с бейджами рангов и бесконечным скроллом (постраничная загрузка по 50 записей)
- Поиск по научному названию с дебаунсом (400 мс) и отсечением устаревших ответов по счётчику поколений (без гонок при быстром вводе и пагинации)
- Экран детали таксона: каноническое название, число потомков, описание (грузится отдельным запросом, очищается от HTML)
- Навигация по дереву таксонов любой глубины через экран дочерних таксонов
- Избранное: добавление/удаление с карточки и с экрана детали, фильтр «Все» / «Избранное (N)», мгновенная синхронизация между экранами через `StateFlow`
- Персистентность между перезапусками: избранное, оффлайн-кэш, тема и язык интерфейса (`ru`/`en`)
- Работа без сети: кэш страниц списка, дочерних таксонов и деталей; при отображении из кэша показывается баннер с кнопкой обновления
- Адаптивная вёрстка по ширине контейнера (`>= 840.dp` через `BoxWithConstraints`): список и деталь рядом на широком окне / планшете в альбомной ориентации, одна колонка на узком экране
- Платформенный экспорт избранного в CSV (`taxon_favorites.csv`):
  - **Desktop (`jvm`)**: сохранение в домашнюю папку (`user.home`)
  - **Web (`wasmJs`, `js`)**: скачивание файла в браузере через `Blob`
  - **Android**: сохранение в системную папку `Downloads` через `MediaStore.Downloads` (API 29+) или `getExternalFilesDir` (API 24–28)
- Обработка сетевых ошибок с кнопкой «Повторить» и сохранением уже загруженного списка при ошибке докрутки

## Архитектура

Код разделён на слои, зависимости сходятся к `domain`:

```text
API-клиент (Ktor) / KeyValueStore (expect/actual) - Репозиторий и сторы - ViewModel (StateFlow) - экран
```

- **domain** — модели предметной области (`Taxon`, `TaxonPage`, `TaxonDetailResult`, `Rank`) и интерфейс `TaxonRepository`
- **store / platform** — контракты `expect/actual` для всех объявленных таргетов (`jvm`, `android`, `js`, `wasmJs`):
  - `KeyValueStore` (`createKeyValueStore()`): `FileKeyValueStore` (`~/.bioraznoobrazie/bioraznoobrazie.properties`), `SharedPreferencesKeyValueStore` (через `BioApplication` и `AndroidStoreContext`), `LocalStorageKeyValueStore` (`window.localStorage`)
  - `FavoritesExporter` (`exportFavoritesFile()`): файловый экспорт CSV с результатом `ExportResult`
  - `LocalAppLocale`: переключение языка интерфейса на всех таргетах
- **data** — `GbifApi`, DTO и мапперы, `SettingsStore`, `FavoritesStore`, `TaxonCacheStore` (с защитой от битого JSON через `try/catch`) и `GbifTaxonRepository` (fallback на кэш при ошибках сети)
- **ui** — `AppContainerViewModel` (переживает смену конфигурации на Android), `TaxonListViewModel`, `TaxonDetailViewModel` с UDF/MVI-контрактами (`State` / `Intent`), чистые Compose-экраны и адаптивный мастер-детальный контейнер в `App.kt`

## Запуск

```bash
./gradlew :desktopApp:run                        # запуск на десктопе
./gradlew :webApp:wasmJsBrowserDevelopmentRun    # запуск в браузере (wasmJs)
./gradlew :androidApp:assembleDebug              # сборка Android
```

Базовый URL API (`https://api.gbif.org/v1/`) вынесен из исходного кода и генерируется на этапе сборки в `ApiConfig.BASE_URL` через Gradle-задачу `:shared:generateApiConfig`.
Необходимо передать адрес перед сборкой / запуском:

Через переменную окружения (для терминала):
`export ORG_GRADLE_PROJECT_gbifApiUrl=https://api.gbif.org/v1/`

Либо через `local.properties` в корне проекта:
`gbifApiUrl=https://api.gbif.org/v1/`

## Проверки

```bash
python tools/check-strings.py    # проверка ключей локализации (values / values-ru)
```

## Источник данных

[GBIF Species API](https://api.gbif.org/v1/species/search) — открытый API Global Biodiversity Information Facility, ключ не требуется. Постраничная выдача параметрами `limit`/`offset`, поиск по подстроке параметром `q`, иерархия через `highertaxonKey`.
