
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class WebServer {

    private static InventoryManager inventory = new InventoryManager();
    private static final Path DATA_FILE =
            Paths.get("data", "SmartStock_Retail_Inventory_Dataset.csv");

    public static void main(String[] args) throws Exception {

        loadProducts();

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);

        server.createContext("/api/products", exchange -> {
            if (!exchange.getRequestMethod().equals("GET")) {
                send(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            send(exchange, 200, productsJson());
        });

        server.createContext("/api/add", exchange -> {
            try {
                Map<String, String> form = readForm(exchange);

                Product p = new Product(
                    form.get("name"),
                    form.get("sku"),
                    form.get("category"),
                    Double.parseDouble(form.get("price")),
                    Integer.parseInt(form.get("quantity"))
                );

                if (p.getName().isBlank() ||
                    p.getSku().isBlank() ||
                    p.getPrice() <= 0 ||
                    p.getQuantity() < 0) {
                    throw new IllegalArgumentException("Invalid product details");
                }

                inventory.addProduct(p);
                saveProducts();

                send(exchange, 200, "{\"message\":\"Product added successfully\"}");

            } catch (Exception e) {
                send(exchange, 400, errorJson(e.getMessage()));
            }
        });

        server.createContext("/api/update", exchange -> {
            try {
                Map<String, String> form = readForm(exchange);

                inventory.updateQuantity(
                    form.get("sku"),
                    Integer.parseInt(form.get("quantity"))
                );

                saveProducts();
                send(exchange, 200, "{\"message\":\"Stock updated successfully\"}");

            } catch (Exception e) {
                send(exchange, 400, errorJson(e.getMessage()));
            }
        });

        server.createContext("/api/sell", exchange -> {
            try {
                Map<String, String> form = readForm(exchange);

                inventory.sellProduct(
                    form.get("sku"),
                    Integer.parseInt(form.get("quantity"))
                );

                saveProducts();
                send(exchange, 200, "{\"message\":\"Product sold successfully\"}");

            } catch (Exception e) {
                send(exchange, 400, errorJson(e.getMessage()));
            }
        });

        server.createContext("/", exchange -> {
            try {
                Path publicDir = Paths.get("public").toAbsolutePath().normalize();
                String requested = exchange.getRequestURI().getPath();

                if (requested.equals("/")) {
                    requested = "/index.html";
                }

                Path file = publicDir.resolve(
                    requested.substring(1)).normalize();

                if (!file.startsWith(publicDir) || !Files.isRegularFile(file)) {
                    send(exchange, 404, "Page not found");
                    return;
                }

                byte[] content = Files.readAllBytes(file);
                String type = file.toString().endsWith(".css")
                    ? "text/css"
                    : file.toString().endsWith(".js")
                    ? "application/javascript"
                    : "text/html";

                exchange.getResponseHeaders().set(
                    "Content-Type", type + "; charset=UTF-8");
                exchange.sendResponseHeaders(200, content.length);
                exchange.getResponseBody().write(content);
                exchange.close();

            } catch (Exception e) {
                send(exchange, 500, "Server error");
            }
        });

        server.start();

        System.out.println("================================");
        System.out.println("     SMARTSTOCK WEB SERVER");
        System.out.println("================================");
        System.out.println("Website: http://localhost:8080");
        System.out.println("Server is running...");
    }

    private static Map<String, String> readForm(HttpExchange exchange)
            throws IOException {

        String body = new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );

        Map<String, String> values = new HashMap<>();

        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);

            if (parts.length == 2) {
                values.put(
                    URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                );
            }
        }

        return values;
    }

    private static void loadProducts() throws IOException {

        if (!Files.exists(DATA_FILE)) {
            return;
        }

        List<String> lines = Files.readAllLines(DATA_FILE);

        for (int i = 1; i < lines.size(); i++) {
            String[] row = lines.get(i).split(",", -1);

            if (row.length == 5) {
                try {
                    inventory.addProduct(new Product(
                        row[0], row[1], row[2],
                        Double.parseDouble(row[3]),
                        Integer.parseInt(row[4])
                    ));
                } catch (Exception e) {
                    System.out.println("Skipped invalid row: " + i);
                }
            }
        }
    }

    private static void saveProducts() throws IOException {

        Files.createDirectories(DATA_FILE.getParent());

        StringBuilder csv = new StringBuilder();
        csv.append("name,sku,category,price,quantity\n");

        for (Product p : inventory.getAllProducts()) {
            csv.append(p.getName()).append(",")
               .append(p.getSku()).append(",")
               .append(p.getCategory()).append(",")
               .append(p.getPrice()).append(",")
               .append(p.getQuantity()).append("\n");
        }

        Files.writeString(DATA_FILE, csv.toString());
    }

    private static String productsJson() {

        StringBuilder json = new StringBuilder("[");
        boolean first = true;

        for (Product p : inventory.getAllProducts()) {
            if (!first) json.append(",");
            first = false;

            json.append("{")
                .append("\"name\":\"").append(escape(p.getName())).append("\",")
                .append("\"sku\":\"").append(escape(p.getSku())).append("\",")
                .append("\"category\":\"").append(escape(p.getCategory())).append("\",")
                .append("\"price\":").append(p.getPrice()).append(",")
                .append("\"quantity\":").append(p.getQuantity())
                .append("}");
        }

        return json.append("]").toString();
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n");
    }

    private static String errorJson(String message) {
        return "{\"error\":\"" + escape(message == null ? "Unknown error" : message) + "\"}";
    }

    private static void send(
            HttpExchange exchange, int status, String response)
            throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
