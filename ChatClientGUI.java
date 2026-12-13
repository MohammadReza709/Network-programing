package chat.client;

import chat.common.Protocol;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/** Swing presentation layer. All blocking network work runs off the EDT. */
public class ChatClientGUI extends JFrame {
    private final JTextField hostField = new JTextField("localhost", 10);
    private final JTextField portField = new JTextField(String.valueOf(Protocol.DEFAULT_PORT), 5);
    private final JTextField usernameField = new JTextField(10);
    private final JTextField messageField = new JTextField();
    private final JTextArea chatArea = new JTextArea();
    private final JLabel status = new JLabel("Disconnected");
    private final JButton connectButton = new JButton("Connect");
    private final JButton sendButton = new JButton("Send");
    private final JButton usersButton = new JButton("Users");
    private final JButton pingButton = new JButton("Ping");
    private final JButton disconnectButton = new JButton("Disconnect");
    private final ChatClientService client = new ChatClientService();

    public ChatClientGUI() {
        super("Java TCP Chat - Lecture 08");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setSize(720, 500);
        setLocationRelativeTo(null);
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        JPanel connection = new JPanel(new FlowLayout(FlowLayout.LEFT));
        connection.add(new JLabel("Host:")); connection.add(hostField);
        connection.add(new JLabel("Port:")); connection.add(portField);
        connection.add(new JLabel("Username:")); connection.add(usernameField);
        connection.add(connectButton);
        JPanel actions = new JPanel(new BorderLayout(5, 5));
        actions.add(messageField, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(sendButton); buttons.add(usersButton); buttons.add(pingButton); buttons.add(disconnectButton);
        actions.add(buttons, BorderLayout.EAST);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(actions, BorderLayout.CENTER); bottom.add(status, BorderLayout.SOUTH);
        add(connection, BorderLayout.NORTH); add(new JScrollPane(chatArea), BorderLayout.CENTER); add(bottom, BorderLayout.SOUTH);
        setConnectedControls(false);

        client.setMessageListener(line -> SwingUtilities.invokeLater(() -> append(line)));
        connectButton.addActionListener(e -> connect());
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());
        usersButton.addActionListener(e -> runNetwork(() -> client.requestUsers()));
        pingButton.addActionListener(e -> runNetwork(() -> client.ping()));
        disconnectButton.addActionListener(e -> disconnect());
        addWindowListener(new WindowAdapter() { public void windowClosing(WindowEvent e) { disconnect(); dispose(); } });
    }

    private void connect() {
        final String host = hostField.getText().trim();
        final String username = usernameField.getText().trim();
        final int port;
        try { port = Integer.parseInt(portField.getText().trim()); }
        catch (NumberFormatException ex) { showError("Port must be a number."); return; }
        if (host.isEmpty() || port < 1 || port > 65535 || !chat.common.Protocol.validUsername(username)) {
            showError("Enter a valid host, port and username (3-20 letters, digits or underscore)."); return;
        }
        connectButton.setEnabled(false);
        status.setText("Connecting...");
        new Thread(() -> {
            try {
                client.connectAndLogin(host, port, username);
                SwingUtilities.invokeLater(() -> { setConnectedControls(true); status.setText("Connected as " + username); append("[Connected]"); });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> { connectButton.setEnabled(true); status.setText("Connection failed"); showError(ex.getMessage()); });
            }
        }, "chat-connect").start();
    }

    private void sendMessage() {
        String message = messageField.getText().trim();
        if (message.isEmpty()) return;
        runNetwork(() -> client.sendMessage(message));
        messageField.setText("");
    }

    private void runNetwork(IORunnable operation) {
        new Thread(() -> { try { operation.run(); } catch (Exception ex) { SwingUtilities.invokeLater(() -> append("[Error: " + ex.getMessage() + "]")); } }, "chat-network-action").start();
    }

    private void disconnect() {
        client.disconnect();
        setConnectedControls(false);
        status.setText("Disconnected");
    }

    private void setConnectedControls(boolean connected) {
        connectButton.setEnabled(!connected);
        sendButton.setEnabled(connected); usersButton.setEnabled(connected);
        pingButton.setEnabled(connected); disconnectButton.setEnabled(connected); messageField.setEnabled(connected);
        hostField.setEnabled(!connected); portField.setEnabled(!connected); usernameField.setEnabled(!connected);
    }
    private void append(String line) { chatArea.append(line + "\n"); chatArea.setCaretPosition(chatArea.getDocument().getLength()); }
    private void showError(String message) { JOptionPane.showMessageDialog(this, message, "Chat Client", JOptionPane.ERROR_MESSAGE); }
    private interface IORunnable { void run() throws Exception; }

    public static void main(String[] args) { SwingUtilities.invokeLater(() -> new ChatClientGUI().setVisible(true)); }
}
