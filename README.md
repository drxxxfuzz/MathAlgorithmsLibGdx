

## Немного о проекте

**Это полностью учебный проект, много проблем, но это базовый рабочий, я бы сказал бета версия проекта.

Как по мне очень глупый проект по своей сути, т.к его можно было бы сделать либой, но это какой-то оверхэд над libGDX, как по мне. 

Но как ранее было сказано, это просто учебный проект. 

Есть идея куда проще и лучше, может позднее запулю в другое репо, либо просто полностью сам перепишу этот проект и вместе с ней либу**

## Возможности

MathVisualisation позволяет в реальном времени наблюдать за
изменением графиков и результатов вычислений при изменении
входных параметров.

Доступно семь интерактивных вкладок:

| Вкладка | Описание |
| :--- | :--- |
| Интеграл | Визуализация интегрирования функций |
| Производная | Визуализация производных функций |
| Предел | Исследование поведения функций |
| Вектор | Визуализация векторов |
| Матрица | Работа с матрицами |
| A* и Дейкстра | Поиск пути и сравнение алгоритмов |
| RANSAC | Аппроксимация данных методами RANSAC и МНК |

Проект можно использовать как самостоятельное настольное
приложение или подключить в качестве библиотеки к другому
проекту на Java и LibGDX.

## Запуск приложения

### Windows

```bat
gradlew.bat run
```

### Linux / macOS

```bash
sh gradlew run
```

> При первом запуске Gradle может загрузить необходимые
> зависимости.

## Сборка библиотеки

Для сборки JAR-файла выполните:

```bash
gradlew :visualisation:jar
```

Собранная библиотека будет находиться по пути:

```text
visualisation/build/libs/mathvisualisation-1.0.0.jar
```

При публикации библиотеки в локальный Maven-репозиторий
JAR-файл и метаданные зависимостей размещаются в:

```text
build/maven-repository
```

## Подключение к другому проекту

Добавьте локальный Maven-репозиторий и зависимость
в `build.gradle` соответствующего модуля:

```groovy
repositories {
    maven {
        url = uri(rootProject.file(
            '../MathVisualisation/build/maven-repository'))
    }
    mavenCentral()
}

dependencies {
    implementation 'mathvisualisation:mathvisualisation:1.0.0'
}
```

Пример рассчитан на расположение проектов в соседних
директориях. При необходимости измените путь к репозиторию.

Библиотека подключает ядро LibGDX. Создание окна, инициализация
графического контекста и загрузка нативных библиотек остаются
на стороне основного приложения, например с использованием
бэкенда LWJGL3.

## Пример использования

Класс `MathVisualisation` реализует экран LibGDX и может
использоваться в любом приложении на основе класса `Game`.

В следующем примере приложение сразу открывает вкладку RANSAC:

```java
import com.badlogic.gdx.Game;
import mathvisualisation.MathVisualisation;

public final class MyGame extends Game {

    private final MathVisualisation view =
            new MathVisualisation(MathVisualisation.Tab.RANSAC);

    @Override
    public void create() {
        setScreen(view);
    }

    @Override
    public void dispose() {
        setScreen(null);
        view.dispose();
    }
}
```

## Публичный API

| Метод | Описание |
| :--- | :--- |
| `MathVisualisation()` | Создаёт экран с вкладкой «Интеграл» |
| `MathVisualisation(Tab initialTab)` | Создаёт экран с указанной вкладкой |
| `selectTab(Tab tab)` | Переключает текущую вкладку |
| `getSelectedTab()` | Возвращает текущую вкладку |
| `dispose()` | Освобождает графические ресурсы |

> Метод `selectTab()` для отображаемого экрана необходимо
> вызывать в потоке LibGDX.

### Доступные вкладки

```java
MathVisualisation.Tab.INTEGRAL
MathVisualisation.Tab.DERIVATIVE
MathVisualisation.Tab.LIMIT
MathVisualisation.Tab.VECTOR
MathVisualisation.Tab.MATRIX
MathVisualisation.Tab.A_STAR
MathVisualisation.Tab.RANSAC
```

Переключение между вкладками:

```java
view.selectTab(MathVisualisation.Tab.MATRIX);
```

Получение текущей вкладки:

```java
MathVisualisation.Tab currentTab = view.getSelectedTab();
```

## Структура проекта

| Модуль / пакет | Назначение |
| :--- | :--- |
| `visualisation` | Основной экран, математические модели, отрисовка и логика визуализации |
| `mathvisualisation.algorithms.logic` | Алгоритмы поиска пути, сравнение времени выполнения, RANSAC и МНК |
| Корневой Gradle-проект | Запуск настольного приложения через LWJGL3 и формирование сборки |

## Используемые технологии

- **Java** — основной язык разработки.
- **LibGDX** — графика и интерактивная визуализация.
- **LWJGL3** — настольный бэкенд.
- **Gradle** — сборка проекта и управление зависимостями.
- **Maven** — распространение библиотеки через локальный репозиторий.

