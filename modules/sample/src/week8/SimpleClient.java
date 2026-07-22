package week8;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class SimpleClient {

    private static final int PORT = 27931;
    private static final String HOST = "localhost";
    private static final int TIMEOUT_MS = 5000;

    public static void main(String[] args) {
        System.out.println("[客户端] 尝试连接 " + HOST + ":" + PORT + " ...");

        try (Socket socket = new Socket()) {
            socket.connect(new java.net.InetSocketAddress(HOST, PORT), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS);

            System.out.println("[客户端] 连接成功！远程地址："
                    + socket.getRemoteSocketAddress());

            PrintWriter out = new PrintWriter(
                    socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));

            String message = "Hello from SimpleClient!";
            System.out.println("[客户端] 发送消息：" + message);
            out.println(message);

            try {
                String response = in.readLine();
                if (response != null) {
                    System.out.println("[客户端] 收到响应：" + response);
                } else {
                    System.out.println("[客户端] 服务端关闭了连接，无响应。");
                }
            } catch (SocketTimeoutException e) {
                System.out.println("[客户端] 等待响应超时，但消息可能已送达。");
            }

        } catch (java.net.ConnectException e) {
            System.out.println("[客户端] 连接失败："
                    + e.getMessage());
            System.out.println("[客户端] 请确认 rcrs-server 的 Kernel 已启动并在监听端口 "
                    + PORT + "。");
        } catch (IOException e) {
            System.out.println("[客户端] I/O 异常：" + e.getMessage());
        }

        System.out.println("[客户端] 关闭连接，程序退出。");
    }
}
