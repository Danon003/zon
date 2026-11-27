
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Arrays;
import java.util.Random;
import java.util.Scanner;

public class AssignmentProblem {

    private final int n;
    private final long[][] costs;
    private final long[][] matrix;
    private final boolean[][] forbidden;

    public AssignmentProblem(long[][] costs, boolean[][] forbidden) {
        this.n = costs.length;
        this.costs = costs;
        this.forbidden = forbidden;
        this.matrix = new long[n][n];

        for (int i = 0; i < n; i++) {
            matrix[i] = costs[i].clone();
        }
    }

    // Результат поиска максимального паросочетания
    static class Matching {
        int size;
        int[] rowToCol;
        int[] colToRow;

        Matching(int n) {
            size = 0;
            rowToCol = new int[n];
            colToRow = new int[n];

            Arrays.fill(rowToCol, -1);
            Arrays.fill(colToRow, -1);
        }
    }

    // Проверка существования ребра в графе
    private boolean hasEdge(int row, int col, boolean zerosOnly) {
        if (forbidden[row][col]) {
            return false;
        }

        return !zerosOnly || matrix[row][col] == 0;
    }

    // Алгоритм Куна: поиск увеличивающего пути
    private boolean tryKuhn(
            int row,
            boolean[] visited,
            int[] colToRow,
            boolean zerosOnly) {

        for (int col = 0; col < n; col++) {

            if (!hasEdge(row, col, zerosOnly) || visited[col]) {
                continue;
            }

            visited[col] = true;

            if (colToRow[col] == -1 ||
                    tryKuhn(colToRow[col], visited,
                            colToRow, zerosOnly)) {

                colToRow[col] = row;
                return true;
            }
        }

        return false;
    }

    // Поиск максимального паросочетания
    private Matching findMaximumMatching(boolean zerosOnly) {

        Matching result = new Matching(n);

        for (int row = 0; row < n; row++) {

            boolean[] visited = new boolean[n];

            if (tryKuhn(row, visited,
                    result.colToRow, zerosOnly)) {
                result.size++;
            }
        }

        for (int col = 0; col < n; col++) {
            if (result.colToRow[col] != -1) {
                result.rowToCol[result.colToRow[col]] = col;
            }
        }

        return result;
    }

    // Проверка совместности задачи
    private boolean checkCompatibility() {

        Matching matching = findMaximumMatching(false);

        System.out.println("Максимальное паросочетание: "
                + matching.size);

        return matching.size == n;
    }

    // Редукция строк
    private void reduceRows() {

        for (int i = 0; i < n; i++) {

            long min = Long.MAX_VALUE;

            for (int j = 0; j < n; j++) {
                if (!forbidden[i][j]) {
                    min = Math.min(min, matrix[i][j]);
                }
            }

            for (int j = 0; j < n; j++) {
                if (!forbidden[i][j]) {
                    matrix[i][j] -= min;
                }
            }
        }
    }

    // Редукция столбцов
    private void reduceColumns() {

        for (int j = 0; j < n; j++) {

            long min = Long.MAX_VALUE;

            for (int i = 0; i < n; i++) {
                if (!forbidden[i][j]) {
                    min = Math.min(min, matrix[i][j]);
                }
            }

            for (int i = 0; i < n; i++) {
                if (!forbidden[i][j]) {
                    matrix[i][j] -= min;
                }
            }
        }
    }

    // Поиск минимального покрытия нулей
    // через теорему Кёнига
    private boolean[][] findReachable(Matching matching) {

        boolean[] visitedRows = new boolean[n];
        boolean[] visitedCols = new boolean[n];

        int[] queue = new int[n];
        int head = 0;
        int tail = 0;

        // Начинаем с непокрытых строк
        for (int i = 0; i < n; i++) {
            if (matching.rowToCol[i] == -1) {
                visitedRows[i] = true;
                queue[tail++] = i;
            }
        }

        while (head < tail) {

            int row = queue[head++];

            for (int col = 0; col < n; col++) {

                // По нематчевым нулевым ребрам
                if (!hasEdge(row, col, true)) {
                    continue;
                }

                if (matching.rowToCol[row] == col) {
                    continue;
                }

                if (!visitedCols[col]) {

                    visitedCols[col] = true;

                    int nextRow = matching.colToRow[col];

                    if (nextRow != -1 && !visitedRows[nextRow]) {
                        visitedRows[nextRow] = true;
                        queue[tail++] = nextRow;
                    }
                }
            }
        }

        // Первый массив: достижимые строки
        // Второй массив: достижимые столбцы

        boolean[][] result = new boolean[2][n];

        result[0] = visitedRows;
        result[1] = visitedCols;

        return result;
    }

