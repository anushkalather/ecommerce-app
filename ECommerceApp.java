import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.*;

class User {
    String username, password;

    User(String username, String password) {
        this.username = username;
        this.password = password;
    }
}

class Product {
    int id;
    String name;
    double price;

    Product(int id, String name, double price) {
        this.id = id;
        this.name = name;
        this.price = price;
    }

    public String toString() {
        return id + ". " + name + " - Rs." + price;
    }
}

public class ECommerceApp {
    private JFrame frame;
    private CardLayout cardLayout;
    private JPanel mainPanel;

    private java.util.List<Product> products = new ArrayList<>();
    private java.util.List<Product> cart = new ArrayList<>();

    public ECommerceApp() {
        frame = new JFrame("E-Commerce App");
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        initializeDatabase();  // DB setup
        loadProductsFromDB();  // JDBC fetch

        mainPanel.add(loginPanel(), "login");
        mainPanel.add(productPanel(), "products");
        mainPanel.add(cartPanel(), "cart");

        frame.add(mainPanel);
        frame.setSize(400, 400);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }

    // ✅ Connect to MySQL
    private Connection connectDB() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/ecommerce_db", // Update DB name if needed
                "your_username",                             // Your MySQL username
                "your_password"                              // Your MySQL password
            );
        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "DB Connection Failed: " + e.getMessage());
            return null;
        }
    }

    // ✅ Create tables and insert default data if not present
    private void initializeDatabase() {
        Connection conn = null;
        Statement stmt = null;

        try {
            conn = connectDB();
            if (conn == null) return;

            stmt = conn.createStatement();

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS users (username VARCHAR(50) PRIMARY KEY, password VARCHAR(100))");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS products (id INT PRIMARY KEY, name VARCHAR(100), price DOUBLE)");

            stmt.executeUpdate("INSERT IGNORE INTO users VALUES ('project', '1234567')");
            stmt.executeUpdate("INSERT IGNORE INTO products (id, name, price) VALUES (1, 'Laptop', 50000), (2, 'Mobile', 15000), (3, 'Headphones', 2000)");

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Database initialization error: " + e.getMessage());
        } finally {
            try {
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void loadProductsFromDB() {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;

        try {
            conn = connectDB();
            if (conn == null) return;

            stmt = conn.createStatement();
            rs = stmt.executeQuery("SELECT * FROM products");

            products.clear();
            while (rs.next()) {
                products.add(new Product(rs.getInt("id"), rs.getString("name"), rs.getDouble("price")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Error loading products: " + e.getMessage());
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public boolean authenticate(String username, String password) {
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = connectDB();
            if (conn == null) return false;

            stmt = conn.prepareStatement("SELECT * FROM users WHERE username=? AND password=?");
            stmt.setString(1, username);
            stmt.setString(2, password);
            rs = stmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Authentication error: " + e.getMessage());
            return false;
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private JPanel loginPanel() {
        JPanel panel = new JPanel(new GridLayout(5, 1));
        JTextField userField = new JTextField();
        JPasswordField passField = new JPasswordField();
        JButton loginBtn = new JButton("Login");

        loginBtn.addActionListener(e -> {
            String user = userField.getText();
            String pass = new String(passField.getPassword());
            if (authenticate(user, pass)) {
                cardLayout.show(mainPanel, "products");
            } else {
                JOptionPane.showMessageDialog(frame, "Invalid credentials!");
            }
        });

        panel.add(new JLabel("Username:"));
        panel.add(userField);
        panel.add(new JLabel("Password:"));
        panel.add(passField);
        panel.add(loginBtn);
        return panel;
    }

    private JPanel productPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        DefaultListModel<Product> model = new DefaultListModel<>();
        for (Product p : products) model.addElement(p);
        JList<Product> productList = new JList<>(model);

        JButton addToCart = new JButton("Add to Cart");
        JButton viewCart = new JButton("View Cart");

        addToCart.addActionListener(e -> {
            Product selected = productList.getSelectedValue();
            if (selected != null) {
                cart.add(selected);
                JOptionPane.showMessageDialog(frame, "Added to cart!");
            }
        });

        viewCart.addActionListener(e -> cardLayout.show(mainPanel, "cart"));

        panel.add(new JScrollPane(productList), BorderLayout.CENTER);
        JPanel btnPanel = new JPanel();
        btnPanel.add(addToCart);
        btnPanel.add(viewCart);
        panel.add(btnPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel cartPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        JTextArea cartArea = new JTextArea();
        JButton backBtn = new JButton("Back to Products");
        JButton checkoutBtn = new JButton("Checkout");

        backBtn.addActionListener(e -> cardLayout.show(mainPanel, "products"));

        checkoutBtn.addActionListener(e -> {
            cart.clear();
            JOptionPane.showMessageDialog(frame, "Order placed successfully!");
            cardLayout.show(mainPanel, "products");
        });

        panel.add(new JScrollPane(cartArea), BorderLayout.CENTER);
        JPanel btnPanel = new JPanel();
        btnPanel.add(backBtn);
        btnPanel.add(checkoutBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        frame.addWindowFocusListener(new WindowAdapter() {
            public void windowGainedFocus(WindowEvent e) {
                cartArea.setText("");
                for (Product p : cart) {
                    cartArea.append(p.toString() + "\n");
                }
            }
        });

        return panel;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ECommerceApp::new);
}
}