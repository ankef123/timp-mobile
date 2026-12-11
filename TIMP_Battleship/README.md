# Морской бой / Battleship

Полноценная автономная Android-игра против компьютера. Проект создан для дисциплины ТИМП.

## Возможности

- поле 10×10 и классический флот из 10 кораблей;
- ручная и случайная расстановка;
- три стратегии бота;
- очки, таймер, пауза и перезапуск;
- Room-хранение истории и черновика;
- DataStore для тем, языка и эффектов;
- светлая, тёмная темы и расписание переключения;
- русская и английская локализация интерфейса;
- Navigation Compose и Material 3.

## Запуск

```bash
cd TIMP_Battleship
./gradlew testDebugUnitTest assembleDebug lintDebug
# Требует подключённое устройство или эмулятор:
./gradlew connectedDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Стек

Kotlin, Jetpack Compose, Material 3, MVVM, Coroutines, StateFlow, Navigation Compose, Room, DataStore.

## Структура

- `model/` — предметные модели;
- `services/game/` — движок, размещение и очки;
- `services/bot/` — стратегии бота;
- `data/` — Room, DAO, репозиторий и DataStore;
- `ui/` — экраны и игровые компоненты;
- `navigation/` — NavHost;
- `docs/` — документация для защиты.

## Тестирование

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
```
