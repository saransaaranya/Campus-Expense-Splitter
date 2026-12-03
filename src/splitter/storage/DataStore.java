package splitter.storage;

import java.io.IOException;

import splitter.model.AppData;

public interface DataStore {

    void save(AppData data) throws IOException;

    AppData load() throws IOException, ClassNotFoundException;
}
