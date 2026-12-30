package widgets;

import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.InputStream;
import utils.logger.CustomLogger;

/**
 * Класс кнопки контекстного меню с иконкой
 * IconMenuItem
 */
public class IconMenuItem extends MenuItem
{
    private static final CustomLogger logger = new CustomLogger(IconMenuItem.class.getName());

    /**
     * Конструктор
     */
    public IconMenuItem()
    {
    }

    /**
     * Выставить иконку
     * @param resourcePath путь к иконке в ресурсах
     */
    public void setIcon(String resourcePath)
    {
        if (resourcePath == null || resourcePath.isBlank())
        {
            setGraphic(null);
            return;
        }

        try (InputStream stream = getClass().getResourceAsStream(resourcePath))
        {
            if (stream == null)
            {
                setGraphic(null);
                return;
            }

            ImageView icon = new ImageView(new Image(stream));
            icon.setFitHeight(16);
            icon.setFitWidth(16);
            icon.setPreserveRatio(true);
            setGraphic(icon);
        }
        catch (Exception ex)
        {
            logger.error("Не удалось выставить иконку для контекстного меню: {0}", ex.toString());
            setGraphic(null);
        }
    }

    /**
     * Ничего не далает, нужен исключительно для 
     * удовлетворения соглашению JavaBeans
     * @return null
     */
    public String getIcon() { return null; }
}
