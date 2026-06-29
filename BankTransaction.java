import java.sql.*;
import java.util.*;
import java.lang.*;
import java.net.*;

// class DBUtil to establish connection to MySQL database
class DBUtil {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/banking_ops";
    private static final String USER = System.getenv("DB_USER");
    private static final String PASSWD = System.getenv("DB_PASSWORD");

   
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, USER, PASSWD);
    }
}

// Create Databases for banking Ooperations
class DatabaseCreation {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/";
    private static final String USER = "root";
    private static final String PASSWD = "qwerty123#";
    private static final String DB_NAME = "banking_ops";

    public void connectDB(){
        String sqlCreateDB = "CREATE DATABASE IF NOT EXISTS " + DB_NAME;

        // users table craetion to store all users 
        String Create_TB1 = "CREATE TABLE IF NOT EXISTS users ("
                    + "user_id INTEGER AUTO_INCREMENT PRIMARY KEY ,"
                    + "user_name VARCHAR(25) UNIQUE NOT NULL ,"
                    + "password VARCHAR(50) NOT NULL ,"
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                    +")";
        
        // accounts table craetion to store all accounts in the bank
        String Create_TB2 = "CREATE TABLE IF NOT EXISTS accounts ("
                    + "account_id INTEGER AUTO_INCREMENT NOT NULL PRIMARY KEY ,"
                    + "user_id INTEGER ,"
                    + "balance DECIMAL(10,2) NOT NULL DEFAULT 0 ,"
                    + "account_type VARCHAR(10) NOT NULL ,"
                    + "overdraft_limit DECIMAL(10,2) DEFAULT 0,"
                    + "interest_rate DECIMAL(5,2) DEFAULT 0,"
                    + "maturity_date DATE,"
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ,"
                    + "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE"
                    + ")";

         //transactions table to keep record of all transaction logs
        String Create_TB3 = "CREATE TABLE IF NOT EXISTS transactions ("
                    + "transaction_id INTEGER AUTO_INCREMENT NOT NULL PRIMARY KEY ,"
                    + "account_id INTEGER ,"
                    + "transaction_type VARCHAR(15) NOT NULL ,"
                    + "amount DECIMAL(10,2) NOT NULL ,"
                    + "transaction_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ,"
                    + "FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE"
                    + ")";
        
        // establish connection to the database
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASSWD);
            Statement stmt = conn.createStatement()) {
                System.out.println("Conntected! Creating Database....");
                stmt.executeUpdate(sqlCreateDB);
                System.out.println("Database created successfully");

                stmt.executeUpdate("USE " + DB_NAME);
                stmt.executeUpdate(Create_TB1);
                stmt.executeUpdate(Create_TB2);
                stmt.executeUpdate(Create_TB3);
        } catch (SQLException e){
            System.err.println("Error in connecting database!");
            System.err.println("Error Message: " + e.getMessage());
        } 
        
    }
}

class UserService {

    public void registerUser(String username, String password) {

        String query_check = "SELECT 1 FROM users WHERE user_name = ?";
        String query_create = "INSERT INTO users (user_name, password) VALUES (?, ?)";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt1 = conn.prepareStatement(query_check);) {
            pstmt1.setString(1, username);
            ResultSet rs = pstmt1.executeQuery();
            if (rs.next()) {
                System.out.println("User already exists! Try a different username.");
                return;
            };
            try (PreparedStatement pstmt2 = conn.prepareStatement(query_create);) {
                pstmt2.setString(1, username);
                pstmt2.setString(2, password);

                pstmt2.executeUpdate();
                System.out.println("User registered successfully!");
            }
    
        } catch (SQLException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    public boolean loginUser(String username, String password){
        String query_exists = "SELECT EXISTS( SELECT 1 FROM users WHERE user_name = ? AND password = ?) AS user_exists";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query_exists)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);

            ResultSet rs = pstmt.executeQuery();
            if(rs.next() && rs.getInt("user_exists") == 1) {
                System.out.println("Login Credentials Verified.");
                return true;
            }
        } catch (SQLException e){
            System.err.print("Error : " + e.getMessage()) ;
        }
        System.out.println("Invalid Login Credentials! Try Again...");
        return false;
    }

    public int getUserId(String username) {
        String query_getUserID = "SELECT user_id FROM users WHERE user_name = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query_getUserID)) {
                pstmt.setString(1, username);
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    return rs.getInt("user_id");
                } 
             } catch (SQLException e){
                    System.err.println("Error: " + e.getMessage());
            }
            return -1;
    }
}

