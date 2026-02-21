# DungeonLootManager

Creator: `_4rubka_`

Плагін для **Spigot / Paper / Purpur 1.21.10-1.21.11**, який налаштовує кастомний лут ванільних данжів через **GUI-меню**.

## Що вміє

- Вибір данжів зі списку ванільних `minecraft:chests/*`.
- Кілька варіацій луту на данж (`weight`).
- Для кожного предмета:
  - шанс випадіння (`chance`),
  - діапазон кількості (`min`/`max`),
  - збереження item meta (name/lore/enchants).
- Режими:
  - `REPLACE` — повна заміна ванільного луту,
  - `APPEND` — додавання до ванільного.

## Встановлення

1. Збірка:
   ```bash
   mvn -q -DskipTests package
   ```
2. Jar:
   - `target/DungeonLootManager-1.0.0.jar`
3. Помісти в `plugins/` та перезапусти сервер.

## Команда

- `/dungeonloot` — відкрити GUI.

Permission:
- `dungeonloot.admin`

## Як користуватись через меню

1. Виконай `/dungeonloot`.
2. Відкрий `All Vanilla Dungeons` або `Configured Dungeons`.
3. Клік по данжу:
   - якщо не налаштований — створюється і відкривається редактор.
4. У редакторі данжу:
   - `Toggle Mode` перемикає `REPLACE/APPEND`.
   - `Open Variations` відкриває варіації.
5. У варіаціях:
   - `Add Variant` створює `variant_1`, `variant_2`, ...
   - клік по варіації відкриває редактор.
6. У редакторі варіації:
   - кнопки `Weight +/-` змінюють вагу.
   - `Add Item From Hand` додає предмет з руки як loot entry.
   - клік по предмету відкриває редактор entry.
7. У редакторі entry:
   - кнопки `Chance +/-`, `Min +/-`, `Max +/-` редагують параметри.
   - `Replace Item From Hand` замінює шаблон предмета.

## Швидкі дії видалення

- `Shift + Right Click` по данжу у списку — видалити конфіг данжу.
- `Shift + Right Click` по варіації — видалити варіацію.
- `Shift + Right Click` по entry — видалити предмет.
- У кнопках `Delete ...` також підтвердження через `Shift + Right Click`.

## Файли

- `config.yml`
- `dungeons.yml`

Плагін працює через `LootGenerateEvent`, тобто застосовується в момент генерації луту скрині.
