# Medicine

Client mod for servers running MedicinePlugin: it shows what hurts.

## Features
- A body diagram in the bottom left corner: every injured part is coloured, severe injuries pulse slowly.
- A list of your conditions next to it: bleeding, fractures, poisoning, hunger and more.
- Satiety, hydration and energy bars in place of the vanilla food bar.
- A dark screen with a countdown while you are unconscious.
- Emergency switch, darkening limiter and a mode without pulsing.
- English and Russian.

## Requirements
- Minecraft 1.21.11, Fabric Loader, Fabric API
- A server with MedicinePlugin. On other servers the mod does nothing.

## Installation
Put `Medicine-<version>.jar` into the `mods` folder.

## Commands
| Command | Description |
|---|---|
| `/med off` | Hide the diagram, the bars and the unconscious screen |
| `/med on` | Show them again |
| `/med status` | Show whether the mod is on |
| `/med intensity <0..100>` | How dark the unconscious screen is, percent |
| `/med calm on\|off` | Turn every pulsing off or on |
| `/med scale <1..3>` | Size of the body diagram |

The settings are saved in `config/medicine.json`. The mod only changes what you see: the server applies the rules whether the mod is on or not.

---

# Medicine (RU)

Клиентский мод для серверов с MedicinePlugin: показывает, что у вас болит.

## Возможности
- Схема тела в левом нижнем углу: каждая повреждённая часть окрашена, тяжёлые травмы медленно пульсируют.
- Рядом список ваших состояний: кровотечение, переломы, отравление, голод и другие.
- Шкалы сытости, жажды и энергии вместо ванильной шкалы голода.
- Тёмный экран с обратным отсчётом, пока вы без сознания.
- Аварийный выключатель, ограничитель затемнения и режим без пульсации.
- Русский и английский языки.

## Требования
- Minecraft 1.21.11, Fabric Loader, Fabric API
- Сервер с MedicinePlugin. На других серверах мод ничего не делает.

## Установка
Положите `Medicine-<версия>.jar` в папку `mods`.

## Команды
Команды описаны выше; названия те же. Настройки сохраняются в `config/medicine.json`. Мод меняет только то, что вы видите: правила применяет сервер, включён мод или нет.
