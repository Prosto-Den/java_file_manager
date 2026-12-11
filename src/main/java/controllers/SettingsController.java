package controllers;


import events.EventBus;
import events.LocaleChangedEvent;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import models.Language;
import models.StringKeys;
import models.AppSettings.SettingsData;
import resourceHandler.IconSize;
import resourceHandler.ResourceHandler;
import settings.SettingsManager;
import types.OSType;
import utils.i18n.LanguageManager;
import utils.logger.LoggerHelper;

import java.net.URL;
import java.util.ResourceBundle;

import javafx.scene.image.ImageView;
import widgets.interfaces.ITranslatable;


/**
 * Контроллер для окна настроек
 * */
public class SettingsController implements Initializable, ITranslatable
{
    @FXML
    private Label languageLabel; // надпись "Язык"
    @FXML
    private ComboBox<Language> localeBox; // комбобокс с выбором локали
    @FXML
    private Button saveButton; // кнопка "Сохранить"
    @FXML
    private Button cancelButton; // кнопка "Отмена"
    @FXML
    private Button applyButton; // кнопка "Применить"
    @FXML
    private Separator linuxSettingsSeparator; // разделитель для Linux настроек
    @FXML
    private GridPane linuxSettings; // контейнер со всеми виджетами для Linux настроек
    @FXML
    private TextField terminalTextField; // поле ввода Linux терминала
    @FXML
    private TextField openCommandTextField; // поле ввода команды открытия для Linux
    @FXML
    private Label languageSettingsTitle; // заголовок настроек языка
    @FXML
    private Label linuxSettingsTitle; // заголовок Linux настроек
    @FXML
    private Label linuxUsedTerminalLabel; // надпись "Используемый терминал"
    @FXML
    private Label linuxOpenCommandLabel; // надпись "Команда открытия"
    @FXML
    private Label linuxMoveToTrashCommandLabel; // надпись "Команда перемещения в корзину"
    @FXML
    private TextField moveToTrashTextField; // поле ввода команды для перемещеняи в корзину
    @FXML
    private Label developersSettingsTitle; // заголовок раздела "Для разработчиков"
    @FXML
    private Label loggerLevelsLabel; // надпись "Уровни логгирования"
    @FXML
    private ComboBox<String> loggerLevelsCombobox; // комбобокс с уровнями логгирования
    @FXML
    private Label loggerFilePathLabel; // надпись "Путь к файлу с логами"
    @FXML
    private TextField loggerFilePathTextField; // поле ввода пути к файлу с логами

    private Stage dialogStage; // диалог настроек. Нужно сохранить диалог здесь, чтобы работала кнопка "Отменить"
    private SettingsManager settingsManager;
    private LanguageManager languageManager;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        EventBus.subscribe(LocaleChangedEvent.class, this, event -> updateText());

        localeBox.setCellFactory(lv -> new ListCell<Language>() {
            @Override
            protected void updateItem(Language lang, boolean empty)
            {
                super.updateItem(lang, empty);

                if (empty || lang == null)
                {
                    setText(null);
                    setGraphic(null);
                }
                else
                {
                    setText(lang.displayName());
                    ImageView flag = new ImageView(ResourceHandler.getIcon(IconSize.SMALL, lang.flagPath()));
                    setGraphic(flag);
                }
            }
        });
    
