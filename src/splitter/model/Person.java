package splitter.model;

import splitter.exception.MemberException;

public class Person extends TrackedItem {
    private static final long serialVersionUID = 1L;

    private String name;
    private boolean self;

    public Person(String name, boolean self) throws MemberException {
        this.self = self;
        setName(name);
    }

    public void setName(String name) throws MemberException {
        String cleaned = name == null ? "" : name.trim();
        if (cleaned.isEmpty() && !self) {
            throw new MemberException("Please enter a name.");
        }
        if (cleaned.length() > 30) {
            throw new MemberException("Names must be 30 characters or fewer.");
        }
        this.name = cleaned;
        touch();
    }

    public String getName() {
        return name;
    }

    public boolean isSelf() {
        return self;
    }

    public String getDisplayName() {
        if (self) {
            return name.isEmpty() ? "(You)" : name + " (You)";
        }
        return isDemo() ? name + " (Demo)" : name;
    }

    @Override
    public String getLabel() {
        return getDisplayName();
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
