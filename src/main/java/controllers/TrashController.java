package controllers;

import javafx.fxml.Initializable;
import javafx.fxml.FXML;
import javafx.scene.control.TableView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.net.URL;
import java.util.ResourceBundle;

import app.AppContext;
import utils.ui.AlertBuilder;

import java.util.List;

import models.ContextMenuItemId;
import models.StringKeys;
import models.TrashItem;
import utils.i18n.LanguageManager;
import utils.ui.context.ContextMenuHandler;
import utils.ui.context.IContextMenuConfig;


/**
 * Контроллер для окна корзины
 * TrashController
 */
public class TrashController implements Initializable
{
    @FXML 
    private TableView<TrashItem> trashViewer;
    @FXML
    private TableColumn<TrashItem, String> nameColumn;
    @FXML
    private TableColumn<TrashItem, String> pathColumn;
    @FXML
    private TableColumn<TrashItem, String> dateColumn;

    private ContextMenuHandler menuHandler;

    /**
     * Конфигурация контекстного меню
     * TrashMenuContext
     */
    private class TrashMenuContext extends IContextMenuConfig
    {
        private final String TRASH_CONTEXT_MENU = "TrashContextMenu.fxml";

        @Override
        public String getLayoutFilename() { return TRASH_CONTEXT_MENU; }

        @Override
        public void executeAction(String actionID)
        {
            switch (actionID)
            {
                case (ContextMenuItemId.RESTORE_ITEM) -> onRestoreItem();
                case (ContextMenuItemId.DELETE_PERMANENTLY_ITEM) -> onDeletePermanentlyItem();
                default -> {/*ничего не делаем*/}
            }
        }
        
        @Override
        public boolean isActionEnabled(String actionID)
        {
            return true;
        }

        @Override
        public Node getActionGraphic(String actionID)
        {
            return null;
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().originalNameProperty());
        pathColumn.setCellValueFactory(cellData -> cellData.getValue().originalPathProperty());
        dateColumn.setCellValueFactory(cellData -> cellData.getValue().deletionDateProperty());

        trashViewer.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        menuHandler = new ContextMenuHandler(new TrashMenuContext());
        trashViewer.setContextMenu(menuHandler.getMenu());
        refreshTable();
    }

    // Приватные методы

    /**
     * Действие при нажатии на кнопку "Восстановить"
     */
    private void onRestoreItem()
    {
        ObservableList<TrashItem> selectedItems = trashViewer.getSelectionModel().getSelectedItems();
        if (selectedItems.isEmpty())
            return;

        boolean anyError = false;

        for (TrashItem item : selectedItems)
            anyError |= !AppContext.getTrashManager().restoreItem(item);

        if (anyError)
        {
            LanguageManager langManager = AppContext.getLanguageManager();
            AlertBuilder.error()
                .setTitle(langManager.getString(StringKeys.ALERT_RESTORE_ERROR_TITLE))
                .setContentText(langManager.getString(StringKeys.ALERT_RESTORE_ERROR_TEXT))
                .showAndWait();
        }

        refreshTable();
    }

    /**
     * Действие при нажатии на кнопку "Удалить навсегда"
     */
    private void onDeletePermanentlyItem()
    {
        ObservableList<TrashItem> selectedItems = trashViewer.getSelectionModel().getSelectedItems();
        if (selectedItems.isEmpty())
            return;

        LanguageManager langManager = AppContext.getLanguageManager();
        Alert confirm = AlertBuilder.confirm()
            .setOwner(getWindow())
            .setTitle(langManager.getString(StringKeys.ALERT_DELETE_TITLE))
            .setHeaderText(langManager.getString(StringKeys.ALERT_DELETE_HEADER))
            .setContentText(langManager.getString(StringKeys.ALERT_DELETE_TEXT))
            .build();

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
        {
            for (TrashItem item : selectedItems)
                AppContext.getTrashManager().deletePermanently(item);
            refreshTable();
        }

    }

    /**
     * Обновить таблицу
     */
    private void refreshTable()
    {
        List<TrashItem> items = AppContext.getTrashManager().getTrashItems();
        trashViewer.setItems(FXCollections.observableArrayList(items));
    }

    /**
     * Показать предупреждающее сообщение
     * @param title заголовок сообщения
     * @param text текст сообщения
     */
    private void showErrorAlert(String title, String text)
    {
        Alert alert = AlertBuilder.error()
            .setOwner(getWindow())
            .setTitle(title)
            .setContentText(text)
            .build();

        alert.showAndWait();
    }

    /**
     * Получить объект окна
     * @return объект окна
     */
    private Window getWindow()
    {
        return trashViewer.getScene().getWindow();
    }
}
