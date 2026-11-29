package mg.ampitambe.connect.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import mg.ampitambe.connect.common.storage.LocalFileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileStorageTest {

    @TempDir
    Path tmp;

    @Test
    void storesReadsAndDeletesAFile() throws Exception {
        var storage = new LocalFileStorage(tmp);
        String key = "cards/user-1/a.webp";

        storage.put(key, new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8)), "image/webp");

        assertTrue(storage.exists(key));
        try (InputStream in = storage.open(key)) {
            assertEquals("abc", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals(3, storage.usedBytes());
        assertTrue(storage.delete(key));
        assertFalse(storage.exists(key));
        assertFalse(storage.delete(key));
        assertEquals(0, storage.usedBytes());
    }

    @Test
    void rejectsKeysThatEscapeTheRoot() throws Exception {
        var storage = new LocalFileStorage(tmp);

        assertThrows(IllegalArgumentException.class, () -> storage.exists("../evil"));
        assertThrows(IllegalArgumentException.class, () -> storage.exists("a/../../evil"));
        assertThrows(IllegalArgumentException.class, () -> storage.exists("/etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> storage.exists(""));
        assertThrows(IllegalArgumentException.class, () -> storage.exists(null));
    }
}
