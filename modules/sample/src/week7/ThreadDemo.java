package week7;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ThreadDemo {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) throws InterruptedException {
        Thread[] threads = new Thread[3];

        threads[0] = new WorkerThread("Thread-Alpha");
        threads[1] = new WorkerThread("Thread-Beta");
        threads[2] = new WorkerThread("Thread-Gamma");

        for (Thread t : threads) {
            t.start();
        }

        for (Thread t : threads) {
            t.join();
        }

        System.out.println("[主线程] 所有子线程已结束，程序退出。");
    }

    private static class WorkerThread extends Thread {
        private final String name;

        WorkerThread(String name) {
            this.name = name;
        }

        @Override
        public void run() {
            String now = LocalDateTime.now().format(FORMATTER);
            System.out.println("[" + name + "] 运行中，当前时间：" + now);
        }
    }
}
