RW Visual для Minecraft Java 1.21.4 (Fabric)

ЭТО ИСХОДНИК. В папку mods этот zip класть НЕЛЬЗЯ, сначала соберите .jar.

Сборка через GitHub (ничего не нужно ставить на ПК):
1. Зарегистрируйтесь на github.com и создайте новый репозиторий.
2. Распакуйте zip. "Add file" -> "Upload files", перетащите папку src и файлы
   build.gradle, settings.gradle, gradle.properties. Нажмите "Commit changes".
3. "Add file" -> "Create new file". В имени напишите .github/workflows/build.yml,
   вставьте содержимое файла build.yml и нажмите "Commit changes".
4. Вкладка "Actions" -> дождитесь зелёной галочки -> откройте запуск ->
   внизу в "Artifacts" скачайте rwvisual-mod.
5. Внутри будет rwvisual-1.21.4-1.0.0.jar.

Сборка на ПК (нужны JDK 21 и Gradle 8.12): в папке проекта выполните
  gradle build
Готовый файл появится в build/libs.

Установка: поставьте Fabric Loader для 1.21.4, положите в .minecraft/mods
наш .jar и Fabric API для 1.21.4.

Управление: правый Shift - меню, C - зум.

Если сборка упала (красный крестик), пришлите текст ошибки.
