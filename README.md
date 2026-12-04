# fogoltor

Мінімалістичний клієнт для **Minecraft Java 1.8.9 (Forge 11.15.1.2318)**: ClickGUI, HUD, візуальні та інформаційні модулі, система конфігів.
Палітра: синій, темно-сірий, чорний. Без градієнтів та анімацій.

## Збірка через GitHub Actions

Workflow `.github/workflows/build.yml` сам ставить JDK 8 і Gradle 2.14.1 (wrapper не потрібен), виконує `setupCIWorkspace` та `build`.

1. Запуште проєкт у репозиторій (команди нижче).
2. Відкрийте вкладку **Actions** → **Build fogoltor** (запускається при push у `main`, також вручну через *Run workflow*).
3. Готовий jar: у запуску, розділ **Artifacts** → `fogoltor`. Покладіть його в `.minecraft/mods` (клієнт Forge 1.8.9).
4. Реліз: `git tag v1.0.0 && git push origin v1.0.0` - jar прикріпиться до GitHub Release.

Локально (за бажання): JDK 8, Gradle 2.14.1, `gradle setupDecompWorkspace`, `gradle runClient`, `gradle build`.

## Керування

| Дія | Як |
|---|---|
| Відкрити / закрити GUI | **Right Shift** (змінюється: Render → Interface → Bind) |
| Увімкнути / вимкнути модуль | ЛКМ по модулю |
| Налаштування модуля | ПКМ по модулю (розгортає список) |
| Перемикач | ЛКМ |
| Повзунок | ЛКМ і тягнути |
| Список | ЛКМ - далі, ПКМ - назад |
| Клавіша | ЛКМ → натисніть клавішу (Esc - скасувати, Del/Backspace - прибрати) |
| Перемістити панель | тягнути заголовок; ПКМ по заголовку - згорнути |
| Прокрутка | колесо миші |

Кожен модуль має рядок **Bind** - клавішу швидкого перемикання.

## Конфіги

Файли лежать у `.minecraft/fogoltor/configs/*.json`. Панель **Configs** у GUI:
ЛКМ по імені - завантажити, `S` - перезаписати, `X` - видалити, `+ Save new config` - ввести назву й натиснути Enter.
Конфіг `default` завантажується при старті й зберігається при закритті GUI та виході з гри.
Положення панелей зберігається в `.minecraft/fogoltor/layout.json`.

## Вигляд GUI

Render → **Interface**: колір акценту, прозорість, розмір рядків, ширина панелей, затемнення фону, підказки.

## Модулі

| Категорія | Модулі |
|---|---|
| Combat | Combo Counter, CPS Counter (лише відображення) |
| Movement | Speed Display, Fall Distance (лише відображення) |
| Player | Coordinates, Armor Status |
| Visuals | HUD, Zoom, Keystrokes |
| Render | Interface, Crosshair |
| Misc | Chat Timestamps, Server Info |

У клієнті навмисно немає функцій, що автоматизують атаки чи дають нечесну перевагу на чужих серверах.

## Як додати модуль

1. Створіть клас у `com.fogoltor.modules.<категорія>`:

```java
public final class ExampleModule extends Module {
    private final BooleanSetting flag = add(new BooleanSetting("Flag", true));

    public ExampleModule() {
        super("Example", "Опис для підказки", Category.MISC);
    }

    @Override
    public String getHudText() {          // рядок в інформаційному блоці HUD
        return flag.isEnabled() ? "Hello" : null;
    }
}
```

2. Додайте один рядок у `ModuleManager.registerDefaults()`: `register(new ExampleModule());`

Доступні хуки: `onEnable`, `onDisable`, `onTick`, `onRender2D`, `onOverlayPre`, `onChat`, `onAttack`, `onMouse`, `onFov`, `onKeyPress`, `getHudText`.
Типи налаштувань: `BooleanSetting`, `NumberSetting`, `ModeSetting`, `KeySetting`; вони автоматично потрапляють у GUI та конфіги.

## Структура

```
com.fogoltor
├── FogoltorMod            точка входу Forge
├── core/Fogoltor          ініціалізація
├── module/                Module, Category, ModuleManager
├── setting/               типи налаштувань
├── config/ConfigManager   JSON-конфіги
├── event/                 FmlEvents, ForgeEvents (диспетчеризація в модулі)
├── gui/                   ClickGuiScreen, Theme
└── modules/<категорія>/   самі модулі
```

## GitHub

```
git init
git add .
git commit -m "fogoltor 1.0.0"
git branch -M main
git remote add origin https://github.com/<your-name>/fogoltor.git
git push -u origin main
```
