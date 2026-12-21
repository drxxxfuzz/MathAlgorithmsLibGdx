MathVisualisation показывает, как меняются графики и результаты вычислений при изменении параметров. Семь интерактивных вкладок доступны в настольном приложении и в библиотеке для проектов на Java и LibGDX.
Запуск приложения
В Linux и macOS используйте sh gradlew run. При первом запуске Gradle может скачать зависимости.
Вкладки визуализации
Интеграл Изменяйте границы и число прямоугольников. Сравните приближённую сумму с точным интегралом. 
Производная	Сдвигайте точку касания и уменьшайте шаг секущей. Сравните наклоны секущей и касательной.
Предел	Уменьшайте расстояние до нуля. Сравните значения слева и справа для sin x / x и отношения x к его модулю.
Вектор	Меняйте координаты x и y. Следите за направлением и длиной вектора.
Матрица	Меняйте четыре элемента матрицы. Сравните единичный квадрат с его образом и проверьте определитель.
A* и Дейкстра	Меняйте карту и вес эвристики. Сравните длину пути и число раскрытий. Ползунок «Шаг поиска» показывает очередь.
RANSAC	Добавляйте точки щелчком по графику. Меняйте порог и число попыток, чтобы сравнить RANSAC с методом наименьших квадратов. Кнопка «1 случайная пара» показывает пробную прямую.

Gradle создаст JAR в visualisation/build/libs/mathvisualisation-1.0.0.jar и добавит его вместе с метаданными зависимостей в локальный репозиторий build/maven-repository. Для сборки только JAR используйте задачу :visualisation:jar.
Настройка другого проекта
Укажите репозиторий и зависимость в build.gradle модуля, который будет открывать экран. Пример рассчитан на соседние папки проектов. Замените путь к репозиторию, если папки расположены иначе.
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

Зависимость подключает ядро LibGDX. За создание окна и загрузку нативных библиотек отвечает настольный модуль основного приложения, например с бэкендом LWJGL3.

Структура исходного проекта:
visualisation	Экран MathVisualisation, математические модели, отрисовка и логика алгоритмов.
mathvisualisation.algorithms.logic	Поиск пути, сравнение времени работы на карте и подбор прямой методами RANSAC и МНК.
Корневой Gradle-проект	Настольный запуск через LWJGL3. Подключает библиотеку и формирует сборку для run.bat.

Работа с экраном в Java:
Класс mathvisualisation.MathVisualisation реализует экран LibGDX. Добавьте его в свой Game через setScreen. Этот пример сразу открывает вкладку RANSAC.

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
Публичный интерфейс
MathVisualisation()	- Создаёт экран с начальной вкладкой «Интеграл».
MathVisualisation(Tab initialTab) - Создаёт экран с указанной начальной вкладкой.
selectTab(Tab tab) - Выбирает вкладку. Для видимого экрана вызывайте метод в потоке LibGDX.
getSelectedTab() - Возвращает текущую вкладку.
dispose() - Освобождает графические ресурсы, когда экран больше не нужен.
Константы Tab по порядку вкладок — INTEGRAL, DERIVATIVE, LIMIT, VECTOR, MATRIX, A_STAR и RANSAC.
