let allProducts = [];

const productTable = document.getElementById("productTable");
const searchInput = document.getElementById("searchInput");
const productForm = document.getElementById("productForm");

function escapeHTML(value) {
    return String(value).replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[char]);
}

async function refreshInventory() {
    try {
        const response = await fetch("/api/products");

        if (!response.ok) {
            throw new Error("Unable to load products");
        }

        allProducts = await response.json();

        displayProducts(allProducts);
        updateDashboard(allProducts);
        displayAlerts(allProducts);

    } catch (error) {
        console.error(error);
        productTable.innerHTML =
            '<tr><td colspan="7">Unable to load inventory. Check server.</td></tr>';
    }
}

function displayProducts(products) {
    if (products.length === 0) {
        productTable.innerHTML =
            '<tr><td colspan="7">No products found.</td></tr>';
        return;
    }

    productTable.innerHTML = products.map(product => {
        const quantity = Number(product.quantity);

        let status = quantity === 0 ? "Out of Stock" :
                     quantity <= 5 ? "Low Stock" : "In Stock";

        return `
            <tr>
                <td>${escapeHTML(product.name)}</td>
                <td>${escapeHTML(product.sku)}</td>
                <td>${escapeHTML(product.category)}</td>
                <td>₹${Number(product.price).toFixed(2)}</td>
                <td>${quantity}</td>
                <td>${status}</td>
                <td>
                    <button data-action="update"
                        data-sku="${escapeHTML(product.sku)}">Update</button>

                    <button data-action="sell"
                        data-sku="${escapeHTML(product.sku)}">Sell</button>
                </td>
            </tr>
        `;
    }).join("");
}

function updateDashboard(products) {
    const totalProducts = products.length;

    const totalStock = products.reduce(
        (sum, product) => sum + Number(product.quantity), 0
    );

    const inventoryValue = products.reduce(
        (sum, product) =>
            sum + Number(product.price) * Number(product.quantity), 0
    );

    const lowStockCount = products.filter(
        product => Number(product.quantity) <= 5
    ).length;

    document.getElementById("totalProducts").textContent = totalProducts;
    document.getElementById("totalStock").textContent = totalStock;

    document.getElementById("inventoryValue").textContent =
        "₹" + inventoryValue.toFixed(2);

    document.getElementById("lowStockCount").textContent = lowStockCount;
}

function displayAlerts(products) {
    const alertList = document.getElementById("alertList");

    const lowStockProducts = products.filter(
        product => Number(product.quantity) <= 5
    );

    if (lowStockProducts.length === 0) {
        alertList.innerHTML =
            "<p>All products have sufficient stock.</p>";
        return;
    }

    alertList.innerHTML = lowStockProducts.map(product => `
        <p>
            <strong>${escapeHTML(product.name)}</strong> -
            ${Number(product.quantity) === 0
                ? "Out of stock"
                : "Only " + Number(product.quantity) + " left"}
        </p>
    `).join("");
}

// Add Product

productForm.addEventListener("submit", async event => {
    event.preventDefault();

    const formData = new FormData(productForm);
    const data = new URLSearchParams(formData);

    try {
        const response = await fetch("/api/add", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: data
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Could not add product");
        }

        alert("Product added successfully!");

        productForm.reset();
        await refreshInventory();

    } catch (error) {
        alert(error.message);
    }
});

// Search Products

searchInput.addEventListener("input", () => {
    const searchText = searchInput.value.toLowerCase();

    const filteredProducts = allProducts.filter(product =>
        product.name.toLowerCase().includes(searchText) ||
        product.sku.toLowerCase().includes(searchText) ||
        product.category.toLowerCase().includes(searchText)
    );

    displayProducts(filteredProducts);
});

// Update Stock and Sell Product

productTable.addEventListener("click", async event => {
    const button = event.target.closest("button[data-action]");

    if (!button) return;

    const sku = button.dataset.sku;
    const action = button.dataset.action;

    const product = allProducts.find(item => item.sku === sku);

    if (!product) return;

    let quantity;
    let endpoint;

    if (action === "update") {
        quantity = prompt(
            "Enter the new total stock quantity:",
            product.quantity
        );

        endpoint = "/api/update";

    } else {
        quantity = prompt("Enter quantity to sell:");
        endpoint = "/api/sell";
    }

    if (quantity === null || quantity.trim() === "") return;

    const number = Number(quantity);

    if (!Number.isInteger(number) || number < 0 ||
        (action === "sell" && number === 0)) {
        alert("Please enter a valid whole number.");
        return;
    }

    const data = new URLSearchParams({
        sku: sku,
        quantity: String(number)
    });

    try {
        const response = await fetch(endpoint, {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: data
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Operation failed");
        }

        alert(action === "sell"
            ? "Sale recorded successfully!"
            : "Stock updated successfully!");

        await refreshInventory();

    } catch (error) {
        alert(error.message);
    }
});

// Load inventory when website opens

refreshInventory();