class AccountService {
    public int createAccount(int userID, String AccountType) {
        String query_AccCreate = "INSERT INTO accounts(user_id, account_type, balance, overdraft_limit, interest_rate, maturity_date) VALUES (? , ? , 0, ?, ?, ?)";

        double overdraft = 0;
        double interestRate = 0;
        java.sql.Date maturityDate = null;


        if (AccountType.equalsIgnoreCase("CURRENT")){
            overdraft = 5000;
        } else if (AccountType.equalsIgnoreCase("FD")) {
            interestRate = 7.0;
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.YEAR, 1);
            maturityDate = new java.sql.Date(cal.getTimeInMillis());

        }

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query_AccCreate, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, userID);
            pstmt.setString(2, AccountType);
            pstmt.setDouble(3, overdraft);
            pstmt.setDouble(4, interestRate);
            pstmt.setDate(5, maturityDate);

            int rows = pstmt.executeUpdate();

            if (rows == 0) {
                System.out.println("Account creation failed!");
                return -1;
            }

            if (!(AccountType.equalsIgnoreCase("SAVINGS") || AccountType.equalsIgnoreCase("CURRENT") || AccountType.equalsIgnoreCase("FD"))) {
                System.out.println("Invalid Account Type!");
            }

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                int accountID = rs.getInt(1);
                System.out.println("Account Created successfully!");
                System.out.println("Your account ID is: " + accountID);
                return accountID;
            } else {
                System.out.println("Failed to retrieve account ID!");
                return -1;
            }

        } catch (SQLException e){
            System.err.println("Error :" + e.getMessage());
            return -1;
        }
    }

    public boolean isAccountOwnedByUser(int accountID, int userID) {
        String query_AccCheck = "SELECT 1 FROM accounts WHERE account_id = ? AND user_id = ?";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query_AccCheck)) {
                pstmt.setInt(1, accountID);
                pstmt.setInt(2, userID);

                ResultSet rs = pstmt.executeQuery();
                return rs.next();
        } catch (SQLException e) {
            System.err.println("Error: " + e.getMessage());
            return false;
        }
    }

    public String getAccounts(int userID) {
        String query_viewAccounts = "SELECT account_id, account_type, balance FROM accounts WHERE user_id = ?";

        StringBuilder accounts = new StringBuilder();

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query_viewAccounts)) {
                pstmt.setInt(1, userID);
                ResultSet rs = pstmt.executeQuery();
                boolean found = false;
                accounts.append("------ Your Accounts ------\n");

                while(rs.next()) {
                    found = true;

                    accounts.append("Account ID : ")
                            .append(rs.getInt("account_id"))
                            .append("  | Type : ")
                            .append(rs.getString("account_type"))
                            .append(" | Balance : ")
                            .append(rs.getDouble("balance"))
                            .append("\n");
                }
                if(!found) {
                    accounts.append("No accounts found for this user ID");
                }

             } catch (SQLException e){
                return "Error : " + e.getMessage();
             }
             return accounts.toString();
    }

    public double getBalance(int accountID) {
        String query_balance = "SELECT balance FROM accounts WHERE account_id = ? ";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query_balance)) {

            pstmt.setInt(1, accountID);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getDouble("balance");
            }
        } catch (SQLException e) {
            System.err.println("Error :" + e.getMessage());
        }

        System.out.println("Sorry! Account Not Found! Recheck your Account ID...");
        return -1;
    }

    public void deposit(int accountID, double amount) {
        if (amount <= 0) {
            System.out.println("Invalid! Amount must be more than zero!");
            return ;
        }

        String query_updateBalance = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
        String query_insertUpdate = "INSERT INTO transactions (account_id, transaction_type, amount) VALUES (?, 'DEPOSIT', ?)";

        Connection conn = null;
        try  {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            try (
            PreparedStatement pstmt1 = conn.prepareStatement(query_updateBalance);
            PreparedStatement pstmt2 = conn.prepareStatement(query_insertUpdate)) {

                pstmt1.setDouble(1, amount);
                pstmt1.setInt(2, accountID);

                int rows = pstmt1.executeUpdate();
                if (rows == 0) {
                    System.out.println("Account not found!");
                    conn.rollback();
                    return;
                }

                pstmt2.setInt(1, accountID);
                pstmt2.setDouble(2, amount);
                pstmt2.executeUpdate();

                conn.commit();
                System.out.println("Amount Deposited Successfully");
            }
        } catch (SQLException e) {
            try {
                if (conn != null) {
                    conn.rollback();
                    System.err.println("Transaction failed! Rolled back");
                } 
            } catch (SQLException rollback_e){
                System.err.println("Rollback operation failed :" + rollback_e.getMessage());
            }

            System.err.println("Error :" + e.getMessage());
        } finally {
            try {
                if (conn != null){
                    conn.close();
                } 
            } catch (SQLException e){
                System.err.println("Unable to close connection :" + e.getMessage());
            }
        }
    }

    public void withdraw(int accountID, double amount) {
        if (amount <= 0) {
            System.out.println("Invalid! Amount must be greater than zero!");
            return ;
        }

        String query_selectBalance = "SELECT balance, account_type, overdraft_limit, maturity_date FROM accounts WHERE account_id = ? FOR UPDATE";
        String query_updateBalance = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
        String query_insertUpdate = "INSERT INTO transactions (account_id, transaction_type, amount) VALUES (?, 'WITHDRAW', ?)";

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            try (
            PreparedStatement pstmt1 = conn.prepareStatement(query_selectBalance);
            PreparedStatement pstmt2 = conn.prepareStatement(query_updateBalance);
            PreparedStatement pstmt3 = conn.prepareStatement(query_insertUpdate)) {

                pstmt1.setInt(1, accountID);
                ResultSet rs = pstmt1.executeQuery();
                if (!rs.next()){
                    System.out.println("Account NOT Found");
                    conn.rollback();
                    return ;
                }

                double currentBalance = rs.getDouble("balance");
                String AccountType = rs.getString("account_type");
                double overdraftLimit = rs.getDouble("overdraft_limit");
                java.sql.Date maturityDate = rs.getDate("maturity_date");

                if(AccountType.equalsIgnoreCase("FD")) {
                    java.sql.Date today = new java.sql.Date(System.currentTimeMillis());
                    if (maturityDate != null && today.before(maturityDate)) {
                        System.out.println("FD account not yet matured!");
                        System.out.println("Cannot withdraw before maturity date!");
                        conn.rollback();
                        return;
                    }
                }

                if (AccountType.equalsIgnoreCase("CURRENT")) {
                    if (amount > (currentBalance + overdraftLimit)){
                        System.out.println("Overdraft limit exceeded!");
                        conn.rollback();
                        return;
                    }
                } else {
                    if (amount > currentBalance) {
                        System.out.println("Insufficient Balance!");
                        conn.rollback();
                        return;
                    }
                }

    

                pstmt2.setDouble(1, amount);
                pstmt2.setInt(2, accountID);
                pstmt2.executeUpdate();

                pstmt3.setInt(1, accountID);
                pstmt3.setDouble(2, amount);
                pstmt3.executeUpdate();

                conn.commit();
                System.out.println("Withdrawal Successful");
            }
        } catch (SQLException e) {
            try {
                if (conn != null) {
                conn.rollback();
                System.err.println("Transaction failed! Rolled back.");
                }
            } catch (SQLException rollback_e) {
                System.err.println("Rollback failed: " + rollback_e.getMessage());
            }
            System.err.println("Error: " + e.getMessage());

        } finally {
            try {
                if (conn != null) {
                    conn.close();
                }
            } catch (SQLException e){
                System.err.println("Connection close failed: " + e.getMessage());
            }
        }
    }

    public void transfer(int senderID, int receiverID, double amount){
        if(senderID == receiverID){
            System.out.println("Cannot transfer to the same account!");
            return ;
        }

        if(amount <= 0){
            System.out.println("Amount must be greater than zero!");
            return ;
        }

        String query_lock = "SELECT account_id, balance, account_type, overdraft_limit FROM accounts WHERE account_id = ? FOR UPDATE";
        String query_deduct = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
        String query_add = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
        String query_insert = "INSERT INTO transactions (account_id, transaction_type, amount) VALUES (?, ?, ?)" ;

        Connection conn = null;

        try{
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            int first = Math.min(senderID, receiverID);
            int second = Math.max(senderID, receiverID);

            double sender_balance = -1;
            String senderType = "";
            double overdraftLimit = 0;

            try (
                PreparedStatement lockStmt = conn.prepareStatement(query_lock);
                PreparedStatement deductStmt = conn.prepareStatement(query_deduct);
                PreparedStatement addStmt = conn.prepareStatement(query_add);
                PreparedStatement insertStmt = conn.prepareStatement(query_insert)
            ) {
                lockStmt.setInt(1, first);
                ResultSet rs1 = lockStmt.executeQuery();

                if(!rs1.next()){
                    System.out.println("Account not found");
                    conn.rollback();
                    return;
                }

                if (first == senderID){
                    sender_balance = rs1.getDouble("balance");
                    senderType = rs1.getString("account_type");
                    overdraftLimit = rs1.getDouble("overdraft_limit");
                }

                lockStmt.setInt(1, second);
                ResultSet rs2 = lockStmt.executeQuery();

                if (!rs2.next()) {
                    System.out.println("Account not found");
                    conn.rollback();
                    return;
                }

                if(second == senderID) {
                    sender_balance = rs2.getDouble("balance");
                    senderType = rs2.getString("account_type");
                    overdraftLimit = rs2.getDouble("overdraft_limit");
                }

                if(senderType.equalsIgnoreCase("CURRENT")) {
                    if(amount > (sender_balance + overdraftLimit)) {
                        System.out.println("Overdraft Limit exceeded");
                        conn.rollback();
                        return;
                    }
                } else {
                    if (amount > sender_balance) {
                    System.out.println("Insufficient Balance! Cannot proceede with the transaction!");
                    conn.rollback();
                    return;
                    }
                }


                deductStmt.setDouble(1, amount);
                deductStmt.setInt(2, senderID);
                deductStmt.executeUpdate();

                addStmt.setDouble(1, amount);
                addStmt.setInt(2, receiverID);
                addStmt.executeUpdate();

                insertStmt.setInt(1, senderID);
                insertStmt.setString(2, "TRANSFER_OUT");
                insertStmt.setDouble(3, amount);
                insertStmt.executeUpdate();

                insertStmt.setInt(1, receiverID);
                insertStmt.setString(2, "TRANSFER_IN");
                insertStmt.setDouble(3, amount);
                insertStmt.executeUpdate();

                conn.commit();
                System.out.println("Transaction Successful!");
            }

        } catch (SQLException e) {
            try {
                if (conn != null) {
                    conn.rollback();
                    System.err.println("Transaction failed! Rolled back");
                }
            } catch (SQLException rollback_e) {
                System.err.println("Rollback failed: " + rollback_e.getMessage());
            }

            System.err.println("Error" + e.getMessage());

        } finally {
            try {
                if (conn != null) {
                conn.close();
                }
            } catch (SQLException e) {
                System.err.println("Connection close failed :" + e.getMessage());
            }

        }
    }

    public String viewTransactionHistory(int accountID) {
        String query_TH = "SELECT transaction_type, amount, transaction_time " +
                        "FROM transactions WHERE account_id = ? " +
                        "ORDER BY transaction_time DESC";
        
        StringBuilder history = new StringBuilder();
        
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query_TH)) {

            pstmt.setInt(1, accountID);
            ResultSet rs = pstmt.executeQuery();
            
            history.append("------ Transaction History ------\n");
            System.out.println("----- Transaction History -----");

            boolean found = false;

            while (rs.next()) {
                found = true;
                System.out.println(rs.getString("transaction_type") + "|" +
                                    rs.getDouble("amount") + "|" +
                                    rs.getTimestamp("transaction_time")
                );

                history.append(rs.getString("transaction_type"))
                        .append(" | ")
                        .append(rs.getDouble("amount"))
                        .append(" | ")
                        .append(rs.getTimestamp("transaction_time"))
                        .append("\n");
            }

            if (!found) {
                System.out.println("No transactions record found.");
            }
        } catch (SQLException e) {
            System.err.println("Error: " + e.getMessage());
            return e.getMessage();
        }
        return history.toString();
    }
    
}

