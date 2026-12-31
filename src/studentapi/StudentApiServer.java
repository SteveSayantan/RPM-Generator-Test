package studentapi;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;
import java.util.concurrent.Executors;

public class StudentApiServer {

    static Random random = new Random();
    static String STUDENT_FILE;

    public static void main(String[] args) throws Exception {

        if (args.length == 0) {
            System.err.println("Student file path not provided. Usage: java -jar student-api.jar <student_file> <port>");
            System.exit(1);
        }

        STUDENT_FILE = args[0];

        int port = 5000;

        if (args.length >= 2) {
            port = Integer.parseInt(args[1]);
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", new HelpHandler());
        server.createContext("/students", new StudentHandler());

        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();

        System.out.println("Student API running on port " + port);
    }

    static class HelpHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            String html =
                    "<html>" +
                    "<h1>Student API</h1>" +
                    "<p>Available endpoints:</p>" +
                    "<ul>" +
                    "<li>GET /students - list all students</li>" +
                    "<li>POST /students - create a fake student</li>" +
                    "</ul>" +
                    "</html>";

            sendResponse(exchange, 200, html, "text/html");
        }
    }

    static class StudentHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            String method = exchange.getRequestMethod();

            if (method.equalsIgnoreCase("GET")) {
                handleGet(exchange);
            }
            else if (method.equalsIgnoreCase("POST")) {
                handlePost(exchange);
            }
            else {
                sendResponse(exchange, 405, "Method Not Allowed", "text/plain");
            }
        }

        private void handleGet(HttpExchange exchange) throws IOException {

            File file = new File(STUDENT_FILE);

            if (!file.exists()) {
                sendResponse(exchange, 500,
                        "{\"error\":\"students.json not found\"}",
                        "application/json");
                return;
            }

            String json = Files.readString(Paths.get(STUDENT_FILE));

            sendResponse(exchange, 200, json, "application/json");
        }

        private void handlePost(HttpExchange exchange) throws IOException {

            InputStream body = exchange.getRequestBody();
            String name = new String(body.readAllBytes(), StandardCharsets.UTF_8).trim();

            int id = random.nextInt(10000);

            String response = "{\"id\":" + id + ",\"name\":\"" + name + "\"}";

            sendResponse(exchange, 201, response, "application/json");
        }
    }

    static void sendResponse(HttpExchange exchange, int status, String response, String type) throws IOException {

        exchange.getResponseHeaders().add("Content-Type", type);

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, bytes.length);

        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }
}