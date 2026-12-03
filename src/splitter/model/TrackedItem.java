package splitter.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

public abstract class TrackedItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private boolean demo;
    private ColorTag colorTag;
    private LocalDateTime created;
    private LocalDateTime modified;

    protected TrackedItem() {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.colorTag = ColorTag.NONE;
        this.created = LocalDateTime.now();
        this.modified = created;
    }

    public abstract String getLabel();

    public void touch() {
        modified = LocalDateTime.now();
    }

    public void copyIdentityFrom(TrackedItem other) {
        this.id = other.id;
        this.demo = other.demo;
        this.colorTag = other.colorTag;
        this.created = other.created;
        touch();
    }

    public String getId() {
        return id;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }

    public ColorTag getColorTag() {
        return colorTag;
    }

    public void setColorTag(ColorTag colorTag) {
        this.colorTag = colorTag == null ? ColorTag.NONE : colorTag;
        touch();
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public LocalDateTime getModified() {
        return modified;
    }
}
