package splitter.storage;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class InstanceLock {

    private File lockFile;
    private File portFile;
    private FileLock lock;
    private ServerSocket server;

    public InstanceLock(File folder) {
        folder.mkdirs();
        this.lockFile = new File(folder, "app.lock");
        this.portFile = new File(folder, "app.port");
    }

    public boolean acquire() {
        try {
            @SuppressWarnings("resource")
            FileChannel channel = new RandomAccessFile(lockFile, "rw").getChannel();
            lock = channel.tryLock();
            return lock != null;
        } catch (Exception e) {
            return true;
        }
    }

    public void listen(final Runnable onShow) {
        try {
            server = new ServerSocket(0, 5, InetAddress.getLoopbackAddress());
            Files.write(portFile.toPath(), String.valueOf(server.getLocalPort()).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return;
        }
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                while (!server.isClosed()) {
                    try (Socket s = server.accept();
                            BufferedReader in = new BufferedReader(
                                    new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))) {
                        if ("SHOW".equals(in.readLine())) {
                            onShow.run();
                        }
                    } catch (Exception e) {
                        return;
                    }
                }
            }
        }, "InstanceListener");
        t.setDaemon(true);
        t.start();
    }

    public boolean signalRunningCopy() {
        try {
            String text = new String(Files.readAllBytes(portFile.toPath()), StandardCharsets.UTF_8).trim();
            int port = Integer.parseInt(text);
            try (Socket s = new Socket(InetAddress.getLoopbackAddress(), port)) {
                OutputStream out = s.getOutputStream();
                out.write("SHOW\n".getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