public class BankTransaction {
    public static void main(String args[]) {
        
        DatabaseCreation dbCreator = new DatabaseCreation();
        dbCreator.connectDB();

        UserService userService = new UserService();
        AccountService accService = new AccountService();

        userService.registerUser("harish", "1234");
        userService.registerUser("lee", "5678");

        boolean login1 = userService.loginUser("harish", "1234");
        boolean login2 = userService.loginUser("lee", "5678");

        if (!login1 || !login2) {
            System.out.println("Login Failed!....");
            return ;
        }

        System.out.println("Proceeding with bank transactions...");
         
        int user1 = userService.getUserId("harish");
        int user2 = userService.getUserId("lee");

        if (user1 == -1 || user2 == -1) {
            System.out.println("User not found!.....");
            return ;
        }
        
        int acc1 = accService.createAccount(user1, "SAVINGS");
        int acc2 = accService.createAccount(user2, "SAVINGS");

        if (acc1 == -1 || acc2 == -1) {
            System.out.println("Account creation failed!......");
            return ;
        }


        accService.deposit(acc1, 2000);
        accService.withdraw(acc1, 300);
        accService.transfer(acc1, acc2, 800);
        double bal1 = accService.getBalance(acc1);
        double bal2 = accService.getBalance(acc2);
        System.out.println("Final Balance of Account1: " + bal1);
        System.out.println("Final Balance of Account2: " + bal2);
        

    }
}
