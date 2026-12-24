package utils.ui.context;

import app.AppContext;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import resourceHandler.ResourceHandler;
import java.io.IOException;
import java.util.Optional;
import javafx.scene.Node;

/**
 * Вспомогательынй класс для работы с контекстным меню
 * */
public final class ContextMenuHelper
{   
    /**
     * Получить item контекстного меню по его id
     * @param menu контекстное меню
     * @param id идентификатор item
     * @return item контекстного меню, если найдено, иначе null
     */
    public static Optional<MenuItem> getMenuItem(ContextMenu menu, String id)
    {
        return menu.getItems().stream()
                .filter(item -> item.getId() != null && item.getId().equals(id))
                .findFirst();
    }

    /**
     * Настроить контекстное меню согласно конфигурации
     * @param menu контекстное меню
     * @param context конфигурация
     */
    public static void configureContextMenu(ContextMenu menu, IContextMenuConfig context)
    {
        for (MenuItem item : menu.getItems())
        {
            String actionID = item.getId();

            if (actionID == null)
                continue;

            item.setDisable(!context.isActionEnabled(actionID));
            item.setOnAction(event -> context.executeAction(actionID));

            Node icon = context.getActionGraphic(actionID);
            if (icon != null)
                item.setGraphic(icon);
        }
    }


    /**
     * Загрузить интерфейс контекстного меню из fxml файла
     * @param layoutFilename имя файла fxml с разметкой контекстного меню
     * @return шаблон контекстного меню
     */
    public static ContextMenu loadContextMenuLayout(String layoutFilename)
    {
        FXMLLoader loader = new FXMLLoader(ResourceHandler.getLayout(layoutFilename),
                AppContext.getLanguageManager().getBundle());

        try
        {
            return loader.load();
        }
        catch (IOException ex)
        {
            System.err.println("Не удалось загрузить контекстное меню панели :(");
            return null;
        }
    }

    /**
     * Установить пользовательские данные всем кликабельным объектам в контекстном меню
     * @param menu контекстное меню
     * @param userData пользовательские данные
     */
    public static void setUserData(ContextMenu menu, Object userData)
    {
        for (MenuItem item : menu.getItems())
            if (!(item instanceof SeparatorMenuItem))
                item.setUserData(userData);
    }
}
