package widgets;


import javafx.scene.control.TabPane;
import javafx.scene.control.Tab;
import javafx.scene.control.Label;
import javafx.scene.Node;
import javafx.animation.PauseTransition;
import javafx.collections.ListChangeListener;
import javafx.util.Duration;
import models.AppSettings;
import models.ContextMenuItemId;
import models.StringKeys;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.TransferMode;
import javafx.fxml.FXML;
import javafx.application.Platform;
import javafx.event.Event;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.io.File;
import java.nio.file.Path;

import app.AppContext;
import events.EventBus;
import events.LocaleChangedEvent;
import utils.filesystem.FileSystemController;
import widgets.interfaces.ITranslatable;
import widgets.interfaces.IWidget;
import utils.filesystem.FileSystem;
import resourceHandler.ResourceHandler;
import utils.ui.context.*;
import utils.ui.ClipboardUtil;


/**
 * Виджет вкладок панели
 * TabViewer
 */
public final class TabViewer extends TabPane implements IWidget, ITranslatable
{
    @FXML
    private Tab addTab;
    private final AppSettings.SideData side;

    private final class TabContextConfig extends IContextMenuConfig
    {

        private final Tab tab;

        public TabContextConfig(Tab tab)
        {
            this.tab = tab;
        }

        @Override
        public void executeAction(String actionID) 
        {
            switch (actionID)
            {
                case (ContextMenuItemId.COPY_PATH_ITEM) -> ClipboardUtil.copyToClipboard(getPathFromTab(tab).toString());
                case (ContextMenuItemId.CLOSE_ITEM) -> closeTab(tab);
                case (ContextMenuItemId.DUPLICATE_TO_RIGHT_ITEM) -> duplicateTab(tab, true);
                case (ContextMenuItemId.DUPLICATE_TO_LEFT_ITEM) -> duplicateTab(tab, false);
                default -> {/*ничего не делаем*/}
            }
        }

        @Override
        public boolean isActionEnabled(String actionID) { return true; }

        @Override
        public String getLayoutFilename() { return "TabContextMenu.fxml"; }
    }

