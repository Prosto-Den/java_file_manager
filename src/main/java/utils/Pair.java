package utils;

/**
 * Класс для хранения двух значений
 * Pair
 * @param first первое значение
 * @param second второе значение
 */
public record Pair<A, B>(A first, B second)
{
    /**
     * Сконструировать объект Pair
     * @param <A> тип первого элемента
     * @param <B> тип второго элемента
     * @param first первый элемент
     * @param second второй элемент
     * @return объект Pair с переданными элементами
     */
    public static <A, B> Pair<A, B> of(A first, B second)
    {
        return new Pair<>(first, second);
    }
}
