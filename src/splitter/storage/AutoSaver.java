package splitter.storage;

public class AutoSaver extends Thread {

    private Runnable saveTask;
    private long intervalMillis;
    private volatile boolean running;

    public AutoSaver(Runnable saveTask, long intervalMillis) {
        this.saveTask = saveTask;
        this.intervalMillis = intervalMillis;
        this.running = true;
        setDaemon(true);
        setName("AutoSaver");
    }

    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(intervalMillis);
                saveTask.run();
            } catch (InterruptedException e) {
                running = false;
            }
        }
    }

    public void stopSaving() {
        running = false;
        interrupt();
    }
}
