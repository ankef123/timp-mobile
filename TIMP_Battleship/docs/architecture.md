# Архитектура

View использует Compose и передаёт действия ViewModel. ViewModel хранит StateFlow и вызывает чистый GameEngine. Сервисы содержат размещение кораблей, подсчёт очков и стратегии бота. Репозитории отвечают за Room и сохранение снимков.

```mermaid
flowchart LR
    Compose[Compose View] --> VM[ViewModel]
    VM --> Engine[GameEngine]
    VM --> Bots[Bot Strategy]
    VM --> Repo[Repository]
    Repo --> Room[(Room)]
    Repo --> Saved[Saved Snapshot]
```
