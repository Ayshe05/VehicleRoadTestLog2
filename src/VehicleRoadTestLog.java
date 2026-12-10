import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.AbstractTableModel;

public final class VehicleRoadTestLog extends JFrame {
    private static final String TITLE = "Vehicle Road Test Log";
    private static final String STUDENT = "Ayshe Paleva  |  Faculty number 23180143";
    private static final String DEFAULT_URL =
        "jdbc:sqlserver://localhost:1433;databaseName=VehicleRoadTestLog;encrypt=true";

    private final TestTableModel model = new TestTableModel();
    private final JTable table = new JTable(model);
    private final JLabel status = new JLabel("Connect to SQL Server to view road tests.");
    private final JButton connect = new JButton("Connect");
    private final JButton refresh = new JButton("Refresh");
    private final JButton add = new JButton("Add road test");
    private final JButton edit = new JButton("Edit selected");
    private final JButton delete = new JButton("Delete selected");
    private final JMenu databaseMenu = new JMenu("Database");
    private final JMenu recordsMenu = new JMenu("Road tests");
    private Database database;
    private boolean busy;

    private VehicleRoadTestLog() {
        super(TITLE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(690, 420));

        JMenuBar menus = new JMenuBar();
        databaseMenu.add(menuItem("Connect to SQL Server…", this::connect));
        databaseMenu.add(menuItem("Refresh road tests", this::refresh));
        databaseMenu.addSeparator();
        databaseMenu.add(menuItem("Exit", this::dispose));
        recordsMenu.add(menuItem("Add road test…", () -> editRecord(null)));
        recordsMenu.add(menuItem("Edit selected…", this::editSelected));
        recordsMenu.add(menuItem("Delete selected…", this::deleteSelected));
        menus.add(databaseMenu);
        menus.add(recordsMenu);
        setJMenuBar(menus);

        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.setBackground(new Color(24, 45, 64));
        header.setBorder(BorderFactory.createEmptyBorder(15, 17, 15, 17));
        JLabel title = new JLabel(TITLE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(Color.WHITE);
        JLabel student = new JLabel(STUDENT);
        student.setForeground(new Color(218, 231, 242));
        header.add(title);
        header.add(student);
        add(header, BorderLayout.NORTH);

        connect.addActionListener(event -> connect());
        refresh.addActionListener(event -> refresh());
        add.addActionListener(event -> editRecord(null));
        edit.addActionListener(event -> editSelected());
        delete.addActionListener(event -> deleteSelected());
        JPanel buttons = new JPanel();
        for (JButton button : List.of(connect, refresh, add, edit, delete)) {
            buttons.add(button);
        }

        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(0).setPreferredWidth(48);
        table.getColumnModel().getColumn(1).setPreferredWidth(255);
        table.getSelectionModel().addListSelectionListener(event -> updateControls(busy));
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setBorder(BorderFactory.createEmptyBorder(8, 15, 12, 15));
        body.add(buttons, BorderLayout.NORTH);
        body.add(new JScrollPane(table), BorderLayout.CENTER);
        body.add(status, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);
        updateControls(false);
        setSize(820, 480);
        setLocationRelativeTo(null);
    }

    private JMenuItem menuItem(String label, Runnable action) {
        JMenuItem item = new JMenuItem(label);
        item.addActionListener(event -> action.run());
        return item;
    }

    private void updateControls(boolean busy) {
        this.busy = busy;
        boolean connected = database != null && !busy;
        boolean selected = connected && table.getSelectedRow() >= 0;
        databaseMenu.setEnabled(!busy);
        databaseMenu.getItem(1).setEnabled(connected);
        recordsMenu.setEnabled(connected);
        recordsMenu.getItem(1).setEnabled(selected);
        recordsMenu.getItem(2).setEnabled(selected);
        connect.setEnabled(!busy);
        refresh.setEnabled(connected);
        add.setEnabled(connected);
        edit.setEnabled(selected);
        delete.setEnabled(selected);
        table.setEnabled(!busy);
    }

    private void connect() {
        JTextField url = new JTextField(database == null ? DEFAULT_URL : database.url, 45);
        JTextField user = new JTextField(database == null ? "" : database.user, 20);
        JPasswordField password = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        addField(form, "JDBC URL", url);
        addField(form, "SQL Server username", user);
        addField(form, "SQL Server password", password);
        int answer = JOptionPane.showConfirmDialog(this, form, "Connect to SQL Server",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        char[] enteredPassword = password.getPassword();
        try {
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            String jdbcUrl = url.getText().strip();
            String login = user.getText().strip();
            if (!jdbcUrl.startsWith("jdbc:sqlserver://") || login.isEmpty()) {
                showError("Enter a SQL Server JDBC URL and username.");
                return;
            }
            Database candidate = new Database(jdbcUrl, login, new String(enteredPassword));
            runDatabaseTask("Connecting…", candidate::selectAll, rows -> {
                database = candidate;
                display(rows, "Connected");
            });
        } finally {
            Arrays.fill(enteredPassword, '\0');
            password.setText("");
        }
    }

    private static void addField(JPanel form, String label, JTextField input) {
        JLabel caption = new JLabel(label);
        caption.setLabelFor(input);
        form.add(caption);
        form.add(input);
    }

    private void refresh() {
        runDatabaseTask("Loading road tests…", database::selectAll,
            rows -> display(rows, "Refreshed"));
    }

    private void display(List<RoadTest> rows, String message) {
        table.clearSelection();
        model.replace(rows);
        status.setText(message + " — " + rows.size() +
            (rows.size() == 1 ? " road test" : " road tests"));
    }

    private RoadTest selectedRecord() {
        return model.rows.get(table.convertRowIndexToModel(table.getSelectedRow()));
    }

    private void editSelected() {
        editRecord(selectedRecord());
    }

    private void editRecord(RoadTest existing) {
        JTextField vehicle = new JTextField(existing == null ? "" : existing.vehicle(), 24);
        JTextField year = new JTextField(existing == null ? "" : String.valueOf(existing.year()));
        JTextField weight = new JTextField(existing == null ? "" : String.valueOf(existing.weight()));
        JTextField mpg = new JTextField(existing == null ? "" : existing.mpg().toPlainString());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        addField(form, "Vehicle model", vehicle);
        addField(form, "Model year (1886–2100)", year);
        addField(form, "Weight in pounds", weight);
        addField(form, "Fuel efficiency (US MPG)", mpg);

        while (JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add road test" : "Edit road test #" + existing.id(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            RoadTest record;
            try {
                record = validate(existing == null ? 0 : existing.id(), vehicle.getText(),
                    year.getText(), weight.getText(), mpg.getText());
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
                continue;
            }

            Database active = database;
            if (existing == null) {
                runDatabaseTask("Adding road test…", () -> active.insert(record),
                    count -> afterWrite(count, "Road test added."));
            } else {
                runDatabaseTask("Updating road test…", () -> active.update(record),
                    count -> afterWrite(count, "Road test updated."));
            }
            return;
        }
    }

    private void deleteSelected() {
        RoadTest record = selectedRecord();
        int answer = JOptionPane.showConfirmDialog(this,
            "Delete road test #" + record.id() + " for " + record.vehicle() + "?",
            "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            Database active = database;
            runDatabaseTask("Deleting road test…", () -> active.delete(record.id()),
                count -> afterWrite(count, "Road test deleted."));
        }
    }

    private void afterWrite(int count, String message) {
        String result = count == 0 ? "That road test no longer exists." : message;
        runDatabaseTask(result + " Reloading…", database::selectAll,
            rows -> display(rows, result));
    }

    private <T> void runDatabaseTask(String progress, Callable<T> operation, Consumer<T> success) {
        status.setText(progress);
        updateControls(true);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    updateControls(false);
                    success.accept(result);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    updateControls(false);
                    status.setText("Operation interrupted.");
                } catch (ExecutionException ex) {
                    updateControls(false);
                    status.setText(progress + " Failed.");
                    Throwable cause = ex.getCause();
                    showError(cause.getMessage());
                }
            }
        }.execute();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, TITLE, JOptionPane.ERROR_MESSAGE);
    }

    static RoadTest validate(int id, String vehicleText, String yearText,
                            String weightText, String mpgText) {
        String vehicle = vehicleText.strip();
        if (vehicle.isEmpty() || vehicle.length() > 80) {
            throw new IllegalArgumentException("Enter a vehicle model from 1 to 80 characters.");
        }
        try {
            int year = Integer.parseInt(yearText.strip());
            int weight = Integer.parseInt(weightText.strip());
            BigDecimal mpg = new BigDecimal(mpgText.strip().replace(',', '.'));
            if (year < 1886 || year > 2100) {
                throw new IllegalArgumentException("Model year must be from 1886 to 2100.");
            }
            if (weight < 1 || weight > 100_000) {
                throw new IllegalArgumentException("Weight must be from 1 to 100,000 pounds.");
            }
            if (mpg.signum() <= 0 || mpg.compareTo(new BigDecimal("999.99")) > 0
                    || mpg.stripTrailingZeros().scale() > 2) {
                throw new IllegalArgumentException("Enter MPG between 0.01 and 999.99, with up to two decimals.");
            }
            return new RoadTest(id, vehicle, year, weight, mpg.setScale(2));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Use whole numbers for year and weight and a number for MPG.");
        }
    }

    record RoadTest(int id, String vehicle, int year, int weight, BigDecimal mpg) {}

    static final class TestTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Vehicle model", "Model year", "Weight (lb)", "US MPG"};
        private List<RoadTest> rows = List.of();

        void replace(List<RoadTest> records) {
            rows = List.copyOf(records);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override
        public Class<?> getColumnClass(int column) {
            return switch (column) {
                case 1 -> String.class;
                case 4 -> BigDecimal.class;
                default -> Integer.class;
            };
        }

        @Override
        public Object getValueAt(int row, int column) {
            RoadTest record = rows.get(row);
            return switch (column) {
                case 0 -> record.id();
                case 1 -> record.vehicle();
                case 2 -> record.year();
                case 3 -> record.weight();
                case 4 -> record.mpg();
                default -> throw new IndexOutOfBoundsException(column);
            };
        }
    }

    static final class Database {
        private final String url;
        private final String user;
        private final String password;

        Database(String url, String user, String password) {
            this.url = url;
            this.user = user;
            this.password = password;
        }

        private Connection open() throws SQLException {
            Properties settings = new Properties();
            settings.setProperty("user", user);
            settings.setProperty("password", password);
            settings.setProperty("loginTimeout", "8");
            settings.setProperty("socketTimeout", "15000");
            return DriverManager.getConnection(url, settings);
        }

        List<RoadTest> selectAll() throws SQLException {
            String sql = "SELECT TestId, VehicleModel, ModelYear, WeightLb, FuelMpg "
                + "FROM dbo.RoadTest ORDER BY TestId";
            List<RoadTest> rows = new ArrayList<>();
            try (Connection connection = open();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    rows.add(new RoadTest(results.getInt(1), results.getString(2),
                        results.getInt(3), results.getInt(4), results.getBigDecimal(5)));
                }
            }
            return rows;
        }

        int insert(RoadTest record) throws SQLException {
            String sql = "INSERT INTO dbo.RoadTest (VehicleModel, ModelYear, WeightLb, FuelMpg) "
                + "VALUES (?, ?, ?, ?)";
            try (Connection connection = open();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                bindFields(statement, record);
                return statement.executeUpdate();
            }
        }

        int update(RoadTest record) throws SQLException {
            String sql = "UPDATE dbo.RoadTest SET VehicleModel = ?, ModelYear = ?, WeightLb = ?, "
                + "FuelMpg = ? WHERE TestId = ?";
            try (Connection connection = open();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                bindFields(statement, record);
                statement.setInt(5, record.id());
                return statement.executeUpdate();
            }
        }

        int delete(int id) throws SQLException {
            try (Connection connection = open();
                 PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM dbo.RoadTest WHERE TestId = ?")) {
                statement.setInt(1, id);
                return statement.executeUpdate();
            }
        }

        private void bindFields(PreparedStatement statement, RoadTest record) throws SQLException {
            statement.setNString(1, record.vehicle());
            statement.setInt(2, record.year());
            statement.setInt(3, record.weight());
            statement.setBigDecimal(4, record.mpg());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
                // Swing's default look and feel is available as a fallback.
            }
            new VehicleRoadTestLog().setVisible(true);
        });
    }
}
