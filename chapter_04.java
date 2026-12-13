import javax.swing.*;
import java.awt.*;

public class NetworkClientGUI extends JFrame {
    private final JTextField hostField = new JTextField("localhost", 16);
    private final JTextField portField = new JTextField("5000", 7);
    private final JComboBox<String> protocolBox =
            new JComboBox<>(new String[]{"TCP", "UDP", "HTTP", "HTTPS"});
    private final JButton connectButton = new JButton("Connect");
    private final JButton disconnectButton = new JButton("Disconnect");
    private final JButton sendButton = new JButton("Send");
    private final JButton clearButton = new JButton("Clear");
    private final JTextField messageField = new JTextField();
    private final JTextArea logArea = new JTextArea(14, 48);
    private final JLabel statusLabel = new JLabel("Status: Disconnected");

    private boolean connected = false;

    public NetworkClientGUI() {
        super("Network Client");
        buildUI();
        registerEvents();
        updateButtons();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(650, 430));
        setLocationRelativeTo(null);
    }

    private void buildUI() {
        setLayout(new BorderLayout(10, 10));

        JPanel connectionPanel = new JPanel(new GridLayout(2, 4, 8, 8));
        connectionPanel.setBorder(BorderFactory.createTitledBorder("Connection Settings"));
        connectionPanel.add(new JLabel("Host:"));
        connectionPanel.add(hostField);
        connectionPanel.add(new JLabel("Port:"));
        connectionPanel.add(portField);
        connectionPanel.add(new JLabel("Protocol:"));
        connectionPanel.add(protocolBox);
        connectionPanel.add(connectButton);
        connectionPanel.add(disconnectButton);

        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Messages / Log"));

        JPanel sendPanel = new JPanel(new BorderLayout(8, 8));
        sendPanel.setBorder(BorderFactory.createTitledBorder("Send Message"));
        sendPanel.add(messageField, BorderLayout.CENTER);

        JPanel sendButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sendButtons.add(sendButton);
        sendButtons.add(clearButton);
        sendPanel.add(sendButtons, BorderLayout.EAST);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(sendPanel, BorderLayout.CENTER);
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);

        add(connectionPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        logArea.append("Network Client interface started.\n");
        logArea.append("This assignment simulates connection status; no real socket is used.\n");
    }

    private void registerEvents() {
        connectButton.addActionListener(e -> connect());
        disconnectButton.addActionListener(e -> disconnect());
        sendButton.addActionListener(e -> sendMessage());
        clearButton.addActionListener(e -> {
            hostField.setText("");
            portField.setText("");
            messageField.setText("");
            logArea.setText("");
            logArea.append("Fields and log cleared.\n");
        });
    }

    private boolean validateInput() {
        String host = hostField.getText().trim();
        String portText = portField.getText().trim();

        if (host.isEmpty()) {
            showError("Host cannot be empty.");
            hostField.requestFocus();
            return false;
        }

        try {
            int port = Integer.parseInt(portText);
            if (port < 1 || port > 65535) {
                showError("Port must be between 1 and 65535.");
                portField.requestFocus();
                return false;
            }
        } catch (NumberFormatException ex) {
            showError("Port must be a valid number.");
            portField.requestFocus();
            return false;
        }
        return true;
    }

    private void connect() {
        if (connected) return;
        if (!validateInput()) return;

        connected = true;
        String host = hostField.getText().trim();
        String port = portField.getText().trim();
        String protocol = (String) protocolBox.getSelectedItem();

        statusLabel.setText("Status: Connected");
        logArea.append("Connected (simulated) to " + host + ":" + port
                + " using " + protocol + ".\n");
        updateButtons();
    }

    private void disconnect() {
        if (!connected) return;

        connected = false;
        statusLabel.setText("Status: Disconnected");
        logArea.append("Disconnected (simulated).\n");
        updateButtons();
    }

    private void sendMessage() {
        if (!connected) {
            showError("Connect first before sending a message.");
            return;
        }

        String message = messageField.getText().trim();
        if (message.isEmpty()) {
            showError("Message cannot be empty.");
            return;
        }

        logArea.append("You: " + message + "\n");
        messageField.setText("");
    }

    private void updateButtons() {
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        sendButton.setEnabled(connected);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message,
                "Input / Connection Error", JOptionPane.ERROR_MESSAGE);
        logArea.append("Error: " + message + "\n");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new NetworkClientGUI().setVisible(true));
    }
}
