import java.io.*;
import java.net.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class BankClientGUI {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    private JFrame frame;
    private JTextArea outputArea;
    private JTextField inputField;

    private JButton sendButton;
    private JButton registerButton;
    private JButton loginButton;
    private JButton balanceButton;
    private JButton createAccButton;
    private JButton selectAccButton;
    private JButton viewAccButton;
    private JButton depositButton;
    private JButton withdrawButton;
    private JButton transferButton;
    private JButton historyButton;

    public BankClientGUI() {
        setupGUI();
        connectToServer();
        startListening();
    }

    private void setupGUI() {
        frame = new JFrame("HOne Bank Client");
        frame.setSize(500, 400);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(outputArea);

        inputField = new JTextField();
        sendButton = new JButton("Send");

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        frame.add(scrollPane, BorderLayout.CENTER);
        frame.add(bottomPanel, BorderLayout.SOUTH);

        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());

        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new GridLayout(5,2));

        registerButton = new JButton("Register User");
        loginButton = new JButton("Login User");
        balanceButton = new JButton("Balance");
        createAccButton = new JButton("Create Account");
        selectAccButton = new JButton("Select Account");
        viewAccButton = new JButton("View Accounts");
        depositButton = new JButton("Deposit");
        withdrawButton = new JButton("Withdraw");
        transferButton = new JButton("Transfer");
        historyButton = new JButton("Transaction History");

        buttonPanel.add(registerButton);
        buttonPanel.add(loginButton);
        buttonPanel.add(balanceButton);
        buttonPanel.add(createAccButton);
        buttonPanel.add(selectAccButton);
        buttonPanel.add(viewAccButton);
        buttonPanel.add(depositButton);
        buttonPanel.add(withdrawButton);
        buttonPanel.add(transferButton);
        buttonPanel.add(historyButton);

        frame.add(buttonPanel, BorderLayout.NORTH);

        registerButton.addActionListener(e -> registerUser());
        loginButton.addActionListener(e -> loginUser());
        balanceButton.addActionListener(e -> checkBalance());
        createAccButton.addActionListener(e -> createAccount());
        selectAccButton.addActionListener(e -> selectAccount());
        viewAccButton.addActionListener(e -> viewAccounts());
        depositButton.addActionListener(e -> depositMoney());
        withdrawButton.addActionListener(e -> withdrawMoney());
        transferButton.addActionListener(e -> transferMoney());
        historyButton.addActionListener(e -> viewTransactions());
        
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void connectToServer() {
        try {
            socket = new Socket("localhost", 5000);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
        } catch (Exception e) {
            outputArea.append("Connection failed: " + e.getMessage() + "\n");
        }
    }

    private void sendMessage() {
        String message = inputField.getText();
        if (!message.isEmpty()) {
            sendCommand(message);
            inputField.setText("");
        }
    }

    private void startListening() {
        new Thread(() -> {
            try {
                String response;
                while ((response = in.readLine()) != null) {
                    outputArea.append(response + "\n");
                }
            } catch (Exception e) {
                outputArea.append("Disconnected from server.\n");
            }
        }).start();
    }

    public void sendCommand (String command) {
        if (out != null) {
            out.println(command);
        } else {
            outputArea.append("Not connected to server!");
        }
    }

    private void checkBalance() {
        sendCommand("BALANCE");
    }

    private void registerUser() {
        String username = JOptionPane.showInputDialog(frame, "Enter username:");

        String password = JOptionPane.showInputDialog(frame, "Enter password:");

        if (username != null && password != null) {
            sendCommand("REGISTER " + username + " " + password);
        }
    }

    private void loginUser() {
        String username = JOptionPane.showInputDialog(frame, "Enter username:");

        String password = JOptionPane.showInputDialog(frame, "Enter password:");

        if (username != null && password != null) {
            sendCommand("LOGIN " + username + " " + password);
        }
    }

    private void createAccount() {
        String[] types = {"SAVINGS", "CURRENT", "FD"};

        String accountType = (String) JOptionPane.showInputDialog(
                frame,
                "Choose account type:",
                "Create Account",
                JOptionPane.PLAIN_MESSAGE,
                null,
                types,
                types[0]
        );

        if (accountType != null) {
            sendCommand("CREATE_ACCOUNT " + accountType);
        }
    }

    private void selectAccount() {
        String accountId = JOptionPane.showInputDialog(frame, "Enter Account ID: ");

        if (accountId != null && !accountId.trim().isEmpty()) {
            sendCommand("SELECT_ACCOUNT " + accountId);
        }
    }

    private void viewAccounts() {
        sendCommand("VIEW_ACCOUNTS");
    }

    private void depositMoney() {
        String amount = JOptionPane.showInputDialog(frame, "Enter amount to deposit: ");
        if (amount != null && (! amount.trim().isEmpty())){
            sendCommand("DEPOSIT " + amount);
        }
    }

    private void withdrawMoney() {
        String amount = JOptionPane.showInputDialog(frame, "Enter amount to withdraw:");

        if (amount != null && !amount.trim().isEmpty()) {
            sendCommand("WITHDRAW " + amount);
        }
    }


    private void transferMoney() {

        String receiver = JOptionPane.showInputDialog(frame, "Enter receiver account ID:");

        String amount = JOptionPane.showInputDialog(frame, "Enter amount:");

        if (receiver != null && amount != null && (!receiver.trim().isEmpty()) && (!amount.trim().isEmpty())) {
            sendCommand("TRANSFER " + receiver + " " + amount);
        }
    }

    private void viewTransactions() {
        sendCommand("VIEW_TRANSACTIONS");
    }

    public static void main(String[] args) {
        new BankClientGUI();
    }
}