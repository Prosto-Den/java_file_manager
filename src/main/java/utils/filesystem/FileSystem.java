package utils.filesystem;

import java.util.List;
import java.io.File;
import java.io.IOException;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;
import java.util.Deque;
import java.util.ArrayDeque;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.DirectoryStream;

import app.AppContext;
import events.EventBus;
import events.PathChangedEvent;

import models.StringKeys;
import utils.i18n.LanguageManager;
import utils.logger.CustomLogger;
import utils.Pair;

/**
 * Класс для работы с файловой системой
 * */
public final class FileSystem
{   
    // Абсолютный путь к текущей директории
    private Path currentPath;
    private UUID id;

    // история перемещений пользователя
    // TODO добавить настройки с количеством файлов в истории
    private Deque<Path> backStack;
    private Deque<Path> forwardStack;

    private final CustomLogger logger = new CustomLogger(FileSystem.class.getName());

    /**
     * Общий интерфейс для операций над файлами
     * Transfer
     */
    private static interface Transfer
    {
        /**
         * Выполнить операцию
         * @param source файл источник (откуда производится операция)
         * @param dest файл назначения (куда производится операция)
         */
        void execute(Path source, Path dest);
    }

    /**
     * Конструктор по умолчанию. После создания будет указывать на корень системы
     * (C:\ у Windows и / у Linux)
     * */
    public FileSystem(UUID id)
    {
        this.id = id;
        currentPath = FileSystemUtils.getDefaultPath();
        backStack = new ArrayDeque<>();
        forwardStack = new ArrayDeque<>();
    }

    /**
     * Конструктор с передачей пути, на который объект будет указывать после создания.
     * Если директории по такому пути не существует, будет указывать на корень (C:\ для Windows и / для Linux)
     * */
    public FileSystem(Path path, UUID id)
    {
        this.id = id;
        currentPath = FileSystemUtils.isDir(path) ? path : FileSystemUtils.getDefaultPath();
        backStack = new ArrayDeque<>();
        forwardStack = new ArrayDeque<>();
    }

    /**
     * Выдать всё содержимое текущей директории
     * @param asNames если true, выдаст имена файлов, содержащихся в текущей директории.
     *                Если false - выдаст их абсолютные пути
     * @return Список с файлами, содержащимися внутри текущей директории
     * */
    public List<Path> listCurrentPath(boolean asNames)
    {
        return FileSystemUtils.listDirectory(currentPath, asNames);
    }

    /**
     * Построить путь до файла. Путь строится путём конкатенации текущего пути с переданным именем файла
     * (с добавлением разделителя между ними). Не проверяет, существует ли файл по этому пути на самом деле
     * @param fileName имя файла в виде строки
     * @return Путь к файлу
     * */
    public Path buildPath(String fileName)
    {
        return currentPath.resolve(fileName);
    }

    /**
     * Построить путь до файла. Путь строится путём конкатенации текущего пути с переданным именем файла
     * (с добавлением разделителя между ними). Не проверяет, существует ли файл по этому пути на самом деле
     * @param fileName имя файла в виде объекта Path
     * @return Путь к файлу
     * */
    public Path buildPath(Path fileName)
    {
        return currentPath.resolve(fileName);
    }

    /**
     * Сменить текущую директорию
     * */
    public void setCurrentPath(Path path)
    {
        logger.info("Смена директории для ФС с id: " + id.toString());
        backStack.push(currentPath);
        // TODO размер истории вынести в настройки
        if (backStack.size() >= 10)
            backStack.removeLast();

        if (!forwardStack.isEmpty())
        {
            Path valueFromForwardStack = forwardStack.pop();
            if (!valueFromForwardStack.equals(path))
                forwardStack.clear();
        }

        changeCurrentPath(path);
    }

    /**
     * Выдать текущую директорию
     * @return текущая директория, на которую указывает объект
     * */
    public Path getCurrentPath() { return currentPath; }

    public Path getCurrentDirName()
    {
        Path fileName = getCurrentPath().getFileName();
        if (fileName != null)
            return fileName;
        return getCurrentPath();
    }

    /**
     * Является ли текущая директория корнем системы?
     * */
    public boolean isCurrentPathRoot()
    {
        Pattern pattern = Pattern.compile("^([A-Z]:\\\\|/)$", Pattern.CASE_INSENSITIVE);
        return pattern.matcher(currentPath.toString()).matches();
    }

    /**
     * Пойти вперёд по файловому дереву. Строится путь текущая директория + переданное имя файла, затем
     * текущая директория заменяется на полученную. Не проверяет, существует ли полученный путь на самом деле
     * */
    public void goDownTree(String filename)
    {
        setCurrentPath(buildPath(filename));
    }

    /**
     * Пойти назад по файловому дереву. Получает родительскую директорию для текущей,
     * и заменяет текущую директорию на неё
     * */
    public void goUpTree()
    {
        setCurrentPath(currentPath.getParent());
    }

    /**
     * Получить родительскую директорию для текущей директории
     * @return Абсолютный путь до родительской директории
     * */
    public Path getParentDir()
    {
        return currentPath.getParent();
    }

    /**
     * Пуста ли история перемещений пользователя "назад"?
     * @return true, если пуста, иначе false
     */
    public boolean isBackStackEmpty()
    {
        return backStack.isEmpty();
    }

