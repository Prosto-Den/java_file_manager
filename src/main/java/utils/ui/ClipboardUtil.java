package utils.ui;

import java.io.File;
import java.util.ArrayList;
import java.nio.file.Path;

import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import utils.filesystem.FileSystemUtils;

import java.util.List;

/**
 * Утилитный класс для работы с буфером обмена
 */
public final class ClipboardUtil
{
    private static final Clipboard clipboard = Clipboard.getSystemClipboard();

    /**
     * Скопировать содержимое в буфер обмена
     * @param path - путь к файлу
     */
    public static void copyToClipboard(List<Path> paths)
    {
        ClipboardContent content = new ClipboardContent();
        List<File> files = new ArrayList<>();
        for (Path path : paths)
            files.add(path.toFile());

        content.putFiles(files);
        clipboard.setContent(content);
    }

    public static void copyToClipboard(String str)
    {
        ClipboardContent content = new ClipboardContent();
        content.putString(str);
        clipboard.setContent(content);
    }

    /**
     * Проверить есть ли содержимое в буфере обмена
     * @return true, если есть, иначе false
     */
    public static boolean isClipBoardEmpty()
    {
        return !clipboard.hasFiles();
    }

    public static void insert(Path path)
    {
        Clipboard clipboard = Clipboard.getSystemClipboard();

        if (clipboard.hasFiles())
        {
            for (File file : clipboard.getFiles())
            {
                Path destFile = path.resolve(file.getName());
                /* TODO добавить настройки поведения
                Копировать ли файл, если в текущей директории уже есть файл с таким именем?
                Например, добавлять в конец цифру в скобочках?
                Или ничего не делать
                 */
                FileSystemUtils.copyFile(file.toPath(), destFile);
            }
        }
    }
}
