package events;

import java.util.UUID;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;


/**
 * Событие изменений в директории. Присылается, если в текущей директории произошли какие-то изменения
 * Можно указать имя файла, с которым были связаны изменения
 * FileSystemChanged
 */
public final class FileSystemChanged 
{
    private final UUID fileSystemId;
    private final Path filename;

    public FileSystemChanged(UUID fileSystemId, Path filename)
    {
        this.fileSystemId = fileSystemId;
        this.filename = filename;
    }

    /**
     * Получить идентификатор файловой системы, в которой произошли изменения
     * @return идентификатор файловой системы
     */
    @NotNull 
    public UUID getFileSystemId() { return fileSystemId; }

    /**
     * Получить имя файла, на который были направлены изменения
     * @return имя файла
     */
    @Nullable 
    public Path getFilename() { return filename; }
}