    /**
     * Пуста ли история перемещений пользователя "вперёд"?
     * @return true, если пуста, иначе false
     */
    public boolean isForwardStackEmpty()
    {
        return forwardStack.isEmpty();
    }

    /**
     * Переместиться "назад" по истории
     */
    public void goBack()
    {
        if (!backStack.isEmpty())
        {
            forwardStack.push(currentPath);
            if (forwardStack.size() >= 10)
                forwardStack.removeLast();
            changeCurrentPath(backStack.pop());
        }
    }

    /**
     * Переместиться "вперёд" по истории
     */
    public void goForward()
    {
        if (!forwardStack.isEmpty())
        {
            backStack.push(currentPath);
            if (backStack.size() >= 10)
                backStack.removeLast();
            changeCurrentPath(forwardStack.pop());
        }
    }

    /**
     * Создать папку в текущей директории
     * @return объект Pair<Boolean, Path> в котором в поле first лежит результат выполнения 
     * операции (true - директория успешно создана, false - создать директорию не вышло), 
     * а в поле second - путь к директории
     */
    public Pair<Boolean, Path> createFolderInCurrentDirectory()
    {
        String folderName = AppContext.getLanguageManager().getString(StringKeys.NEW_FOLDER_NAME);
        Path path = buildPath(buildFileName(folderName, ""));
        return Pair.of(FileSystemUtils.createDir(path), path);
    }

    /**
     * Создать текстовый файл в текущей директории
     * @return объект Pair<Boolean, Path> в котором в полеп first лежит результат выполнения 
     * операции (true - файл успешно создан, false - создать файл не вышло), а в поле second - путь к файлу
     */
    public Pair<Boolean, Path> createTextFileInCurrentDirectory()
    {
        String fileName = AppContext.getLanguageManager().getString(StringKeys.NEW_TEXT_FILE_NAME);
        Path path = buildPath(buildFileName(fileName, ".txt"));
        return Pair.of(FileSystemUtils.createFile(path), path);
    }

    /**
     * Переименовать файл
     * @param oldFileName старое имя файла
     * @param newFileName новое имя файла
     * @return true, если файл удалось переименовать, иначе false
     */
    public boolean renameFile(String oldFileName, String newFileName)
    {
        return FileSystemUtils.renameFile(buildPath(oldFileName), newFileName);
    }

    /**
     * Переместить файлы в текущую директорию
     * @param files файлы для перемещения
     */
    public void moveInto(List<File> files)
    {
        transferFiles(files, new Transfer() {
            @Override
            public void execute(Path source, Path dest)
            {
                logger.info("Перемещение файлов из {0} в {1}", source.toString(), dest.toString());
                FileSystemUtils.moveFile(source, dest);
            }
        });
    }

    /**
     * Скопирвоать файлы в текущую директорию
     * @param files файлы для копирования
     */
    public void copyInto(List<File> files)
    {
        transferFiles(files, new Transfer(){
            @Override
            public void execute(Path source, Path dest)
            {
                FileSystemUtils.copyFile(source, dest);
            }
        });
    }

    // Приватные методы

    private void transferFiles(List<File> files, Transfer command)
    {
        for (File file : files)
        {
            Path dest = buildPath(file.getName());
            if (file.isDirectory() && !FileSystemUtils.isExist(dest))
                try
                {
                    Files.createDirectories(dest);
                }
                catch (IOException ex)
                {
                    logger.error("Не удалось создать папку назначения {0}", ex.getMessage());
                    return;
                }
            command.execute(file.toPath(), dest);
        }
    }

    /**
     * Сменить текущую директории и отправить событие об этом
     * @param newPath новый путь, на который будет указывать файловая система
     */
    private void changeCurrentPath(Path newPath)
    {
        currentPath = newPath;
        logger.info("Теперь ФС {0} указывает на: {1}", id.toString(), newPath.toString());
        FileSystemController.updateWatcher(id);
        EventBus.publish(new PathChangedEvent(id));
    }

    /**
     * Построить имя для создаваемого файла/папки
     * @param fileName имя файла/папки
     * @param fileFormat формат файла (для папки передать пустую строку)
     * @return имя нового файла/папки
     */
    private String buildFileName(String fileName, String fileFormat)
    {
        LanguageManager langManager = AppContext.getLanguageManager();
        Set<Integer> usedIndices = new HashSet<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentPath))
        {
            Pattern pattern = Pattern.compile(langManager.getString(StringKeys.PATTERN_NEW_FILE,
                Pattern.quote(fileName),
                Pattern.quote(fileFormat)));

            stream.forEach(path -> {
                Matcher matcher = pattern.matcher(path.getFileName().toString());
                if (matcher.matches())
                {
                    String group = matcher.group(1);
                    usedIndices.add(group == null ? 0 : Integer.parseInt(group));
                }
            });
        }
        catch (IOException ex)
        {
            logger.error("Не удалось создать поток чтения директории: ", ex.getMessage());
            return fileName;
        }
        
        String result = fileName;

        if (usedIndices.contains(0))
        {
            int nextIndex = 1;
            while (usedIndices.contains(nextIndex))
                nextIndex++;
            result = fileName + " (" + nextIndex + ")";
        }
        
        if (!fileFormat.isEmpty())
            result += fileFormat;
        
        return result;
    }
}
