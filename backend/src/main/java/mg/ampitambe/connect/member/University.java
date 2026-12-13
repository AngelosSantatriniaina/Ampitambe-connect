package mg.ampitambe.connect.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "universities")
public class University {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String city;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected University() {}

    public University(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }
}
