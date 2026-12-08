# Nova (Fabric 1.21.11)
Нужен JDK 21. Запуск: `gradlew runClient` (Linux/Mac: `./gradlew runClient`). Сборка jar: `gradlew build`, результат в build/libs.
Меню: Right Shift.

- Nova.java: список функций и события
- module/: функции (новая = класс от Feature + строка в Nova.FEATURES)
- gui/: меню и цвета (Draw.java)
- mixin/: миксины (новый добавить в nova.mixins.json)

Новая категория: допиши её в CATS и POS в ClickGui.java.
