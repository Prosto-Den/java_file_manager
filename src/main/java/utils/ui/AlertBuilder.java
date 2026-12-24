package utils.ui;


import org.jetbrains.annotations.NotNull;

import javafx.scene.control.Alert;
import javafx.stage.Window;

/**
 * Класс построитель для информационных сообщений
 * AlertBuilder
 */
public final class AlertBuilder 
{
    private final Alert alert;

    /**
     * Конструктор
     */
    public AlertBuilder()
    {
        this(Alert.AlertType.NONE);
    }

    /**
     * Конструктор
     * @param type тип информационного окна
     */
    public AlertBuilder(Alert.AlertType type)
    {
        alert = new Alert(type);
    }
    
    /**
     * Создать построить информационного окна
     * @return себя
     */
    public static AlertBuilder info()
    {
        return new AlertBuilder(Alert.AlertType.INFORMATION);
    }

    /**
     * Создать построитель окна подтверждения
     * @return себя
     */
    public static AlertBuilder confirm()
    {
        return new AlertBuilder(Alert.AlertType.CONFIRMATION);
    }

    /**
     * Создать построитель окна ошибки
     * @return себя
     */
    public static AlertBuilder error()
    {
        return new AlertBuilder(Alert.AlertType.ERROR);
    }

    /**
     * Создать построитель окна предупреждения
     * @return себя
     */
    public static AlertBuilder warn()
    {
        return new AlertBuilder(Alert.AlertType.WARNING);
    }

    /**
     * Создать построитель пустого окна
     * @return себя
     */
    public static AlertBuilder none()
    {
        return new AlertBuilder();
    }

    /**
     * Задавть владельца окна
     * @param window окно приложения
     * @return себя
     */
    public AlertBuilder setOwner(@NotNull Window window)
    {
        alert.initOwner(window);
        return this;
    }

    /**
     * Задать заголовок окна
     * @param title заголовок
     * @return себя
     */
    public AlertBuilder setTitle(String title)
    {
        alert.setTitle(title);
        return this;
    }

    /**
     * Задать заголовок текста
     * @param text заголовок
     * @return себя
     */
    public AlertBuilder setHeaderText(String text)
    {
        alert.setHeaderText(text);
        return this;
    }

    /**
     * Задать текст контента
     * @param text текст
     * @return себя
     */
    public AlertBuilder setContentText(String text)
    {
        alert.setContentText(text);
        return this;
    }

    /**
     * Построить окно
     * @return информационное окно
     */
    public Alert build()
    {
        return alert;
    }

    /**
     * Показать alert и дождаться его закрытия
     */
    public void showAndWait()
    {
        alert.showAndWait();
    }
}
