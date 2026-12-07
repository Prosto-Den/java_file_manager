package events;

import java.util.UUID;
import java.nio.file.Path;

public class ExpectNewFileEvent 
{
    private final UUID fileSystemId;
    private final Path pathToFile;

    public ExpectNewFileEvent(UUID fileSystemId, Path path)
    {
        this.fileSystemId = fileSystemId;
        pathToFile = path;
    }

    public UUID getFileSystemId() { return fileSystemId; }
    public Path getPathToFile() { return pathToFile; }
}
