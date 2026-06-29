import java.net.*;
import java.io.*;

class ClientHandler implements Runnable {
    private Socket clientSocket;
    private int currentUserId = -1;
    private int currentAccountId = -1;

    private UserService userService = new UserService();
    private AccountService accountService = new AccountService();


    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
    }

    @Override

    public void run() {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)
        ) {
            out.println("Welcome to HOne Bank Server!");
            out.println("The following operations are allowed: ");
            out.println("REGISTER, LOGIN, CREATE_ACCOUNT, SELECT_ACCOUNT, VIEW_ACCOUNTS, DEPOSIT, WITHDRAW, TRANSFER, BALANCE");
            out.println("Type 'exit' to disconnect.");

            String message;

            while ((message = in.readLine()) != null) {
                String[] parts = message.trim().split("\\s+");
                String command = parts[0].toUpperCase();

                switch (command) {
                    case "REGISTER" :
                        if (parts.length < 3) {
                            out.println("Invalid Statement!");
                            out.println("Enter as 'REGISTER username password' .");
                            break;
                        }
                        userService.registerUser(parts[1], parts[2]);
                        out.println("User Registered successfully");
                        break;
                    
                    case "LOGIN" :
                        if (parts.length < 3) {
                            out.println("Invalid Statement!");
                            out.println("Enter as 'LOGIN username password' .");
                            break;
                        }

                        if (userService.loginUser(parts[1], parts[2])) {
                            currentUserId = userService.getUserId(parts[1]);
                            out.println("Login Successful!");
                        } else {
                            out.println("Invalid Credentials! Try Again.");
                        } 
                        break;

                    case "CREATE_ACCOUNT":
                        if (parts.length < 2) {
                            out.println("Usage: CREATE_ACCOUNT SAVINGS");
                            break;
                        }

                        if (currentUserId == -1) {
                            out.println("User not Logged in!");
                            out.println("Login first to create account");
                            break;
                        }
                        int accountId = accountService.createAccount(currentUserId, parts[1]);
                        currentAccountId = accountId;
                        out.println("Account created Successfully!");
                        out.println("Account ID is :" + accountId);
                        break;
                    
                    case "SELECT_ACCOUNT":
                        if (parts.length < 2) {
                            out.println("usage: SELECT_ACCOUNT accountID");
                            break;
                        }

                        if (currentUserId == -1){
                            out.println("User not logged in!");
                            out.println("Login first to select account.");
                            break;
                        }

                        int account_Id;

                        try {
                            account_Id = Integer.parseInt(parts[1]);
                        } catch (NumberFormatException e) {
                            out.println("Invalid Account ID!");
                            break;
                        }

                        if (!accountService.isAccountOwnedByUser(account_Id, currentUserId)) {
                            out.println("Access denied!");
                            out.println("This account does not belong to you.");
                            break;
                        }

                        currentAccountId = account_Id;
                        out.println("Account Selected: " + account_Id);
                        break;
                    
                    case "VIEW_ACCOUNTS":
                        if(currentUserId == -1) {
                            out.println("User not logged in!");
                            break;
                        }

                        String accounts = accountService.getAccounts(currentUserId);
                        out.println(accounts);
                        break;

                    case "DEPOSIT":
                        if (parts.length < 2) {
                            out.println("Usage: DEPOSIT amount");
                            break;
                        }
                        if (currentAccountId == -1) {
                            out.println("No Account selected!");
                            out.println("Select/Create Account first.");
                            break;
                        }
                        double depositAmount;
                        try{
                            depositAmount = Double.parseDouble(parts[1]);
                        } catch (NumberFormatException e) {
                            out.println("Invalid Amount! Enter a number!");
                            break;
                        }
                        accountService.deposit(currentAccountId, depositAmount);
                        out.println("Deposit Attempted.");
                        break;

                    case "WITHDRAW":
                        if (parts.length < 2) {
                            out.println("Usage: WITHDRAW amount");
                            break;
                        }
                        if (currentAccountId == -1) {
                            out.println("No Account selected!");
                            out.println("Select/Create Account first.");
                            break;
                        }
                        double withdrawAmount;
                        try{
                            withdrawAmount = Double.parseDouble(parts[1]);
                        } catch (NumberFormatException e) {
                            out.println("Invalid Amount! Enter a number!");
                            break;
                        }
                        accountService.withdraw(currentAccountId, withdrawAmount);
                        out.println("Withdrawal attempted.");
                        break;
                        
                    case "TRANSFER":
                        if (parts.length < 3) {
                            out.println("Usage: TRANSFER receiverAccountID amount");
                            break;
                        }
                        if (currentAccountId == -1) {
                            out.println("No Account selected!");
                            out.println("Select/Create Account first.");
                            break;
                        }
                        int receiver;
                        double transferAmount;

                        try{
                            receiver = Integer.parseInt(parts[1]);
                        } catch (NumberFormatException e) {
                            out.println("Invalid Amount! Enter a number!");
                            break;
                        }
                        

                        try{
                            transferAmount = Double.parseDouble(parts[2]);
                        } catch (NumberFormatException e) {
                            out.println("Invalid Amount! Enter a number!");
                            break;
                        }
                        
                        accountService.transfer(currentAccountId, receiver, transferAmount);
                        out.println("Transfer to " + receiver + " attempted");
                        break;

                    case "BALANCE":
                        if (currentAccountId == -1) {
                            out.println("No Account selected!");
                            out.println("Select/Create Account first.");
                            break;
                        }
                        double bal = accountService.getBalance(currentAccountId);
                        out.println("Your available balance is : " + bal);
                        break;

                    case "VIEW_TRANSACTIONS":
                        if (currentAccountId == -1) {
                            out.println("No Account Selected");
                            out.println("Select an Account to view history.");
                            break;
                        }

                        
                        String history = accountService.viewTransactionHistory(currentAccountId);
                        out.println(history);
                        break;
                    
                    case "EXIT":
                        out.println("Goodbye!");
                        return;
                    
                    default:
                        out.println("Unknown Command.");
                    
                }

                System.out.println("Client [" + clientSocket.getRemoteSocketAddress() + "] says : " + message);
                
                /*out.println("Server received : " + message);*/
            }
        } catch (Exception e) {
            System.err.println("Client Error : " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
                System.out.println("Client closed successfully" + clientSocket.getInetAddress());
            } catch (Exception e) {
                System.err.println("Error Closing Client : " + e.getMessage());
            }
        } 
    }
}

public class BankServer {
    public static void main(String args[]) {
        int port = 5000;

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server started....");
            System.out.println("Waiting for clients on port : " + port);

            while(true){
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected: " + clientSocket.getInetAddress());

                Thread t = new Thread(new ClientHandler(clientSocket));
                t.start();;
            }
        } catch (Exception e) {
            System.out.println("Error in connecting Server : " + e.getMessage());
        }
    }
}