        saveButton.setOnAction(event -> onSaveButtonClick());
        applyButton.setOnAction(event -> onApplyButtonClicked());
        cancelButton.setOnAction(event -> onCancelButtonClicked());
    }

    /**
     * Инициализация контроллера и подготовка его к работе
     * @param stage диалоговое окно
     * @param settingsManager менеджер настроек
     * @param languageManager менеджер языка
     */
    public void init(Stage stage, SettingsManager settingsManager, LanguageManager languageManager)
    {
        dialogStage = stage;
        this.settingsManager = settingsManager;
        this.languageManager = languageManager;

        localeBox.setItems(FXCollections.observableArrayList(this.languageManager.getAvailableLanguages()));
        localeBox.setValue(this.languageManager.getCurrentLanguage());

        loggerLevelsCombobox.setValue(getSettings().loggerSettings.level);
        loggerFilePathTextField.setText(getSettings().loggerSettings.path);

        if (OSType.is(OSType.LINUX))
        {
            configureLinuxControls();
        }
        else
            setLinuxControlsVisible(false);

        settingsManager.beginEdit();
    }

    /**
     * Реакция на нажатие кнопки "Сохранить"
     * */
    private void onSaveButtonClick()
    {
        // применяем изменения
        onApplyButtonClicked();
        
        settingsManager.commitEdit();

        // в конце просто закрываем настройки
        onCancelButtonClicked();
    }

    /**
     * Реакция на нажатие кнопки "Применить"
     * */
    private void onApplyButtonClicked()
    {
        SettingsData settings = getSettings();

        // сохраняем локаль
        Language value = localeBox.getValue();
        settings.locale = value.code();
        languageManager.setCurrentLanguage(value);

        // сохраняем настройки логгера
        String loggerLevel = loggerLevelsCombobox.getValue();
        String loggerFilePath = loggerFilePathTextField.getText();
        // если уровень логгирования или путь к файлу изменились, необходимо перенастроить глобальный логгер
        // для дочерних логгеров эти настройки применятся автоматически, т.к. они забирают их у главного
        if (!settings.loggerSettings.level.equals(loggerLevel) || !settings.loggerSettings.path.equals(loggerFilePath))
        {
            settings.loggerSettings.level = loggerLevel;
            LoggerHelper.initGlobalLogger(settings.loggerSettings);
        }

        // сохраняем настройки Linux
        if (OSType.is(OSType.LINUX))
        {
            // сохраняем используемый терминал и команду открытия
            String linuxTerminal = terminalTextField.getText();
            String linuxOpenCommand = openCommandTextField.getText();
            
            settings.linuxCommands.console = linuxTerminal;
            settings.linuxCommands.open = linuxOpenCommand;
        }
    }

    /**
     * Реакция на нажатие кнопки "Отменить"
     * */
    private void onCancelButtonClicked()
    {
        if (dialogStage != null)
            dialogStage.close();
        EventBus.unsubscribe(this);
        settingsManager.rollbackEdit();
        // пересохраняем текущую локаль, чтобы сбросить изменения
        languageManager.setCurrentLanguage(settingsManager.getSettings().settings.locale);
    }

    @Override
    public void updateText()
    {
        languageLabel.setText(languageManager.getString(StringKeys.SETTINGS_LANGUAGE_LABEL));
        saveButton.setText(languageManager.getString(StringKeys.SETTINGS_BUTTON_SAVE));
        applyButton.setText(languageManager.getString(StringKeys.SETTINGS_BUTTON_APPLY));
        cancelButton.setText(languageManager.getString(StringKeys.SETTINGS_BUTTON_CANCEL));
        languageSettingsTitle.setText(languageManager.getString(StringKeys.SETTINGS_LANGUAGE_TITLE));
        linuxSettingsTitle.setText(languageManager.getString(StringKeys.SETTINGS_LINUX_TITLE));
        linuxUsedTerminalLabel.setText(languageManager.getString(StringKeys.SETTINGS_LINUX_USED_TERMINAL));
        linuxOpenCommandLabel.setText(languageManager.getString(StringKeys.SETTINGS_LINUX_OPEN_COMMAND));
        linuxMoveToTrashCommandLabel.setText(languageManager.getString(StringKeys.SETTINGS_LINUX_MOVE_TO_TRASH_COMMAND));
        developersSettingsTitle.setText(languageManager.getString(StringKeys.SETTINGS_FOR_DEVELOPERS_TITLE));
        loggerLevelsLabel.setText(languageManager.getString(StringKeys.SETTINGS_LOGGER_LEVELS_LABEL));
        loggerFilePathLabel.setText(languageManager.getString(StringKeys.SETTINGS_LOGGER_FILE_PATH_LABEL));
    }

    // Приватные методы

    /**
     * Выставить видимость для элементов управления настроек Linux
     * @param visible флаг видимости
     **/
    private void setLinuxControlsVisible(boolean visible)
    {
        linuxSettingsSeparator.setVisible(visible);
        linuxSettings.setVisible(visible);
    }

    /**
     * Настроить элементы управления настроек Linux
     **/
    private void configureLinuxControls()
    {
        SettingsData settings = getSettings();
        terminalTextField.setText(settings.linuxCommands.console);
        openCommandTextField.setText(settings.linuxCommands.open);
        moveToTrashTextField.setText(settings.linuxCommands.moveToTrash);
    }

    /**
     * Получить настройки приложения
     * @return настройки приложения
     **/
    private SettingsData getSettings()
    {
        return settingsManager.getSettings().settings;
    }
}
