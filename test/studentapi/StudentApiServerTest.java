package studentapi;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StudentApiServerTest {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static int assertions;

    public static void main(String[] args) throws Exception {
        Path studentFile = Files.createTempFile("student-api-test", ".json");
        ExecutorService executor = Executors.newFixedThreadPool(2);
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        try {
            String students = "[{\"id\":1001,\"name\":\"Alice\"}]";
            Files.writeString(studentFile, students, StandardCharsets.UTF_8);
            StudentApiServer.STUDENT_FILE = studentFile.toString();

            server.createContext("/", new StudentApiServer.HelpHandler());
            server.createContext("/students", new StudentApiServer.StudentHandler());
            server.setExecutor(executor);
            server.start();

            URI studentsUri = URI.create(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/students");

            testHelpEndpoint(studentsUri);
            testGetStudents(studentsUri, students);
            testPostStudent(studentsUri);
            testUnsupportedMethod(studentsUri);
            testMissingStudentFile(studentsUri, studentFile);

            System.out.println("Passed " + assertions + " assertions.");
        } finally {
            server.stop(0);
            executor.shutdownNow();
            Files.deleteIfExists(studentFile);
        }
    }

    private static void testHelpEndpoint(URI studentsUri) throws IOException, InterruptedException {
        HttpResponse<String> response = CLIENT.send(
                HttpRequest.newBuilder(studentsUri.resolve("/")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode(), "help endpoint status");
        assertStartsWith("text/html", response.headers().firstValue("Content-Type").orElse(""),
                "help endpoint content type");
        assertContains(response.body(), "GET /students", "help endpoint GET documentation");
        assertContains(response.body(), "POST /students", "help endpoint POST documentation");
    }

    private static void testGetStudents(URI studentsUri, String expectedStudents)
            throws IOException, InterruptedException {
        HttpResponse<String> response = CLIENT.send(
                HttpRequest.newBuilder(studentsUri).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode(), "GET /students status");
        assertStartsWith("application/json",
                response.headers().firstValue("Content-Type").orElse(""),
                "GET /students content type");
        assertEquals(expectedStudents, response.body(), "GET /students body");
    }

    private static void testPostStudent(URI studentsUri) throws IOException, InterruptedException {
        HttpResponse<String> response = CLIENT.send(
                HttpRequest.newBuilder(studentsUri)
                        .POST(HttpRequest.BodyPublishers.ofString("Test Student"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode(), "POST /students status");
        assertStartsWith("application/json",
                response.headers().firstValue("Content-Type").orElse(""),
                "POST /students content type");

        Matcher matcher = Pattern.compile("\\{\"id\":(\\d+),\"name\":\"Test Student\"\\}")
                .matcher(response.body());
        assertTrue(matcher.matches(), "POST /students returns the generated student as JSON");
        int id = Integer.parseInt(matcher.group(1));
        assertTrue(id >= 0 && id < 10000, "POST /students returns an ID in the supported range");
    }

    private static void testUnsupportedMethod(URI studentsUri)
            throws IOException, InterruptedException {
        HttpResponse<String> response = CLIENT.send(
                HttpRequest.newBuilder(studentsUri)
                        .method("PUT", HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(405, response.statusCode(), "unsupported method status");
        assertEquals("Method Not Allowed", response.body(), "unsupported method response");
    }

    private static void testMissingStudentFile(URI studentsUri, Path studentFile)
            throws IOException, InterruptedException {
        Files.delete(studentFile);

        HttpResponse<String> response = CLIENT.send(
                HttpRequest.newBuilder(studentsUri).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(500, response.statusCode(), "GET /students with missing file status");
        assertEquals("{\"error\":\"students.json not found\"}", response.body(),
                "GET /students with missing file response");
    }

    private static void assertEquals(Object expected, Object actual, String description) {
        assertions++;
        if (!expected.equals(actual)) {
            throw new AssertionError(description + ": expected <" + expected + "> but was <"
                    + actual + ">");
        }
    }

    private static void assertStartsWith(String expectedPrefix, String actual, String description) {
        assertions++;
        if (!actual.startsWith(expectedPrefix)) {
            throw new AssertionError(description + ": expected prefix <" + expectedPrefix
                    + "> but was <" + actual + ">");
        }
    }

    private static void assertContains(String actual, String expectedSubstring, String description) {
        assertions++;
        if (!actual.contains(expectedSubstring)) {
            throw new AssertionError(description + ": expected <" + actual
                    + "> to contain <" + expectedSubstring + ">");
        }
    }

    private static void assertTrue(boolean condition, String description) {
        assertions++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