    /**
     * Конструктор
     * @param side данные по одной из сторон менеджера
     */
    public TabViewer(AppSettings.SideData side)
    {
        super();
        this.side = side;
        load(ResourceHandler.getLayout("TabViewer.fxml"));

        // сохранение настроек перед удалением виджета
        sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null)
            {
                this.side.tabs.clear();
                for (Tab tab : getTabs())
                {
                    if (tab == addTab)
                        continue;
                    UUID id = getUUIDFromTab(tab);
                    this.side.tabs.add(FileSystemController.get(id).getCurrentPath().toString());
                }
                this.side.activeIndex = getSelectionModel().getSelectedIndex();
            }
        });

        // создание новой вкладки при нажатии на вкладку "+"
        getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == addTab)
            {
                Tab createdTab = createNewTab(FileSystemController.create(), getTabs().size() - 1);
                getSelectionModel().select(createdTab);
            }
        });

        // настройка возможности закрывать вкладки при изменении числа вкладок
        getTabs().addListener((ListChangeListener<Tab>) listener -> {
            if (getTabs().size() == 2)
                getTabs().get(0).setClosable(false);
            else
            {
                for (Tab tab : getTabs())
                    if (tab != addTab)
                        tab.setClosable(true);
            }
        });

        // настройка горячих клавиш для вкладок
        setOnKeyPressed(event -> {
            if (event.isControlDown())
                {
                    switch (event.getCode())
                    {
                        // создание новой вкладки
                        case KeyCode.T -> {
                            createNewTab(FileSystemController.create(), getTabs().size() - 1);
                            event.consume();
                        }
                        // закрытие активной вкладки
                        case KeyCode.W -> {
                            if (getTabs().size() > 2)
                            {
                                Tab activeTab = getSelectionModel().getSelectedItem();
                                closeTab(activeTab);
                                event.consume();
                            }
                        }

                        default -> {/* ничего не делаем */}
                    }
                }
        });

        initUI();
        EventBus.subscribe(LocaleChangedEvent.class, this, event -> updateText());
    }

    @Override 
    public void initUI()
    {
        if (!side.tabs.isEmpty())
            for (String path : side.tabs)
            {
                UUID id = FileSystemController.create(Path.of(path));
                createNewTab(id, getTabs().size() - 1);
            }
        else
            createNewTab(FileSystemController.create(), getTabs().size() - 1);

        getSelectionModel().select(getTabs().get(side.activeIndex));
    }

    @Override
    public void updateText()
    {
        addTab.getTooltip().setText(AppContext.getLanguageManager().getString(StringKeys.TABVIEWER_ADD_TAB_TOOLTIP));
    }

    /**
     * Создать новую вкладку
     * @param fileSystemId идентификатор файловой системы для данной вкладки
     * @param index индекс влкдаки для размещения
     */
    public Tab createNewTab(UUID fileSystemId, int index)
    {
        Tab newTab = new Tab();
        TabBody body = new TabBody(fileSystemId);
        Label tabLabel = new Label();

        tabLabel.textProperty().bind(body.currentDirProperty());
        newTab.setContent(body);
        newTab.setGraphic(tabLabel);
        newTab.setUserData(fileSystemId);

        configureNewTab(newTab);

        getTabs().add(index, newTab);

        Platform.runLater(() -> body.requestFocus());

        return newTab;
    }

    /**
     * Настроить вкладку виджета
     * @param tab вкладка виджета
     */
    private void configureNewTab(Tab tab)
    {

        // отписываеимся от событий при закрытии вкладки и удаляем объект файловой системы
        tab.setOnClosed(event -> {
            Node content = tab.getContent();
            if (content != null && content instanceof TabBody)
                ((TabBody) content).unsubscribe();

            UUID fsId = getUUIDFromTab(tab);
            if (fsId != null)
                FileSystemController.delete(fsId);
        });

        tab.setContextMenu(new ContextMenuHandler(new TabContextConfig(tab)).getMenu());

        Node tabLabel = tab.getGraphic();
        PauseTransition hoverTime = new PauseTransition(Duration.millis(300));

        tabLabel.setOnDragDetected(event -> {
            Dragboard db = tabLabel.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.put(AppContext.getDataFormats().tabData, Boolean.TRUE);
            db.setContent(content);
            TabDragContext.put(tab, tab.getTabPane());
        });

        // курсор залез на вкладку при drag'n'drop
        tabLabel.setOnDragEntered(event -> {
            if (event.getDragboard().hasFiles())
                hoverTime.playFromStart();

            event.consume();
        });

        // курсор ушёл со вкладки
        tabLabel.setOnDragExited(event -> {
            hoverTime.stop();
            event.consume();
        });

        // переключение на вкладку по истечению таймера
        hoverTime.setOnFinished(event -> {
            getSelectionModel().select(tab);
        });

        // курсор задержался на вкладке
        tabLabel.setOnDragOver(event -> {
            Dragboard dragboard = event.getDragboard();
            // перетаскивание вкладки
            if (dragboard.hasContent(AppContext.getDataFormats().tabData))
            {
                Tab dragged = TabDragContext.getTab();
                if (dragged != null && dragged != tab)
                    event.acceptTransferModes(TransferMode.MOVE);
                event.consume();
                return;
            }

            // перетаскивание файлов
            if (dragboard.hasFiles())
            {
                Object rawFileSystemId = dragboard.getContent(AppContext.getDataFormats().panelData);
                if (rawFileSystemId != null && rawFileSystemId instanceof UUID)
                {
                    UUID sourceFileSystemId = (UUID) rawFileSystemId;
                    UUID fileSystemId = getUUIDFromTab(tab);
                    if (fileSystemId != null && !fileSystemId.equals(sourceFileSystemId))
                        event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
                }
                event.consume();
            }
        });

        // drag'n'drop завершился на вкладке
        tabLabel.setOnDragDropped(event -> {
            Dragboard dragboard = event.getDragboard();
            if (dragboard.hasContent(AppContext.getDataFormats().tabData))
            {
                Tab dragged = TabDragContext.getTab();
                TabPane source = TabDragContext.getSource();
                TabPane target = tab.getTabPane();
                boolean success = false;

                if (dragged != null && source != null && target != null && dragged != tab)
                {
                    int draggedIndex = source.getTabs().indexOf(dragged);
                    int originalTargetIndex = target.getTabs().indexOf(tab);

                    if (draggedIndex >= 0 && originalTargetIndex >= 0)
                    {
                        // не вызываем тут closeTab() чтобы не убить тело вкладки и не отписаться от событий
                        source.getTabs().remove(dragged);
                        int insertIndex = target.getTabs().indexOf(tab);
                        if (source == target && draggedIndex < originalTargetIndex)
                            insertIndex += 1;
                        insertIndex = Math.max(0, Math.min(insertIndex, target.getTabs().size()));
                        target.getTabs().add(insertIndex, dragged);
                        target.getSelectionModel().select(dragged);
                        success = true;
                    }
                }

                event.setDropCompleted(success);
                event.consume();
                return;
            }

            if (dragboard.hasFiles())
            {
                List<File> files = dragboard.getFiles();
                Object userData = tab.getUserData();
                if (userData != null && userData instanceof UUID)
                {
                    UUID fileSystemId = (UUID) userData;
                    FileSystem fileSystem = FileSystemController.get(fileSystemId);

                    if (event.getAcceptedTransferMode() == TransferMode.MOVE)
                        fileSystem.moveInto(files);
                    else if (event.getAcceptedTransferMode() == TransferMode.COPY)
                        fileSystem.copyInto(files);
                    
                    event.setDropCompleted(true);
                }
            }
            else
                event.setDropCompleted(false);

            event.consume();
        });

        tabLabel.setOnDragDone(event -> {
            TabDragContext.clear();
            event.consume();
        });
    }

    /**
     * Получить идентификатор файловой системы для вкладки
     * @param tab вкладка
     * @return UUID файловой системы для данной вкладки, если его удалось получить. Иначе null
     */
    @Nullable 
    private UUID getUUIDFromTab(Tab tab)
    {
        UUID result = null;
        Object userData = tab.getUserData();
        if (userData != null && userData instanceof UUID)
            result = (UUID) userData;

        return result;
    }

    private Path getPathFromTab(Tab tab)
    {
        return FileSystemController.get(getUUIDFromTab(tab)).getCurrentPath();
    }

    /**
     * Закрыть вкладку
     * @param tab вкладка
     */
    private void closeTab(Tab tab)
    {
        int index = getSelectionModel().getSelectedIndex();
        getTabs().remove(tab);
        // иногда при закрытии вкладки, селектирование может уйти на кнопки тулбара
        // поэтому насильно вернём его обратно
        requestFocus();
        getSelectionModel().select(index == 0 ? 0 : index - 1);
        // при ручном удалении вкладки событие закрытия не генерируется, поэтому вызовем его сами
        Event closedEvent = new Event(tab, tab, Tab.CLOSED_EVENT);
        Event.fireEvent(tab, closedEvent);
    }

    /**
     * Дублировать вкладку. Новая вкладка будет указывать на тот же путь, что и вкладка оригинал
     * @param tab вкладку, которую необходимо продублировать
     * @param toRight true, новая вкладка будет размещена справа от изначальной, false - слева
     */
    private void duplicateTab(Tab tab, boolean toRight)
    {
        UUID fileSystemCopyId = FileSystemController.create(getPathFromTab(tab));
        int index = getTabs().indexOf(tab);
        Tab duplicateTab = createNewTab(fileSystemCopyId, toRight ? index + 1 : index);
        getSelectionModel().select(duplicateTab);
    }
}


final class TabDragContext
{
    private static Tab tab;
    private static TabPane source;

    public static void put(Tab tab, TabPane source)
    {
        TabDragContext.tab = tab;
        TabDragContext.source = source;
    }

    public static Tab getTab() { return tab; }
    public static TabPane getSource() { return source; }

    public static void clear()
    {
        tab = null;
        source = null;
    }
}