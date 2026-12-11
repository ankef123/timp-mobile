# Архитектура

Compose-экраны собирают `StateFlow` через lifecycle-aware API и отправляют действия ViewModel. ViewModel партии хранится на записи игрового маршрута, держит полный `GameState` внутри и публикует для досок безопасную модель клеток: расположение неповреждённых кораблей противника UI не получает.

`GameEngine` и `ShipPlacementService` отвечают за правила и размещение; `BotTurnRunner` запускает последовательные ходы бота с отменой и проверкой сессии. `GameTimer` хранит только активное время. Репозиторий сериализует снимки, защищает записи и завершает игру транзакционно.

```mermaid
flowchart LR
    Compose[Compose View] --> VM[ViewModel]
    VM --> Engine[GameEngine]
    VM --> Bots[Bot Strategy]
    VM --> Repo[Repository]
    Repo --> Room[(Room)]
    Repo --> Codec[Versioned Snapshot Codec]
    Codec --> Saved[Saved Game]
    VM --> UiState[Sanitized Board UI State]
```
