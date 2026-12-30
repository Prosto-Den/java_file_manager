package watchers;


import java.util.UUID;

import events.FileSystemChanged;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.WatchEvent;
import java.nio.file.ClosedWatchServiceException;

import events.EventBus;
import utils.logger.CustomLogger;


/**
 * Смотритель за директорией. Реагирует на любые изменения файлов в директории
 * FolderWatcher
 */
public class FolderWatcher implements Runnable
{
    private final UUID fileSystemId;
    private final Path directory;
    private WatchService watchService;
    private volatile boolean isRunning = true;
    private static final CustomLogger logger = new CustomLogger(FolderWatcher.class.getName());

    /**
     * Конструктор
     * @param fileSystemId идентификатор файловой системы
     * @param directory директория, за которой будет наблюдать смотритель
     */
    public FolderWatcher(UUID fileSystemId, Path directory)
    {
        this.fileSystemId = fileSystemId;
        this.directory = directory;

        try
        {
            watchService = FileSystems.getDefault().newWatchService();
            this.directory.register(this.watchService, StandardWatchEventKinds.ENTRY_CREATE, 
                                                       StandardWatchEventKinds.ENTRY_DELETE, 
                                                       StandardWatchEventKinds.ENTRY_MODIFY);
        }
        catch (IOException ex)
        {
            logger.error("Не удалось запустить наблюдение для папки: {0}", ex.toString());
            isRunning = false;
        }
    }

    /**
     * Запустить смотрителя
     * @see java.lang.Runnable#run()
     */
    @Override
    public void run()
    {
        try
        {
            while (isRunning && !Thread.currentThread().isInterrupted())
            {
                WatchKey key;
                try 
                {
                    key = watchService.take();
                }
                catch (ClosedWatchServiceException ex)
                {
                    logger.info("Сервис закрыт программно. Остановка мониторинга для: {0}", directory.toString());
                    break;
                }
                catch (InterruptedException ex)
                {
                    logger.info("Мониторинг для папки {0} прерван", directory.toString());
                    break;
                }

                for (WatchEvent<?> event : key.pollEvents())
                {
                    WatchEvent.Kind<?> kind = event.kind();

                    if (kind == StandardWatchEventKinds.OVERFLOW)
                        continue;
                    else
                    {
                        if (kind == StandardWatchEventKinds.ENTRY_CREATE)
                        {
                            Path filename = (Path) event.context();
                            EventBus.publish(new FileSystemChanged(fileSystemId, filename));
                        }
                        else
                            EventBus.publish(new FileSystemChanged(fileSystemId, null));
                    }

                    break;
                }

                if (!key.reset())
                    break;
            }
        }
        finally
        {
            cleanup();
            logger.info("[Watcher]: Поток полностью завершил работу для папки: {0}", directory.toString());
        }
    }

    /**
     * Остановить смотрителя
     */
    public void stop()
    {
        isRunning = false;
        cleanup();
    }

    // Приватные методы

    /**
     * Произвести очистку после остановки
     */
    private void cleanup()
    {
        if (watchService != null)
        {
            try
            {
                watchService.close();
            }
            catch (IOException ex)
            {
                
            }
        }
    }
}
