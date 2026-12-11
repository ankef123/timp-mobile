# Архитектура

Compose-экраны собирают `StateFlow` через lifecycle-aware API и отправляют действия ViewModel. ViewModel партии хранится на записи игрового маршрута, держит полный `GameState` внутри и публикует для досок безопасную модель клеток: расположение неповреждённых кораблей противника UI не получает.

`GameEngine` и `ShipPlacementService` отвечают за правила и размещение. `BotTurnWorker` сериализует работу бота и запоминает запрос следующего хода, пока текущий ещё сохраняется. `GameViewModel` назначает возрастающие ревизии переходам игрока и бота; репозиторий в транзакции проверяет идентификатор сессии и ревизию и возвращает явный результат сохранения. Завершение партии идемпотентно, а ошибки сохранения и загрузки представлены в UI и допускают повтор.

`ResultViewModel` публикует типизированные состояния загрузки, успеха, отсутствия результата и ошибки. `SessionStatisticsService` сохраняет рекорд партии в пределах процесса, включая пересоздание Activity.

```mermaid
flowchart LR
    Compose[Compose View] --> VM[ViewModel]
    VM --> Engine[GameEngine]
    VM --> Bots[Bot Strategy]
    VM --> Repo[Repository]
    VM --> Result[Result and Session Statistics]
    Repo --> Room[(Room)]
    Repo --> Codec[Versioned Snapshot Codec]
    Codec --> Saved[Saved Game]
    VM --> UiState[Sanitized Board UI State]
```
