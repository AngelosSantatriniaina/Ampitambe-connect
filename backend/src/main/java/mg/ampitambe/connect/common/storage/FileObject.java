package mg.ampitambe.connect.common.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Enregistrement de chaque fichier stocké : sert au calcul du quota et aux purges, sans interroger le fournisseur. */
@Entity
@Table(name = "file_objects")
public class FileObject {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String storageKey;

    private UUID ownerId;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private String mimeType;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant deletedAt;

    protected FileObject() {}

    public FileObject(UUID id, String storageKey, UUID ownerId, String category, long sizeBytes, String mimeType) {
        this.id = id;
        this.storageKey = storageKey;
        this.ownerId = ownerId;
        this.category = category;
        this.sizeBytes = sizeBytes;
        this.mimeType = mimeType;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }
}
