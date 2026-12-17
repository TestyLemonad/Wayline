# Wayline

<details>
<summary>Описание на русском</summary>

Wayline — клиентский навигатор для точек Xaero's Minimap. Выберите точку, и мод построит маршрут с учётом местности и возможностей игрока. Линия маршрута видна в мире, на миникарте и на большой карте Xaero.

### Возможности

- Поиск пешего пути через A*: прыжки, лестницы, плавание, падения и опасные блоки учитываются по вашим настройкам.
- Маршрут на элитрах для дальних расстояний и автоматическое перестроение при отклонении от пути.
- 3D-лента в мире, линия на картах Xaero и подсказка с оставшимся расстоянием и примерным временем.
- Пункт «Построить маршрут» в меню точки Xaero's World Map.
- Поиск пути идёт в отдельном потоке, а сбор данных о мире распределён по тикам.

### Установка и начало работы

1. Установите Fabric Loader, Fabric API и Xaero's Minimap для своей версии Minecraft. Xaero's World Map необязательна: она добавляет отображение маршрута на большой карте и пункт в меню точки.
2. Скачайте файл Wayline для вашей версии Minecraft и положите его в папку `mods` клиента. Ставить Wayline на сервер не нужно.
3. Создайте точку в Xaero's Minimap, нажмите **P**, чтобы выбрать её, затем **O**, чтобы начать навигацию. Если стоит World Map, можно также выбрать «Построить маршрут» в меню точки.

### Клавиши по умолчанию

| Клавиша | Действие |
| --- | --- |
| **O** | Начать или остановить навигацию |
| **P** | Следующая точка |
| **L** | Остановить навигацию |
| **K** | Показать или скрыть маршрут в мире |
| **J** | Показать или скрыть подсказку |
| **R** | Перечитать точки и настройки |

Все клавиши можно изменить в настройках управления Minecraft.

Настройки лежат в `config/wayline.json` и создаются при первом запуске. Маршрут зависит от доступных данных о мире и заданных ограничений поиска, поэтому в некоторых случаях может быть частичным или недоступным. Поддерживаются английский и русский языки.

</details>

Wayline is a client-side navigator for **Xaero's Minimap** waypoints. Pick a waypoint and follow a route shaped by the terrain and your movement abilities, displayed in the world and on Xaero's maps.

## Features

- **Terrain-aware routing:** A* walking routes account for jumping, ladders, swimming, falls and dangerous blocks according to your settings.
- **Elytra routes** for longer trips, plus automatic replanning when you stray from the route.
- **Clear guidance:** a 3D ribbon in the world, a line on Xaero's maps, and an action-bar estimate of remaining distance and time.
- **World Map integration:** build a route from a waypoint's context menu in Xaero's World Map.
- **Background pathfinding:** the search runs on a worker thread, while world sampling is spread over multiple ticks.

## Installation and getting started

1. Install Fabric Loader, Fabric API and Xaero's Minimap for your Minecraft version. Xaero's World Map is optional; it adds the world-map overlay and waypoint menu action.
2. Download the Wayline file matching your Minecraft version and place it in your client `mods` folder. Wayline is not needed on the server.
3. Create a waypoint in Xaero's Minimap, press **P** to select it, then **O** to start navigating. With World Map installed, you can also choose **Build route** from the waypoint menu.

## Default controls

| Key | Action |
| --- | --- |
| **O** | Start or stop navigation |
| **P** | Select the next waypoint |
| **L** | Stop navigation |
| **K** | Show or hide the route in the world |
| **J** | Show or hide the action-bar information |
| **R** | Reload waypoints and settings |

All keys can be changed in Minecraft's controls settings under **Wayline**.

## Configuration and limitations

`config/wayline.json` is created on first launch. It contains options for movement, dangerous blocks, search budgets and route appearance. Routes depend on available world data and search limits, so a route may be partial or unavailable. English and Russian translations are included.

[Source code and documentation](https://github.com) · [Report an issue](https://github.com) · MIT license
