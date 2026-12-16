package app;


import javafx.stage.Stage;
import javafx.scene.Scene;
import events.KeyEvent;
import settings.*;
import types.OSType;
import utils.filesystem.FileSystemUtils;
import utils.i18n.LanguageManager;
import utils.logger.LoggerHelper;
import utils.platform.IIntegrationService;
import utils.platform.LinuxIntegrationService;
import utils.platform.WindowsIntegrationService;
import utils.trash.ITrashManager;
import utils.trash.LinuxTrashManager;
import utils.trash.WindowsTrashManager;
import utils.ui.*;
import utils.ui.context.ContextMenuManager;
import watchers.ClipboardWatcher;
import javafx.scene.input.DataFormat;
import javafx.scene.input.KeyCode;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;


import events.EventBus;

/**
 * Вспомогательный класс приложения. Хранит общую для приложения информацию, отвечает за работу с модальными окнами
 * */
public final class AppContext
{
    private static final String APP_NAME = "Prosto File Manager"; // название приложения
    private static final String USER_SETTINGS_FILENAME = "user_settings.yaml";
    private static final String LOG_FILENAME = "log.log";
    private static Path appFolder;// папка приложения
    private static SettingsManager settingsManager; // менеджер настроек
    private static LanguageManager languageManager; // менеджер локалей
    private static IIntegrationService integrationService; // менеджер интергации с ОС
    private static WindowManager windowManager; // менеджер окон приложения
    private static ContextMenuManager contextMenuManager; // менеджер контекстных меню
    private static ClipboardWatcher clipboardWatcher; // наблюдатель за буфером обмена
    private static ITrashManager trashManager; // менеджер работы с корзиной

    private static final ExecutorService threadPool = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable);
        thread.setDaemon(true);
        thread.setName("FileManager-Worker-" + thread.threadId());
        return thread;
    }); // пул потоков приложения

    // TODO пока сойдёт, но если их станет много, надо будет сделать отдельный менеджер
    private static DataFormat panelDataFormat; // формат для записи данных в буфер обмена

    private static Stage appWindow; // главное окно приложения
    private static AtomicBoolean isInit = new AtomicBoolean(false); // флаг для защиты от повторной инициализации. Потокобезопасный

    /**
     * Выполнить первичную инициализацию для приложения. Будет определено главное окно приложения, загружены настройки,
     * определены локали и прочее. Обязателен для вызова перед началом работы программы
     * @param stage главное окно приложения
     * */
    public static void init(Stage stage)
    {
        if (isInit.compareAndSet(false, true))
        {
            appWindow = stage;
            appFolder = createAppFolder();
        
            Path settingsPath = appFolder.resolve(USER_SETTINGS_FILENAME);
            settingsManager = new SettingsManager(settingsPath);
            languageManager = new LanguageManager(settingsManager.getSettings());

            if (OSType.is(OSType.LINUX))
                integrationService = new LinuxIntegrationService(settingsManager.getSettings());
            else
                integrationService = new WindowsIntegrationService();
            
            windowManager = new WindowManager(stage, settingsManager, languageManager);
            contextMenuManager = new ContextMenuManager();
            LoggerHelper.initGlobalLogger(settingsManager.getSettings().settings.loggerSettings);

            if (OSType.is(OSType.LINUX))
                trashManager = new LinuxTrashManager();
            else if (OSType.is(OSType.WINDOWS))
                trashManager = new WindowsTrashManager();

            panelDataFormat = new DataFormat("application/panel");

            clipboardWatcher = new ClipboardWatcher();
            clipboardWatcher.start();
        }
    }

    /**
     * Действия при завершении работы приложения
     */
    public static void shutdown()
    {
        clipboardWatcher.stop();
        getSettings().saveSettings();
        threadPool.shutdownNow();
    }

    /**
     * Проинициализировать события с клавиатуры для главной сцены
     * @param scene главная сцена приложения
     */
    public static void initKeyboardEvent(Scene scene)
    {
        if (scene != null)
        {
            scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.SHIFT)
                    EventBus.publish(new KeyEvent(event.getCode(), true));
            });

            scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_RELEASED, event -> {
                if (event.getCode() == KeyCode.SHIFT)
                    EventBus.publish(new KeyEvent(event.getCode(), false));
            });
        }
    }

    /**
     * Выдать менеджер настроек приложения
     * @return менеджер настроек
     */
    public static SettingsManager getSettings() { return settingsManager; }

    /**
     * Выдать менеджер переводов приложения
     * @return менеджер переводов
     */
    public static LanguageManager getLanguageManager() { return languageManager; }

    /**
     * Выдать сервис интергации с ОС
     * @return сервис интеграции
     */
    public static IIntegrationService getIntegrationService() { return integrationService; }

    /**
     * Выдать менеджер окон приложения
     * @return менеджер окон приложения
     */
    public static WindowManager getWindowManager() { return windowManager; }

    /**
     * Выдать менеджер контекстного меню
     * @return менеджер контекстного меню
     */
    public static ContextMenuManager getContextMenuManager() { return contextMenuManager; }

    /**
     * Получить путь к директории приложения
     * @return путь к директории
     * */
    public static Path getAppFolder() { return appFolder; }

    /**
     * Получить название приложения
     * @return название приложения
     * */
    public static String getAppName() {return APP_NAME;}

    /**
     * Получить формат данных для сохранения контента в буфере обмена
     * @return формат данных
     */
    public static DataFormat getPanelDataFormat() {return panelDataFormat;}

    /**
     * Получить менеджер работы с корзиной
     * @return менеджер работы с корзиной
     */
    public static ITrashManager getTrashManager() { return trashManager; }

    /**
     * Получить главное окно приложения
     * @return главное окно приложения
     */
    public static Stage getMainWindow() { return appWindow; }

    /**
     * Получить коллекцию потоков приложения
     * @return коллекция потоков приложения
     */
    public static ExecutorService getThreadPool() { return threadPool; }

    /**
     * Получить путь к файлу логов
     * @return путь к файлу логов
     */
    public static Path getLogPath() { return getAppFolder().resolve(LOG_FILENAME); }

    // Приватные методы

    /**
     * Создать директорию приложения, если она ещё не создана
     * @return путь к директории приложения
     * */
    private static Path createAppFolder()
    {
        Path userFolder = Path.of(System.getProperty("user.home"));
        Path path = userFolder.resolve(APP_NAME);

        if (!FileSystemUtils.isExist(path))
            FileSystemUtils.createDir(path);
        return path;
    }
}
