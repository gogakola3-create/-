Watcher — Minecraft 1.20.1 / Forge 47.2.0

Сборка через GitHub Actions:
1. Открой вкладку Actions в репозитории.
2. Выбери workflow Build mod и дождись зелёной галочки.
3. Открой завершённый запуск и скачай artifact watcher-forge-1.20.1.
4. Файл watcher-1.0.jar положи в папку mods вместе с Forge 1.20.1.

В проекте используется Java 17. Рендерер вынесен в клиентский event subscriber,
чтобы dedicated server не загружал net.minecraft.client-классы.
