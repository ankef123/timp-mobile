# Подготовка к защите

- `model/` описывает координаты, поля, корабли и состояния.
- `services/game/GameEngine.kt` проверяет выстрел, попадание, потопление и окончание партии.
- `services/game/ShipPlacementService.kt` проверяет и генерирует флот.
- `services/bot/` реализует Strategy для Easy, Normal и Hard.
- `GameViewModel` хранит StateFlow и вызывает движок.
- `AppNavigation.kt` содержит многоуровневую навигацию и pause dialog.
- `BattleshipDatabase.kt` содержит Room со схемой из трёх таблиц.
- `AppPreferences.kt` содержит DataStore.
- Compose обновляется через collectAsStateWithLifecycle и StateFlow.