    // Корректировка матрицы
    private void adjustMatrix(Matching matching) {

        boolean[][] reachable = findReachable(matching);

        boolean[] rows = reachable[0];
        boolean[] cols = reachable[1];

        // Ищем минимальный элемент
        // среди непокрытых элементов
        long min = Long.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {

                // Непокрытая ячейка:
                // достижимая строка и недостижимый столбец
                if (rows[i] && !cols[j] && !forbidden[i][j]) {
                    min = Math.min(min, matrix[i][j]);
                }
            }
        }

        if (min == Long.MAX_VALUE || min <= 0) {
            throw new IllegalStateException(
                    "Не удалось выполнить корректировку матрицы");
        }

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {

                if (forbidden[i][j]) {
                    continue;
                }

                if (rows[i] && !cols[j]) {
                    // Вычитаем из непокрытых элементов
                    matrix[i][j] -= min;
                } else if (!rows[i] && cols[j]) {
                    // Прибавляем на пересечении покрытых строк
                    // и покрытых столбцов
                    matrix[i][j] += min;
                }
            }
        }
    }

    // Основной алгоритм решения
    public void solve() {

        System.out.println("\nИсходная матрица затрат:");
        printMatrix(costs);

        System.out.println("\nМатрица запретов:");
        printForbidden();

        if (!checkCompatibility()) {
            System.out.println(
                    "\nЗадача несовместна. Решение отсутствует.");
            return;
        }

        System.out.println("\nЗадача совместна.");

        // Первый этап: редукция
        reduceRows();
        reduceColumns();

        Matching matching;

        int iteration = 0;

        while (true) {

            iteration++;

            // Ищем максимальное паросочетание нулей
            matching = findMaximumMatching(true);

            System.out.println("\nИтерация " + iteration);
            System.out.println("Количество независимых нулей: "
                    + matching.size);

            if (matching.size == n) {
                break;
            }

            // Если полного паросочетания нет,
            // корректируем матрицу
            adjustMatrix(matching);
        }

        System.out.println("\nОптимальное решение:");

        long totalCost = 0;

        for (int i = 0; i < n; i++) {

            int col = matching.rowToCol[i];

            System.out.println(
                    "Исполнитель " + (i + 1)
                            + " -> Работа " + (col + 1)
                            + ", стоимость = " + costs[i][col]
            );

            totalCost += costs[i][col];
        }

        System.out.println("\nМинимальная суммарная стоимость: "
                + totalCost);
    }

    private void printMatrix(long[][] data) {

        for (long[] row : data) {
            for (long value : row) {
                System.out.printf("%6d", value);
            }
            System.out.println();
        }
    }

    private void printForbidden() {

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                System.out.printf("%6d",
                        forbidden[i][j] ? 1 : 0);
            }
            System.out.println();
        }
    }

    // Чтение данных из файла
    private static AssignmentProblem readFromFile(String path)
            throws FileNotFoundException {

        try (Scanner scanner = new Scanner(new File(path))) {

            int n = scanner.nextInt();

            if (n <= 0) {
                throw new IllegalArgumentException(
                        "Размерность должна быть положительной");
            }

            long[][] costs = new long[n][n];
            boolean[][] forbidden = new boolean[n][n];

            // Читаем матрицу затрат
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    costs[i][j] = scanner.nextLong();
                }
            }

            // Читаем матрицу запретов
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    int value = scanner.nextInt();

                    if (value != 0 && value != 1) {
                        throw new IllegalArgumentException(
                                "Матрица запретов должна содержать 0 или 1");
                    }

                    forbidden[i][j] = value == 1;
                }
            }

            return new AssignmentProblem(costs, forbidden);
        }
    }

    // Генерация случайной задачи
    private static AssignmentProblem generateRandom(int n) {

        Random random = new Random();

        long[][] costs = new long[n][n];
        boolean[][] forbidden = new boolean[n][n];

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {

                costs[i][j] = random.nextInt(90) + 10;

                // Вероятность запрета 20%
                forbidden[i][j] = random.nextInt(100) < 20;
            }
        }

        return new AssignmentProblem(costs, forbidden);
    }

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Задача о назначениях с запретами");
        System.out.println("1. Загрузить данные из файла");
        System.out.println("2. Сгенерировать случайную задачу");

        System.out.print("Выберите способ ввода: ");

        int choice = scanner.nextInt();

        AssignmentProblem problem = null;

        try {

            if (choice == 1) {

                String path = "C:/Users/user/IdeaProjects/zon/input.txt";

                problem = readFromFile(path);

            } else if (choice == 2) {

                System.out.print("Введите размерность матрицы: ");
                int n = scanner.nextInt();

                if (n <= 0) {
                    throw new IllegalArgumentException(
                            "Размерность должна быть положительной");
                }

                problem = generateRandom(n);

            } else {
                System.out.println("Неверный выбор.");
                return;
            }

            problem.solve();

        } catch (FileNotFoundException e) {

            System.out.println("Файл не найден.");

        } catch (IllegalArgumentException | IllegalStateException e) {

            System.out.println("Ошибка: " + e.getMessage());
        }
    }
}
