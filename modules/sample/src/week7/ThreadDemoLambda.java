package week7;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ThreadDemoLambda {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) throws InterruptedException {
        int threadCount = 3;
        Thread[] threads = new Thread[threadCount];

        String[] names = {"Lambda-Alpha", "Lambda-Beta", "Lambda-Gamma"};

        for (int i = 0; i < threadCount; i++) {
            String name = names[i];
            threads[i] = new Thread(() -> {
                String now = LocalDateTime.now().format(FORMATTER);
                System.out.println("[" + name + "] 运行中，当前时间：" + now);
            });
            threads[i].start();
        }

        for (Thread t : threads) {
            t.join();
        }

        System.out.println("[主线程] 所有子线程已结束，程序退出。");
    }
}
