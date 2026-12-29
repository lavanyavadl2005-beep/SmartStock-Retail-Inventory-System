
import java.util.ArrayList;

public class InventoryManager {

    private ArrayList<Product> products = new ArrayList<>();

    // Add product
    public void addProduct(Product product) {

        if (searchProduct(product.getSku()) != null) {
            throw new IllegalArgumentException(
                "SKU already exists!"
            );
        }

        products.add(product);
        System.out.println("Product added successfully!");
    }

    // View all products
    public ArrayList<Product> getAllProducts() {
        return products;
    }

    // Search product
    public Product searchProduct(String sku) {

        for (Product p : products) {
            if (p.getSku().equalsIgnoreCase(sku)) {
                return p;
            }
        }

        return null;
    }

    // Update quantity
    public void updateQuantity(String sku, int quantity) {

        Product p = searchProduct(sku);

        if (p == null) {
            throw new IllegalArgumentException("Product not found!");
        }

        if (quantity < 0) {
            throw new IllegalArgumentException(
                "Quantity cannot be negative!"
            );
        }

        p.setQuantity(quantity);
    }

    // Sell product
    public void sellProduct(String sku, int quantity)
            throws Exception {

        Product p = searchProduct(sku);

        if (p == null) {
            throw new IllegalArgumentException("Product not found!");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                "Enter valid quantity!"
            );
        }

        if (quantity > p.getQuantity()) {
            throw new Exception(
                "Insufficient stock! Available: " + p.getQuantity()
            );
        }

        p.setQuantity(p.getQuantity() - quantity);
    }

    // Low stock alert
    public ArrayList<Product> getLowStockProducts() {

        ArrayList<Product> lowStock = new ArrayList<>();

        for (Product p : products) {
            if (p.getQuantity() <= 5) {
                lowStock.add(p);
            }
        }

        return lowStock;
    }
}
