/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

//Proposed text files format

/*
   Classes.txt:
   (classID, className, instructor, schedule, capacity, enrolled, price)

   enrollment.txt:
   (username, classID, status, enrollmentDate)

   payments.txt
   (paymentID, username, classID, amount, date, status)

   ratings.txt
   (ratingID, username, instructor, classID, rating, comment, date)
*/
package ood.assignment;

import ood.assignment.instructor.Instructor;
import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import ood.assignment.attendance.AttendanceOfficerFrame;
import ood.assignment.attendance.AttendanceService;
import ood.assignment.manager.ManagerDashboard;
import java.util.*;
import java.util.List;

public class Users {
    private String email;
    private String username;
    private String password;
    private String role;
    private JFrame currentFrame;
    protected JFrame navigationParent;
    
    protected static final String CLASS_FILE       = "classes.txt";
    private static final String ENROLLMENT_FILE  = "enrollment.txt";
    private static final String PAYMENT_FILE     = "payments.txt";
    protected static final String RATING_FILE      = "ratings.txt";
    private static final String CREDENTIALS_FILE = "credentials.txt";
    
    // Create the data files on class load if they don't exist yet
    static {
        for (String f : new String[]{CLASS_FILE, ENROLLMENT_FILE, PAYMENT_FILE, RATING_FILE, CREDENTIALS_FILE}) {
            try {
                File file = new File(f);
                if (!file.exists()) {
                    file.createNewFile();
                }
            } catch (IOException e) {
                System.err.println("Could not create data file: " + f + " -> " + e.getMessage());
            }
        }
    }
    
    public Users() {}
    
    public Users(String email, String username, String password, String role) {
        this.email = email;
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }
    
    private static int parseIntSafe(String raw){
        if (raw == null) return 0;
        StringBuilder digits = new StringBuilder();
        for (char ch: raw.trim().toCharArray()){
            if (Character.isDigit(ch)) digits.append(ch);
            else break;
        }
        if (digits.length() == 0) return 0;
        try { return Integer.parseInt(digits.toString()); }
        catch (NumberFormatException e) { return 0; }
    }
    
    private static double parseFee(String raw) {
        if (raw == null) return 0;
        StringBuilder digits = new StringBuilder();
        boolean seenDot = false;
        for (char ch : raw.trim().toCharArray()) {
            if (Character.isDigit(ch)) {
                digits.append(ch);
            } else if (ch == '.' && !seenDot) {
                digits.append(ch);
                seenDot = true;
            } else if (digits.length() > 0) {
                break;
            }
        }
        if (digits.length() == 0) return 0;
        try { return Double.parseDouble(digits.toString()); }
        catch (NumberFormatException e) { return 0; }
    }

    private static double paidAmountFor(String username, String classId) {
        double total = 0;
        for (String[] p : readLinesAsRows(PAYMENT_FILE)) {
            if (p.length >= 6
                    && p[1].equals(username)
                    && p[2].equals(classId)
                    && p[5].equalsIgnoreCase("paid")) {
                try { total += Double.parseDouble(p[3]); }
                catch (NumberFormatException ignored) {}
            }
        }
        return total;
    }

    private static String generateId(String prefix, String file) { //automatically generate id
        int max = 0;
        try {
            File f = new File(file);
            if (f.exists()) {
                for (String line : Files.readAllLines(f.toPath())) {
                    String[] parts = line.split(", ");
                    if (parts.length > 0 && parts[0].startsWith(prefix)) {
                        try {
                            int num = Integer.parseInt(parts[0].substring(prefix.length()));
                            if (num > max) max = num;
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
        } catch (IOException ignored) {}
        return String.format("%s%03d", prefix, max + 1);
    }

    private static List<String[]> readLinesAsRows(String file) { //reads each line as rows in text files
        List<String[]> rows = new ArrayList<>();
        try {
            File f = new File(file);
            if (f.exists()) {
                for (String line : CLASS_FILE.equals(file)
                        ? ClassFileStore.read(f.toPath()) : Files.readAllLines(f.toPath())) {
                    if (!line.trim().isEmpty()) rows.add(line.split(", "));
                }
            }
        } catch (IOException ignored) {}
        return rows;
    }

    private static boolean isEnrolled(String username, String classId) { //check is user is enrolled
        for (String[] row : readLinesAsRows(ENROLLMENT_FILE)) {
            if (row.length >= 3 && row[0].equals(username)
                    && row[1].equals(classId)
                    && row[2].equalsIgnoreCase("active")) {
                return true;
            }
        }
        return false;
    }
    
    private static String[] findClass(String classId) {
        for (String[] c : readLinesAsRows(CLASS_FILE)) {
            if (c.length >= 7 && c[0].equalsIgnoreCase(classId)) return c;
        }
        return null;
    }
    
    private static int countActiveEnrollments(String classId) {
        int count = 0;
        for (String[] row : readLinesAsRows(ENROLLMENT_FILE)) {
            if (row.length >= 3
                    && row[1].equalsIgnoreCase(classId)
                    && row[2].equalsIgnoreCase("active")) {
                count++;
            }
        }
        return count;
    }
    
    private static String withSuffix(int count, String sampleOriginal) {
        if (sampleOriginal != null && sampleOriginal.matches("\\d+\\s*students?")) {
            return count + " students";
        }
        return String.valueOf(count);
    }

    public void signup() {
        signup(null);
    }

    public void signup(JFrame parent) {
        JFrame signupFrame = new JFrame("Sign Up");
        signupFrame.setSize(400, 300);
        signupFrame.setLayout(new GridLayout(5, 2, 10, 10));

        JTextField emailField = new JTextField();
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JButton submitButton = new JButton("Submit");
        JButton cancelButton = new JButton("Cancel");

        signupFrame.add(new JLabel("Email:"));    signupFrame.add(emailField);
        signupFrame.add(new JLabel("Username:")); signupFrame.add(usernameField);
        signupFrame.add(new JLabel("Password:")); signupFrame.add(passwordField);
        signupFrame.add(submitButton);            
        signupFrame.add(cancelButton);

        submitButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());
            String role = "student"; // default role

            // Validate the remaining credentials after removing prefixes
            if (email.isEmpty() || username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(signupFrame, "All fields are required after the prefix!");
                return;
            }

            // Check if username already exists
            for (String[] row : readLinesAsRows(CREDENTIALS_FILE)){
                if (row.length >= 2 && row[1].equals(username)){
                    JOptionPane.showMessageDialog(signupFrame, "Username already exists! Please choose a different username.");
                    return;
                }
            }

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(CREDENTIALS_FILE, true))) {
                writer.write(email + ", " + username + ", " + password + ", " + role);
                writer.newLine();
            }
            catch (IOException ex) {
                JOptionPane.showMessageDialog(signupFrame, "An error occurred during sign up: " + ex.getMessage());
                return;
            }
            
            JOptionPane.showMessageDialog(signupFrame, "Account created successfully!");
            signupFrame.dispose();
            login(parent);
        });

        cancelButton.addActionListener(e -> signupFrame.dispose());
        WindowNavigation.show(signupFrame, parent);
    }
    
    public boolean login() {
        return login(null);
    }

    public boolean login(JFrame parent) { //login functionality
        JFrame loginFrame = new JFrame("Login");
        loginFrame.setSize(400, 200);
        loginFrame.setLayout(new GridLayout(3, 2, 10, 10));
        
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JButton loginButton = new JButton("Login");
        JButton cancelButton = new JButton("Cancel");
        
        loginFrame.add(new JLabel("Username: ")); loginFrame.add(usernameField);
        loginFrame.add(new JLabel("Password: ")); loginFrame.add(passwordField);
        loginFrame.add(loginButton);
        loginFrame.add(cancelButton);
        
        loginButton.addActionListener(e -> {
            String usernameInput = usernameField.getText().trim();
            String passwordInput = new String(passwordField.getPassword());

            if (!new File(CREDENTIALS_FILE).exists()) {
                JOptionPane.showMessageDialog(loginFrame, "No account exists. Please sign up first.");
                loginFrame.dispose();
                signup(parent);
                return;
            }

            boolean loginSuccess = false;
            String[] matched = null;
            for (String[] row : readLinesAsRows(CREDENTIALS_FILE)) {
                if (row.length >= 4 && row[1].equals(usernameInput)) {
                    if (row[2].equals(passwordInput)) { matched = row; loginSuccess = true; break; }
                }
            }

            if (!loginSuccess) {
                JOptionPane.showMessageDialog(loginFrame, "Invalid username and/or password.");
                return;
            }

            this.email    = matched[0];
            this.username = matched[1];
            this.password = matched[2];
            this.role     = matched[3];

            JOptionPane.showMessageDialog(loginFrame, "Login successful. Welcome!");
            Users loggedInUser = new Users(email, username, password, role);
            loggedInUser.navigationParent = loginFrame;
            loggedInUser.userMenu();
            passwordField.setText("");
        });

        cancelButton.addActionListener(e -> loginFrame.dispose());
        WindowNavigation.show(loginFrame, parent);
        return false;
    }
    
    public void userMenu() {
        String normalizedRole = role == null ? "" : role.strip().replaceAll("[ _-]+", "");
        switch (normalizedRole.toLowerCase(Locale.ROOT)) {
            case "manager" -> {
                WindowNavigation.show(new ManagerDashboard(), navigationParent);
                return;
            }
            case "administrator", "admin" -> {
                WindowNavigation.show(
                        new ood.assignment.adminmodule.AdministratorDashboardFrame(getUsername()),
                        navigationParent);
                return;
            }
            case "facilitiesofficer", "facilityofficer", "officer" -> {
                WindowNavigation.show(
                        new ood.assignment.FacilityOfficer.FacilitiesOfficer(getUsername()),
                        navigationParent);
                return;
            }
            case "attendanceofficer" -> {
                WindowNavigation.show(new AttendanceOfficerFrame(getUsername()), navigationParent);
                return;
            }
            case "instructor" -> {
                Instructor instructor = new Instructor(email, username, password, role);
                instructor.navigationParent = navigationParent;
                instructor.userMenu();
                return;
            }
            default -> {
                // Preserve the student menu for existing student/customer accounts.
            }
        }
        currentFrame = new JFrame("Student Menu");
        currentFrame.setSize(500, 400);  
        currentFrame.setLayout(new BorderLayout());

        JLabel welcomeLabel = new JLabel("Welcome " + getUsername() + " (" + getRole() + ")", JLabel.CENTER);

        JPanel buttonPanel = new JPanel(new GridLayout(5, 1, 10, 10));  
        JButton classManagementButton = new JButton("Class Management");
        JButton paymentManagementButton = new JButton("Payment Management");
        JButton instructorRatingButton = new JButton("Instructor Ratings");
        JButton updateProfileButton = new JButton("Update Profile");
        JButton logoutButton = new JButton("Logout");

        buttonPanel.add(classManagementButton);
        buttonPanel.add(paymentManagementButton);
        buttonPanel.add(instructorRatingButton);
        buttonPanel.add(updateProfileButton);
        buttonPanel.add(logoutButton);

        currentFrame.add(welcomeLabel, BorderLayout.NORTH);
        currentFrame.add(buttonPanel, BorderLayout.CENTER);

        classManagementButton.addActionListener(e -> manageClass(currentFrame));
        paymentManagementButton.addActionListener(e -> managePayment(currentFrame));
        instructorRatingButton.addActionListener(e -> instructorRatings(currentFrame));
        updateProfileButton.addActionListener(e -> updateProfile());
        logoutButton.addActionListener(e -> {
            logout();
            currentFrame.dispose();
        });

        WindowNavigation.show(currentFrame, navigationParent);
    }
    
    private void manageClass(JFrame parent) {
            JFrame classManagementFrame = new JFrame("User Management");
            classManagementFrame.setSize(400, 300);
            classManagementFrame.setLayout(new BorderLayout());
            
            JPanel buttonPanel = new JPanel(new GridLayout(6, 1, 10, 10));
            
            JButton bookClassButton = new JButton("Book Classes");
            JButton viewClassButton = new JButton("View Classes");
            JButton searchClassButton = new JButton("Search Class");
            JButton rescheduleClassButton = new JButton("Reschedule Class");
            JButton cancelClassButton = new JButton("Cancel Class");
            JButton backButton = new JButton("Back to main menu");
            
            buttonPanel.add(bookClassButton);
            buttonPanel.add(viewClassButton);
            buttonPanel.add(searchClassButton);
            buttonPanel.add(rescheduleClassButton);
            buttonPanel.add(cancelClassButton);
            buttonPanel.add(backButton);
            
            classManagementFrame.add(buttonPanel, BorderLayout.CENTER);
            
            bookClassButton.addActionListener(e -> bookClass(classManagementFrame));
            viewClassButton.addActionListener(e -> viewClass(classManagementFrame));
            searchClassButton.addActionListener(e -> searchClass(classManagementFrame));
            rescheduleClassButton.addActionListener(e -> rescheduleClass(classManagementFrame));
            cancelClassButton.addActionListener(e -> cancelClass(classManagementFrame));
            backButton.addActionListener(e -> classManagementFrame.dispose());
            
            WindowNavigation.show(classManagementFrame, parent);
        }
    
    private void managePayment(JFrame parent) {
            JFrame paymentManagementFrame = new JFrame("User Management");
            paymentManagementFrame.setSize(400, 300);
            paymentManagementFrame.setLayout(new BorderLayout());
            
            JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 10, 10));
            
            JButton makePaymentButton = new JButton("Make Payments");
            JButton searchPaymentButton = new JButton("Search Payment");
            JButton paymentHistoryButton = new JButton("View Payment History");
            JButton backButton = new JButton("Back to main menu");
            
            buttonPanel.add(makePaymentButton);
            buttonPanel.add(searchPaymentButton);
            buttonPanel.add(paymentHistoryButton);
            buttonPanel.add(backButton);
            
            paymentManagementFrame.add(buttonPanel, BorderLayout.CENTER);
            
            makePaymentButton.addActionListener(e -> makePayment(paymentManagementFrame));
            searchPaymentButton.addActionListener(e -> searchPayment(paymentManagementFrame));
            paymentHistoryButton.addActionListener(e -> paymentHistory(paymentManagementFrame));
            backButton.addActionListener(e -> paymentManagementFrame.dispose());
            
            WindowNavigation.show(paymentManagementFrame, parent);
        }
    
    private void instructorRatings(JFrame parent) {
            JFrame instructorRatingsFrame = new JFrame("User Management");
            instructorRatingsFrame.setSize(400, 300);
            instructorRatingsFrame.setLayout(new BorderLayout());
            
            JPanel buttonPanel = new JPanel(new GridLayout(3, 1, 10, 10));
            
            JButton addRatingButton = new JButton("Add Instructor Ratings");
            JButton viewRatingButton = new JButton("View Instructor Ratings");
            JButton backButton = new JButton("Back to main menu");
            
            buttonPanel.add(addRatingButton);
            buttonPanel.add(viewRatingButton);
            buttonPanel.add(backButton);
            
            instructorRatingsFrame.add(buttonPanel, BorderLayout.CENTER);
            
            addRatingButton.addActionListener(e -> addRating(instructorRatingsFrame));
            viewRatingButton.addActionListener(e -> viewRating(instructorRatingsFrame));
            backButton.addActionListener(e -> instructorRatingsFrame.dispose());
            
            WindowNavigation.show(instructorRatingsFrame, parent);
        }
    
    private void bookClass(JFrame parent){
        JFrame bookClassFrame = new JFrame("Book a Class");
        bookClassFrame.setSize(650, 500);
        bookClassFrame.setLayout(new BorderLayout());
        
        JTextArea classBookingArea = new JTextArea();
        classBookingArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(classBookingArea);
        
        JPanel inputPanel = new JPanel(new FlowLayout());
        JTextField classIdField = new JTextField(10);
        JButton bookButton = new JButton("Book");
        
        inputPanel.add(new JLabel("Class ID to book: "));
        inputPanel.add(classIdField);
        inputPanel.add(bookButton);
        
        //Display all available classes
        List<String[]> classes = readLinesAsRows(CLASS_FILE);
        classBookingArea.append(String.format("%-10s %-15s %-15s %-15s %-8s %-8s %-8s%n", "ClassID", "Class Name", "Instructor", "Schedule", "Cap", "Enrolled", "Price"));
        classBookingArea.append("------------------------------------------------------------------------------------------------------------------\n");
        for (String[] c: classes){
            if (c.length >= 7){
                classBookingArea.append(String.format("%-10s %-15s %-15s %-15s %-8s %-8s %-8s%n", c[0], c[1], c[2], c[3], c[4], c[5], c[6]));
            }
        }
        
        bookClassFrame.add(scroll, BorderLayout.CENTER);
        bookClassFrame.add(inputPanel, BorderLayout.SOUTH);
        
        bookButton.addActionListener(e -> {
            String classId = classIdField.getText().trim();
            if (classId.isEmpty()) {
                JOptionPane.showMessageDialog(bookClassFrame, "Please enter a Class ID.");
                return;
            }

            List<String[]> classesNow = readLinesAsRows(CLASS_FILE);
            String[] target = null;
            for (String[] c : classesNow) {
                if (c.length >= 7 && c[0].equalsIgnoreCase(classId)) {
                    target = c;
                    break;
                }
            }

            if (target == null) {
                JOptionPane.showMessageDialog(bookClassFrame, "Class ID not found.");
                return;
            }

            int capacity = parseIntSafe(target[4]);
            int enrolled = countActiveEnrollments(classId);

            if (capacity <= 0) {
                JOptionPane.showMessageDialog(bookClassFrame,
                        "Class capacity is invalid (stored as \"" + target[4] + "\").");
                return;
            }
            
            if (enrolled >= capacity) {
                JOptionPane.showMessageDialog(bookClassFrame, "Class is full.");
                return;
            }

            if (isEnrolled(getUsername(), classId)) {
                JOptionPane.showMessageDialog(bookClassFrame, "You are already enrolled in this class.");
                return;
            }

            String currentDate = LocalDate.now().toString();
            
            //writes into text file student has joined class
            try (BufferedWriter w = new BufferedWriter(new FileWriter(ENROLLMENT_FILE, true))) {
                w.write(getUsername() + ", " + classId + ", active, " + currentDate);
                w.newLine();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(bookClassFrame, "Error saving enrollment: " + ex.getMessage());
                return;
            }

            // Increase Enrollment Count once student joins
            try {
                List<String> lines = ClassFileStore.read(Paths.get(CLASS_FILE));
                for (int i = 0; i < lines.size(); i++) {
                    String[] p = lines.get(i).split(", ");
                    if (p.length >= 7 && p[0].equalsIgnoreCase(classId)) {
                        int newCount = parseIntSafe(p[5]) + 1;
                        p[5] = withSuffix(newCount, p[5]);
                        lines.set(i, String.join(", ", p));
                        break;
                    }
                }
                ClassFileStore.write(Paths.get(CLASS_FILE), lines);
            } catch (IOException ignored) {}

            JOptionPane.showMessageDialog(bookClassFrame, "Successfully booked class " + classId + "!");
            bookClassFrame.dispose();
        });
        
        WindowNavigation.show(bookClassFrame, parent);
    }
    
    private void viewClass(JFrame parent){
        JFrame viewClassFrame = new JFrame("My Classes");
        viewClassFrame.setSize(650, 450);
        viewClassFrame.setLayout(new BorderLayout());
        
        JTextArea classViewArea = new JTextArea();
        classViewArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(classViewArea);
        
        //display all classes
        classViewArea.append("=== YOUR ENROLLED CLASSES ===\n");
        classViewArea.append(String.format("%-10s %-20s %-20s %-20s %-10s %-20s%n", "ClassID", "Class Name", "Instructor", "Schedule", "Status", "Enrollment Date"));
        classViewArea.append("--------------------------------------------------------------------------------------------\n");
        
        List<String[]> enrollments = readLinesAsRows(ENROLLMENT_FILE);
        List<String[]> classes = readLinesAsRows(CLASS_FILE);
        boolean any = false;

        for (String[] en : enrollments) {
            if (en.length >= 3 && en[0].equals(getUsername()) && en[2].equalsIgnoreCase("active")) { //check is user is active
                for (String[] c : classes) {
                    if (c.length >= 7 && c[0].equals(en[1])) {
                        classViewArea.append(String.format("%-10s %-20s %-20s %-20s %-10s %-20s%n",
                                c[0], c[1], c[2], c[3], en[2], en[3]));
                        any = true;
                        break;
                    }
                }
            }
        }

        if (!any) classViewArea.append("You have no active enrollments.\n");

        viewClassFrame.add(scroll, BorderLayout.CENTER);
        WindowNavigation.show(viewClassFrame, parent);
    }
    
    private void searchClass(JFrame parent){
        JFrame searchClassFrame = new JFrame("Search for Classes");
        searchClassFrame.setSize(650, 450);
        searchClassFrame.setLayout(new BorderLayout());
        
        JPanel top = new JPanel();
        JTextField searchField = new JTextField(20);
        JButton searchButton = new JButton("Search");
        top.add(new JLabel("Search by class name / instructor:"));
        top.add(searchField);
        top.add(searchButton);
        
        JTextArea classSearchArea = new JTextArea();
        classSearchArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(classSearchArea);
        
        searchClassFrame.add(top, BorderLayout.NORTH);
        searchClassFrame.add(scroll, BorderLayout.CENTER);
        
        searchButton.addActionListener(e -> { //search variable for terms
            String term = searchField.getText().trim().toLowerCase();
            classSearchArea.setText("");
            classSearchArea.append(String.format("%-10s %-20s %-20s %-20s %-10s %-10s %-10s%n", "ClassID", "Class Name", "Instructor", "Schedule", "Cap", "Enrolled", "Price"));
            classSearchArea.append("------------------------------------------------------------------------------------------------------------------\n");

            List<String[]> classes = readLinesAsRows(CLASS_FILE);
            boolean found = false;
            for (String[] c : classes) {
                if (c.length >= 7) {
                    if (term.isEmpty()
                            || c[1].toLowerCase().contains(term)
                            || c[2].toLowerCase().contains(term)) {
                        classSearchArea.append(String.format("%-10s %-20s %-20s %-20s %-10s %-10s %-10s%n",
                                c[0], c[1], c[2], c[3], c[4], c[5], c[6]));
                        found = true;
                    }
                }
            }
            if (!found) classSearchArea.append("No matching classes found.\n");
        });

        WindowNavigation.show(searchClassFrame, parent);
    }
    
    private void rescheduleClass(JFrame parent){
        JFrame rescheduleClassFrame = new JFrame("Reschedule Your Classes");
        rescheduleClassFrame.setSize(500, 250);
        rescheduleClassFrame.setLayout(new GridLayout(3, 2, 10, 10));
        
        JTextField oldIdField = new JTextField();
        JTextField newIdField = new JTextField();
        JButton confirm = new JButton("Reschedule");
        JButton cancel = new JButton ("Cancel");
        
        rescheduleClassFrame.add(new JLabel("Current Class ID:"));
        rescheduleClassFrame.add(oldIdField);
        rescheduleClassFrame.add(new JLabel("New Class ID:"));
        rescheduleClassFrame.add(newIdField);
        rescheduleClassFrame.add(confirm);
        rescheduleClassFrame.add(cancel);
        
        cancel.addActionListener(e -> rescheduleClassFrame.dispose()); //cancel button functionality

        confirm.addActionListener(e -> {
            String oldId = oldIdField.getText().trim();
            String newId = newIdField.getText().trim();

            if (oldId.isEmpty() || newId.isEmpty()) {
                JOptionPane.showMessageDialog(rescheduleClassFrame, "Please fill in both Class IDs.");
                return;
            }
            if (!isEnrolled(getUsername(), oldId)) {
                JOptionPane.showMessageDialog(rescheduleClassFrame, "You are not enrolled in class " + oldId);
                return;
            }

            String[] newClass = null;
            for (String[] c : readLinesAsRows(CLASS_FILE)) {
                if (c.length >= 7 && c[0].equalsIgnoreCase(newId)) { newClass = c; break; }
            }
            if (newClass == null) {
                JOptionPane.showMessageDialog(rescheduleClassFrame, "New Class ID not found.");
                return;
            }
            int newCap      = parseIntSafe(newClass[4]);
            int newEnrolled = countActiveEnrollments(newId);
            if (newEnrolled >= newCap) {
                JOptionPane.showMessageDialog(rescheduleClassFrame, "New class is full.");
                return;
            }
            if (isEnrolled(getUsername(), newId)) {
                JOptionPane.showMessageDialog(rescheduleClassFrame, "You are already enrolled in the new class.");
                return;
            }

            try {
                // Update enrollment file
                List<String> lines = Files.readAllLines(Paths.get(ENROLLMENT_FILE));
                for (int i = 0; i < lines.size(); i++) {
                    String[] p = lines.get(i).split(", ");
                    if (p.length >= 3 && p[0].equals(getUsername()) && p[1].equals(oldId)) {
                        p[1] = newId;
                        lines.set(i, String.join(", ", p));
                        break;
                    }
                }
                Files.write(Paths.get(ENROLLMENT_FILE), lines);

                // Update class enrolled counts
                List<String> classLines = ClassFileStore.read(Paths.get(CLASS_FILE));
                for (int i = 0; i < classLines.size(); i++) {
                    String[] p = classLines.get(i).split(", ");
                    if (p.length >= 7 && p[0].equals(oldId)) {
                        int newCount = Math.max(0, parseIntSafe(p[5]) - 1);
                        p[5] = withSuffix(newCount, p[5]);
                        classLines.set(i, String.join(", ", p));
                    } else if (p.length >= 7 && p[0].equals(newId)) {
                        int newCount = parseIntSafe(p[5]) + 1;
                        p[5] = withSuffix(newCount, p[5]);
                        classLines.set(i, String.join(", ", p));
                    }
                }
                ClassFileStore.write(Paths.get(CLASS_FILE), classLines);

                JOptionPane.showMessageDialog(rescheduleClassFrame, "Rescheduled from " + oldId + " to " + newId + ".");
                rescheduleClassFrame.dispose();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(rescheduleClassFrame, "Error rescheduling: " + ex.getMessage());
            }
        });

        WindowNavigation.show(rescheduleClassFrame, parent);
    }
    
    private void cancelClass(JFrame parent){
        JFrame cancelClassFrame = new JFrame("Cancel Class");
        cancelClassFrame.setSize(500, 200);
        cancelClassFrame.setLayout(new GridLayout(2, 2, 10, 10));
        
        JTextField classIdField = new JTextField();
        JButton cancelButton = new JButton("Cancel Enrollment");
        
        cancelClassFrame.add(new JLabel("Class ID to cancel:")); //enter class id to cancel
        cancelClassFrame.add(classIdField);
        cancelClassFrame.add(cancelButton);

        cancelButton.addActionListener(e -> {
            String classId = classIdField.getText().trim();
            if (classId.isEmpty()) {
                JOptionPane.showMessageDialog(cancelClassFrame, "Please enter a Class ID.");
                return;
            }
            if (!isEnrolled(getUsername(), classId)) {
                JOptionPane.showMessageDialog(cancelClassFrame, "You are not enrolled in class " + classId); //validation for if student is in the class
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(cancelClassFrame, //confirmation to cancel class
                    "Cancel enrollment in class " + classId + "?",
                    "Confirm", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            try {
                List<String> lines = Files.readAllLines(Paths.get(ENROLLMENT_FILE));
                lines.removeIf(l -> {
                    String[] p = l.split(", ");
                    return p.length >= 3 && p[0].equals(getUsername()) && p[1].equals(classId);
                });
                Files.write(Paths.get(ENROLLMENT_FILE), lines);

                // Decrease enrolled count
                List<String> classLines = ClassFileStore.read(Paths.get(CLASS_FILE));
                for (int i = 0; i < classLines.size(); i++) {
                    String[] p = classLines.get(i).split(", ");
                    if (p.length >= 7 && p[0].equals(classId)) {
                        int newCount = Math.max(0, parseIntSafe(p[5]) - 1);
                        p[5] = withSuffix(newCount, p[5]);
                        classLines.set(i, String.join(", ", p));
                        break;
                    }
                }
                ClassFileStore.write(Paths.get(CLASS_FILE), classLines);

                JOptionPane.showMessageDialog(cancelClassFrame, "Enrollment in " + classId + " cancelled.");
                cancelClassFrame.dispose();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(cancelClassFrame, "Error cancelling: " + ex.getMessage());
            }
        });

        WindowNavigation.show(cancelClassFrame, parent);
    }
    
    private void makePayment(JFrame parent){
        JFrame makePaymentFrame = new JFrame("Make Payment");
        makePaymentFrame.setSize(500, 320);
        makePaymentFrame.setLayout(new BorderLayout());

        JPanel inputPanel = new JPanel(new GridLayout(2, 3, 10, 10));
        JTextField classIdField = new JTextField();
        JTextField amountField = new JTextField();
        JButton payButton = new JButton("Pay");

        inputPanel.add(new JLabel("Class ID:"));
        inputPanel.add(classIdField);
        inputPanel.add(new JLabel("Amount (RM):"));
        inputPanel.add(amountField);
        inputPanel.add(new JLabel(""));
        inputPanel.add(payButton);

        JTextArea info = new JTextArea();
        info.setEditable(false);
        info.append("Your outstanding fees:\n");

        boolean anyOutstanding = false;
        for (String[] en : readLinesAsRows(ENROLLMENT_FILE)) {
            if (en.length >= 3 && en[0].equals(getUsername()) && en[2].equalsIgnoreCase("active")) {
                String classId = en[1];
                for (String[] c : readLinesAsRows(CLASS_FILE)) {
                    if (c.length >= 7 && c[0].equals(classId)) {
                        double fee = parseFee(c[6]);
                        double paid = paidAmountFor(getUsername(), classId);
                        double remaining = fee - paid;
                        if (remaining > 0.005) { // still owes
                            info.append(" - " + c[0] + " (" + c[1] + ") : Fee RM " + String.format("%.2f", fee) + " | Paid RM " + String.format("%.2f", paid) + " | Remaining RM " + String.format("%.2f", remaining) + "\n");
                            anyOutstanding = true;
                        }
                    }
                }
            }
        }
        if (!anyOutstanding) {
            info.append("No outstanding fees. All enrolled classes are fully paid.\n");
        }

        makePaymentFrame.add(new JScrollPane(info), BorderLayout.CENTER);
        makePaymentFrame.add(inputPanel, BorderLayout.SOUTH);

        payButton.addActionListener(e -> {
            String classId = classIdField.getText().trim();
            String amountStr = amountField.getText().trim();

            if (classId.isEmpty() || amountStr.isEmpty()) {
                JOptionPane.showMessageDialog(makePaymentFrame, "Please fill in both fields.");
                return;
            }
            if (!isEnrolled(getUsername(), classId)) {
                JOptionPane.showMessageDialog(makePaymentFrame, "You are not enrolled in class " + classId);
                return;
            }

            String[] targetClass = null;
            for (String[] c : readLinesAsRows(CLASS_FILE)) {
                if (c.length >= 7 && c[0].equals(classId)) { targetClass = c; break; }
            }
            if (targetClass == null) {
                JOptionPane.showMessageDialog(makePaymentFrame, "Class not found.");
                return;
            }

            double fee;
            double amount;
            try {
                fee = parseFee(targetClass[6]);
                amount = Double.parseDouble(amountStr);
                if (amount <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(makePaymentFrame, "Invalid amount.");
                return;
            }

            double paid = paidAmountFor(getUsername(), classId);
            double remaining = fee - paid;

            if (remaining <= 0.005) {
                JOptionPane.showMessageDialog(makePaymentFrame, "This class is already fully paid (RM " + String.format("%.2f", fee) + ").");
                return;
            }
            if (amount > remaining + 0.005) {
                JOptionPane.showMessageDialog(makePaymentFrame, "Amount exceeds remaining balance. Remaining: RM " + String.format("%.2f", remaining));
                return;
            }

            String paymentId = generateId("P", PAYMENT_FILE);
            String date = LocalDate.now().format(DateTimeFormatter.ISO_DATE);

            try (BufferedWriter w = new BufferedWriter(new FileWriter(PAYMENT_FILE, true))) {
                w.write(String.format("%s, %s, %s, %.2f, %s, paid", paymentId, getUsername(), classId, amount, date));
                w.newLine();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(makePaymentFrame, "Error saving payment: " + ex.getMessage());
                return;
            }

            double newRemaining = remaining - amount;
            String msg = "Payment " + paymentId + " of RM " + String.format("%.2f", amount) + " recorded.";
            if (newRemaining <= 0.005) {
                msg += "\nClass " + classId + " is now fully paid.";
            } else {
                msg += "\nRemaining balance for " + classId + ": RM " + String.format("%.2f", newRemaining);
            }
            JOptionPane.showMessageDialog(makePaymentFrame, msg);
            makePaymentFrame.dispose();
        });

        WindowNavigation.show(makePaymentFrame, parent);
    }
    
    private void searchPayment(JFrame parent){
        JFrame searchPaymentFrame = new JFrame("Search Payment");
        searchPaymentFrame.setSize(600, 400);
        searchPaymentFrame.setLayout(new BorderLayout());
        
        JPanel top = new JPanel();
        JTextField searchField = new JTextField(15);
        JButton searchButton = new JButton("Search");
        top.add(new JLabel("Payment ID or Class ID:"));
        top.add(searchField);
        top.add(searchButton);
        
        JTextArea paymentSearchArea = new JTextArea();
        paymentSearchArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(paymentSearchArea);
        
        searchPaymentFrame.add(top, BorderLayout.NORTH);
        searchPaymentFrame.add(scroll, BorderLayout.CENTER);
        
        searchButton.addActionListener(e -> {
            String term = searchField.getText().trim();
            paymentSearchArea.setText("");
            paymentSearchArea.append(String.format("%-10s %-10s %-10s %-12s %-10s %-10s%n",
                    "PayID", "ClassID", "Amount", "Date", "Status", "User"));
            paymentSearchArea.append("---------------------------------------------------------------\n");

            boolean found = false;
            for (String[] p : readLinesAsRows(PAYMENT_FILE)) {
                if (p.length >= 6 && p[1].equals(getUsername())) {
                    if (p[0].equalsIgnoreCase(term) || p[2].equalsIgnoreCase(term)) {
                        paymentSearchArea.append(String.format("%-10s %-10s %-10s %-10s %-12s %-8s%n",
                                p[0], p[2], p[3], p[4], p[5], p[1]));
                        found = true;
                    }
                }
            }
            if (!found) paymentSearchArea.append("No matching payments found.\n");
        });

        WindowNavigation.show(searchPaymentFrame, parent);
    }
    
    private void paymentHistory(JFrame parent){
        JFrame paymentHistoryFrame = new JFrame("Your Payment History");
        paymentHistoryFrame.setSize(650, 450);
        paymentHistoryFrame.setLayout(new BorderLayout());

        JTextArea paymentHistoryArea = new JTextArea();
        paymentHistoryArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(paymentHistoryArea);

        paymentHistoryArea.append("=== YOUR PAYMENT HISTORY ===\n");
        paymentHistoryArea.append(String.format("%-10s %-10s %-10s %-12s %-8s%n",
                "PayID", "ClassID", "Amount", "Date", "Status"));
        paymentHistoryArea.append("-----------------------------------------------------\n");

        boolean any = false;
        Set<String> classesTouched = new LinkedHashSet<>();
        for (String[] p : readLinesAsRows(PAYMENT_FILE)) {
            if (p.length >= 6 && p[1].equals(getUsername())) {
                paymentHistoryArea.append(String.format("%-10s %-10s %-10s %-12s %-8s%n", p[0], p[2], p[3], p[4], p[5]));
                classesTouched.add(p[2]);
                any = true;
            }
        }
        if (!any) {
            paymentHistoryArea.append("You haven't made any payment yet.\n");
        } else {
            paymentHistoryArea.append("\n=== BALANCE PER CLASS ===\n");
            for (String classId : classesTouched) {
                String className = classId;
                double fee = 0;
                for (String[] c : readLinesAsRows(CLASS_FILE)) {
                    if (c.length >= 7 && c[0].equals(classId)) {
                        className = c[1];
                        fee = parseFee(c[6]);
                        break;
                    }
                }
                double paid = paidAmountFor(getUsername(), classId);
                double remaining = Math.max(0, fee - paid);
                paymentHistoryArea.append(String.format( " - %s (%s): Fee RM %.2f | Paid RM %.2f | Remaining RM %.2f%n", classId, className, fee, paid, remaining));
            }
        }

        paymentHistoryFrame.add(scrollPane, BorderLayout.CENTER);
        WindowNavigation.show(paymentHistoryFrame, parent);
    }
    
    private void addRating(JFrame parent){
        JFrame addRatingFrame = new JFrame("Rate an Instructor");
        addRatingFrame.setSize(500, 400);
        addRatingFrame.setLayout(new BorderLayout());
        
        JPanel form = new JPanel(new GridLayout(5, 2, 10, 10));
        
        JTextField classIdField = new JTextField();
        JComboBox<Integer> ratingCombo = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});
        JTextArea commentArea = new JTextArea(4, 20);
        JButton submit = new JButton("Submit Rating");
        
        form.add(new JLabel("Class ID (from your enrollments): "));
        form.add(classIdField);
        form.add(new JLabel("Rating (1-5):"));
        form.add(ratingCombo);
        form.add(new JLabel("Comment:"));
        form.add(new JScrollPane(commentArea));
        form.add(new JLabel(""));
        form.add(submit);
        
        addRatingFrame.add(form, BorderLayout.CENTER);
        
        submit.addActionListener(e -> {
            String classId = classIdField.getText().trim();
            if (classId.isEmpty()) {
                JOptionPane.showMessageDialog(addRatingFrame, "Please enter a Class ID.");
                return;
            }
            if (!isEnrolled(getUsername(), classId)) {
                JOptionPane.showMessageDialog(addRatingFrame, "You can only rate classes you are enrolled in.");
                return;
            }

            try {
                if (!new AttendanceService().canRate(getUsername(), classId)) {
                    JOptionPane.showMessageDialog(addRatingFrame, "You can rate a class after the Attendance Officer marks you Present or Late.");
                    return;
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(addRatingFrame, "Could not verify your attendance: " + ex.getMessage());
                return;
            }

            String instructor = null;
            for (String[] c : readLinesAsRows(CLASS_FILE)) {
                if (c.length >= 7 && c[0].equals(classId)) { instructor = c[2]; break; }
            }
            if (instructor == null) {
                JOptionPane.showMessageDialog(addRatingFrame, "Class not found.");
                return;
            }

            int rating = (Integer) ratingCombo.getSelectedItem();
            String comment = commentArea.getText().trim().replace(",", ";");
            String ratingId = generateId("R", RATING_FILE);
            String date = LocalDate.now().format(DateTimeFormatter.ISO_DATE);

            try (BufferedWriter w = new BufferedWriter(new FileWriter(RATING_FILE, true))) {
                w.write(String.format("%s, %s, %s, %s, %d, %s, %s", ratingId, getUsername(), instructor, classId, rating, comment.isEmpty() ? "-" : comment, date));
                w.newLine();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(addRatingFrame, "Error saving rating: " + ex.getMessage());
                return;
            }

            JOptionPane.showMessageDialog(addRatingFrame, "Rating submitted for " + instructor + " (" + rating + "/5).");
            addRatingFrame.dispose();
        });

        WindowNavigation.show(addRatingFrame, parent);
    }
    
    private void viewRating(JFrame parent){
        JFrame viewRatingFrame = new JFrame("Your Feedback History");
        viewRatingFrame.setSize(700, 400);
        viewRatingFrame.setLayout(new BorderLayout());

        JTextArea viewRatingArea = new JTextArea();
        viewRatingArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(viewRatingArea);

        viewRatingArea.append("=== YOUR SUBMITTED RATINGS ===\n");
        viewRatingArea.append(String.format("%-8s %-10s %-15s %-10s %-8s %-25s %-12s%n", "RateID", "ClassID", "Instructor", "Rating", "/5", "Comment", "Date"));
        
        boolean any = false;
        for (String[] r : readLinesAsRows(RATING_FILE)) {
            if (r.length >= 7 && r[1].equals(getUsername())) {
                viewRatingArea.append(String.format("%-8s %-10s %-15s %-10s %-8s %-25s %-12s%n", r[0], r[3], r[2], r[4], "", r[5], r[6]));
                any = true;
            }
        }
        if (!any) viewRatingArea.append("You have not submitted any ratings yet.\n");

        viewRatingFrame.add(scroll, BorderLayout.CENTER);
        WindowNavigation.show(viewRatingFrame, parent);
    }
    
    public void logout() {
        int choice = JOptionPane.showConfirmDialog(null, 
            "Would you like to logout " + getUsername() + "?", 
            "Logout", 
            JOptionPane.YES_NO_OPTION);
        
        if (choice == JOptionPane.YES_OPTION) {
            this.email = null;
            this.username = null;
            this.password = null;
            this.role = null;
            if (currentFrame != null) {
                currentFrame.dispose();
            }
        }
    }
    
    public void updateProfile() {
        updateProfile(currentFrame);
    }

    private void updateProfile(JFrame parent) {
        JFrame updateFrame = new JFrame("Update Profile");
        updateFrame.setSize(400, 200);
        updateFrame.setLayout(new GridLayout(4, 2, 10, 10));

        JLabel fieldLabel = new JLabel("Select field to update:");
        JComboBox<String> fieldCombo = new JComboBox<>(new String[]{"Email", "Username", "Password"});
        JLabel verifyUserLabel = new JLabel("Verify Username:");
        JTextField verifyUserField = new JTextField();
        JLabel verifyPassLabel = new JLabel("Verify Password:");
        JPasswordField verifyPassField = new JPasswordField();
        JButton proceedButton = new JButton("Proceed");
        JButton cancelButton = new JButton("Cancel");

        updateFrame.add(fieldLabel);
        updateFrame.add(fieldCombo);
        updateFrame.add(verifyUserLabel);
        updateFrame.add(verifyUserField);
        updateFrame.add(verifyPassLabel);
        updateFrame.add(verifyPassField);
        updateFrame.add(proceedButton);
        updateFrame.add(cancelButton);

        proceedButton.addActionListener(e -> {
            String verifyUsername = verifyUserField.getText();
            String verifyPassword = new String(verifyPassField.getPassword());
            String selectedField = (String) fieldCombo.getSelectedItem();

            if (verifyUsername.isEmpty() || verifyPassword.isEmpty()) {
                JOptionPane.showMessageDialog(updateFrame, "Please enter both username and password");
                return;
            }

            String credentialsFile = "credentials.txt";
            try (BufferedReader reader = new BufferedReader(new FileReader(credentialsFile))) {
                // Read all lines into a list
                List<String> lines = Files.readAllLines(Paths.get(credentialsFile));
                boolean found = false;

                for (int i = 0; i < lines.size(); i++) {
                    String[] credentials = lines.get(i).split(", ");
                    if (credentials.length >= 4 && credentials[1].equals(verifyUsername) && credentials[2].equals(verifyPassword)) {
                        found = true;
                        // Open update dialog and get updated line
                        String updatedLine = openUpdateDialog(updateFrame, selectedField, credentials);
                        if (updatedLine != null) {
                            lines.set(i, updatedLine);
                        }
                        break;
                    }
                }

                if (found) {
                    // Write all lines back to file, preserving all users
                    Files.write(Paths.get(credentialsFile), lines);
                    JOptionPane.showMessageDialog(updateFrame, "Profile updated successfully.");
                    updateFrame.dispose();
                } else {
                    JOptionPane.showMessageDialog(updateFrame, "Incorrect username/password.");
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(updateFrame, "Error reading credentials: " + ex.getMessage());
            }
        });

        cancelButton.addActionListener(e -> updateFrame.dispose());
        WindowNavigation.show(updateFrame, parent);
    }

    // Helper method to handle the update logic
    private String openUpdateDialog(JFrame parentFrame, String selectedField, String[] credentials) {
        final String[] updatedLine = {null};

        JDialog dialog = new JDialog(parentFrame, "Update " + selectedField, true);
        dialog.setSize(350, 150);
        dialog.setLayout(new BorderLayout());
        dialog.setLocationRelativeTo(parentFrame);

        JPanel inputPanel = new JPanel();
        JLabel newValueLabel = new JLabel("New " + selectedField + ":");
        JTextField newValueField = selectedField.equals("Password") ? new JPasswordField() : new JTextField();

        inputPanel.add(newValueLabel);
        inputPanel.add(newValueField);

        JButton updateButton = new JButton("Update");

        dialog.add(inputPanel, BorderLayout.CENTER);
        JButton backButton = new JButton("Back");
        backButton.addActionListener(event -> dialog.dispose());
        JPanel actions = new JPanel();
        actions.add(updateButton);
        actions.add(backButton);
        dialog.add(actions, BorderLayout.SOUTH);

        updateButton.addActionListener(ev -> {
            String newValue = newValueField.getText().trim();
            if (newValue.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please enter a new value");
                return;
            }

            // Check if updating username and if new username already exists
            if ("username".equalsIgnoreCase(selectedField)) {
                String credentialsFile = "credentials.txt";
                try {
                    List<String> lines = Files.readAllLines(Paths.get(credentialsFile));
                    for (String line : lines) {
                        String[] parts = line.split(", ");
                        if (parts.length >= 4) {
                            String existingUsername = parts[1];
                            // If username matches the new one and is not the current user's username
                            if (existingUsername.equals(newValue) && !existingUsername.equals(credentials[1])) {
                                JOptionPane.showMessageDialog(dialog, "Username already exists. Please choose a different username.");
                                return; // stop here, don't update or close dialog
                            }
                        }
                    }
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(dialog, "Error reading credentials: " + ex.getMessage());
                    return; // stop here, don't update or close dialog
                }
            }

            String newLine = switch(selectedField.toLowerCase()) {
                case "email" -> newValue + ", " + credentials[1] + ", " + credentials[2] + ", " + credentials[3];
                case "username" -> credentials[0] + ", " + newValue + ", " + credentials[2] + ", " + credentials[3];
                case "password" -> credentials[0] + ", " + credentials[1] + ", " + newValue + ", " + credentials[3];
                default -> String.join(", ", credentials);
            };

            if (credentials.length > 4) {
                newLine += ", " + credentials[4];
            }

            updatedLine[0] = newLine;

            JOptionPane.showMessageDialog(dialog, selectedField + " updated successfully!");
            dialog.dispose();
        });

        dialog.setVisible(true);

        return updatedLine[0];
    }
}

/*private void lockUserAccount() {
            JFrame lockFrame = new JFrame("Lock User Account");
            lockFrame.setSize(500, 400);
            lockFrame.setLayout(new BorderLayout());

            JTextArea userTextArea = new JTextArea();
            userTextArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(userTextArea);
        
            JPanel inputPanel = new JPanel();
            JTextField usernameField = new JTextField(15);
            JButton lockButton = new JButton("Lock Account");
            JButton unlockButton = new JButton("Unlock Account");
        
            inputPanel.add(new JLabel("Username:"));
            inputPanel.add(usernameField);
            inputPanel.add(lockButton);
            inputPanel.add(unlockButton);
        
            try {
                List<String> userLines = Files.readAllLines(Paths.get("credentials.txt"));
                userTextArea.append(String.format("%-20s %-15s %-10s %-10s%n", "Email", "Username", "Role", "Status"));
                userTextArea.append("-------------------------------------------------\n");
            
                for (String line : userLines) {
                    String[] credentials = line.split(", ");
                    if (credentials.length >= 4) {
                        String status = (credentials.length > 4 && credentials[4].equals("locked")) ? "locked" : "active";
                        userTextArea.append(String.format("%-20s %-15s %-10s %-10s%n", 
                            credentials[0], credentials[1], credentials[3], status));
                    }
                }
            } catch (IOException e) {
                JOptionPane.showMessageDialog(lockFrame, "Error reading user data");
            }
        
            lockFrame.add(scrollPane, BorderLayout.CENTER);
            lockFrame.add(inputPanel, BorderLayout.SOUTH);
        
            lockButton.addActionListener(e -> toggleAccountLock(usernameField.getText(), true, lockFrame));
            unlockButton.addActionListener(e -> toggleAccountLock(usernameField.getText(), false, lockFrame));
        
            lockFrame.setVisible(true);
        }*/
    
        /*private void toggleAccountLock(String username, boolean lock, JFrame parentFrame) {
            if (username.isEmpty()) {
                JOptionPane.showMessageDialog(parentFrame, "Please enter a username");
                return;
            }
        
            File credentialsFile = new File("credentials.txt");
            File tempFile = new File("temp_credentials.txt");
        
            try {
                List<String> lines = Files.readAllLines(credentialsFile.toPath());
                boolean userFound = false;
            
                try (BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile))) {
                    for (String line : lines) {
                        String[] parts = line.split(", ");
                        if (parts.length >= 4 && parts[1].equals(username)) {
                            userFound = true;
                        
                            if (lock) {
                                if (parts.length > 4 && parts[4].equals("locked")) {
                                    JOptionPane.showMessageDialog(parentFrame, "Account is already locked");
                                    return;
                                }
                                line = line + ", locked";
                            } else {
                                if (parts.length <= 4 || !parts[4].equals("locked")) {
                                    JOptionPane.showMessageDialog(parentFrame, "Account is not locked");
                                    return;
                                }
                                line = parts[0] + ", " + parts[1] + ", " + parts[2] + ", " + parts[3];
                                if (parts.length > 5) {
                                    for (int i = 5; i < parts.length; i++) {
                                        line += ", " + parts[i];
                                    }
                                }
                            }
                        }
                        writer.write(line);
                        writer.newLine();
                    }
                }
            
                if (userFound) {
                    Files.move(tempFile.toPath(), credentialsFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    JOptionPane.showMessageDialog(parentFrame, 
                        lock ? "Account locked successfully" : "Account unlocked successfully");
                    parentFrame.dispose();
                } else {
                    JOptionPane.showMessageDialog(parentFrame, "User not found");
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(parentFrame, "Error processing files: " + ex.getMessage());
            }
        }*/
    
        /*private void viewEncryptedData() {
            JFrame encryptedFrame = new JFrame("View Encrypted Data");
            encryptedFrame.setSize(600, 500);
            encryptedFrame.setLayout(new BorderLayout());
        
            JTextArea dataTextArea = new JTextArea();
            dataTextArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(dataTextArea);
        
            JButton closeButton = new JButton("Close");
        
            try {
                List<String> credentials = Files.readAllLines(Paths.get("credentials.txt"));
                dataTextArea.append("=== Encrypted User Credentials ===\n");
                for (String line : credentials) {
                    dataTextArea.append(line + "\n");
                }
            
                dataTextArea.append("\n=== Car Status Data ===\n");
                List<String> carStatus = Files.readAllLines(Paths.get("carStatus.txt"));
                for (String line : carStatus) {
                    dataTextArea.append(line + "\n");
                }
            
                dataTextArea.append("\n=== Payment Log ===\n");
                if (Files.exists(Paths.get("paymentLog.txt"))) {
                    List<String> paymentLog = Files.readAllLines(Paths.get("paymentLog.txt"));
                    for (String line : paymentLog) {
                        dataTextArea.append(line + "\n");
                    }
                }
            } catch (IOException e) {
                JOptionPane.showMessageDialog(encryptedFrame, "Error reading data files: " + e.getMessage());
            }
        
            encryptedFrame.add(scrollPane, BorderLayout.CENTER);
            encryptedFrame.add(closeButton, BorderLayout.SOUTH);
        
            closeButton.addActionListener(e -> encryptedFrame.dispose());
            encryptedFrame.setVisible(true);
        }*/
        
        /*private void updateUser() {
            JFrame updateFrame = new JFrame("Update User");
            updateFrame.setSize(600, 400);
            updateFrame.setLayout(new BorderLayout());
            
            JTextArea userTextArea = new JTextArea();
            userTextArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(userTextArea);
            
            JPanel inputPanel = new JPanel(new GridLayout(2, 2, 5, 5));
            JTextField usernameField = new JTextField(15);
            JComboBox<String> roleCombo = new JComboBox<>(new String[]{"customer", "salesman"});
            JButton updateButton = new JButton("Update Role");
            
            inputPanel.add(new JLabel("Username to update:"));
            inputPanel.add(usernameField);
            inputPanel.add(new JLabel("New Role:"));
            inputPanel.add(roleCombo);
            
            JPanel buttonPanel = new JPanel();
            buttonPanel.add(updateButton);
            
            try {
                List<String> userLines = Files.readAllLines(Paths.get("credentials.txt"));
                userTextArea.append(String.format("%-20s %-15s %-10s%n", "Email", "Username", "Role"));
                userTextArea.append("---------------------------------------------\n");
                
                for (String line : userLines) {
                    String[] credentials = line.split(", ");
                    if (credentials.length >= 4 && !credentials[3].equalsIgnoreCase("staff")) {
                        userTextArea.append(String.format("%-20s %-15s %-10s%n", 
                            credentials[0], credentials[1], credentials[3]));
                    }
                }
            } catch (IOException e) {
                JOptionPane.showMessageDialog(updateFrame, "Error reading user data");
            }
            
            updateFrame.add(scrollPane, BorderLayout.CENTER);
            updateFrame.add(inputPanel, BorderLayout.NORTH);
            updateFrame.add(buttonPanel, BorderLayout.SOUTH);
            
            updateButton.addActionListener(e -> {
                String usernameToUpdate = usernameField.getText();
                if (usernameToUpdate.isEmpty()) {
                    JOptionPane.showMessageDialog(updateFrame, "Please enter a username");
                    return;
                }
                
                String newRole = (String) roleCombo.getSelectedItem();
                File fileCredentials = new File("credentials.txt");
                
                try {
                    List<String> userLines = Files.readAllLines(fileCredentials.toPath());
                    List<String> updatedLines = new ArrayList<>();
                    boolean userFound = false;
                    
                    for (String line : userLines) {
                        String[] credentials = line.split(", ");
                        if (credentials.length >= 4 && credentials[1].equalsIgnoreCase(usernameToUpdate)) {
                            if (credentials[3].equalsIgnoreCase("staff")) {
                                JOptionPane.showMessageDialog(updateFrame, "Cannot update staff members.");
                                return;
                            }
                            
                            userFound = true;
                            credentials[3] = newRole;
                            line = String.join(", ", credentials);
                        }
                        updatedLines.add(line);
                    }
                    
                    if (userFound) {
                        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileCredentials))) {
                            for (String line : updatedLines) {
                                writer.write(line);
                                writer.newLine();
                            }
                        }
                        JOptionPane.showMessageDialog(updateFrame, "Role updated successfully");
                        updateFrame.dispose();
                    } else {
                        JOptionPane.showMessageDialog(updateFrame, "User not found or user is a staff member.");
                    }
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(updateFrame, "Error updating user: " + ex.getMessage());
                }
            });
            
            updateFrame.setVisible(true);
        }*/
        
        /*private void searchUser() {
            JFrame searchFrame = new JFrame("Search User");
            searchFrame.setSize(500, 400);
            searchFrame.setLayout(new BorderLayout());
            
            JPanel searchPanel = new JPanel();
            JTextField searchField = new JTextField(20);
            JButton searchButton = new JButton("Search");
            
            searchPanel.add(new JLabel("Search Username:"));
            searchPanel.add(searchField);
            searchPanel.add(searchButton);
            
            JTextArea resultArea = new JTextArea();
            resultArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(resultArea);
            
            searchFrame.add(searchPanel, BorderLayout.NORTH);
            searchFrame.add(scrollPane, BorderLayout.CENTER);
            
            searchButton.addActionListener(e -> {
                String searchTerm = searchField.getText();
                if (searchTerm.isEmpty()) {
                    JOptionPane.showMessageDialog(searchFrame, "Please enter a search term");
                    return;
                }
                
                resultArea.setText("");
                try {
                    List<String> userLines = Files.readAllLines(Paths.get("credentials.txt"));
                    boolean found = false;
                    
                    resultArea.append(String.format("%-20s %-15s %-10s%n", "Email", "Username", "Role"));
                    resultArea.append("---------------------------------------------\n");
                    
                    for (String line : userLines) {
                        String[] credentials = line.split(", ");
                        if (credentials.length >= 4 && credentials[1].toLowerCase().contains(searchTerm.toLowerCase())) {
                            resultArea.append(String.format("%-20s %-15s %-10s%n", 
                                credentials[0], credentials[1], credentials[3]));
                            found = true;
                        }
                    }
                    
                    if (!found) {
                        resultArea.append("No users found matching your search.\n");
                    }
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(searchFrame, "Error searching users: " + ex.getMessage());
                }
            });
            
            searchFrame.setVisible(true);
        }*/

        /*private void analyzeData() {
            JFrame analysisFrame = new JFrame("Data Analysis");
            analysisFrame.setSize(400, 300);
            analysisFrame.setLayout(new BorderLayout());
            
            JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 10, 10));
            
            JButton paymentAnalysisButton = new JButton("Payment Analysis");
            JButton feedbackAnalysisButton = new JButton("Feedback Analysis");
            JButton generateReportsButton = new JButton("Generate Reports");
            JButton backButton = new JButton("Back to main menu");
            
            buttonPanel.add(paymentAnalysisButton);
            buttonPanel.add(feedbackAnalysisButton);
            buttonPanel.add(generateReportsButton);
            buttonPanel.add(backButton);
            
            analysisFrame.add(buttonPanel, BorderLayout.CENTER);
            
            paymentAnalysisButton.addActionListener(e -> paymentAnalysis());
            feedbackAnalysisButton.addActionListener(e -> feedbackAnalysis());
            generateReportsButton.addActionListener(e -> generateReports());
            backButton.addActionListener(e -> analysisFrame.dispose());
            
            analysisFrame.setVisible(true);
        }

        private void paymentAnalysis() {
            JFrame paymentFrame = new JFrame("Payment Analysis");
            paymentFrame.setSize(600, 400);
            paymentFrame.setLayout(new BorderLayout());
            
            JTextArea paymentTextArea = new JTextArea();
            paymentTextArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(paymentTextArea);
            
            File carStatusFile = new File("carStatus.txt");
            File paymentLog = new File("paymentLog.txt");
            
            try {
                if (!paymentLog.exists()) {
                    paymentLog.createNewFile();
                }
                
                // Write contents from carStatus.txt to paymentLog.txt
                try (BufferedReader reader = new BufferedReader(new FileReader(carStatusFile));
                     BufferedWriter writer = new BufferedWriter(new FileWriter(paymentLog))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String[] carStatus = line.split(", ");
                        if (carStatus.length >= 7 && carStatus[4].equalsIgnoreCase("paid") && carStatus[6].equalsIgnoreCase("approved")) {
                            writer.write(String.format("%s, %s, %s", carStatus[0], carStatus[1], carStatus[5]));
                            writer.newLine();
                        }
                    }
                }
                
                // Read from paymentLog.txt to display
                try (BufferedReader reader = new BufferedReader(new FileReader(paymentLog))) {
                    String line;
                    paymentTextArea.append(String.format("%-10s %-20s %-20s%n", "CarID", "Model", "Seller"));
                    paymentTextArea.append("-------------------------------------------------------\n");
                    
                    while ((line = reader.readLine()) != null) {
                        String[] parts = line.split(", ");
                        if (parts.length >= 3) {
                            // Format each line with fixed-width columns
                            paymentTextArea.append(String.format("%-10s %-20s %-20s%n", 
                                parts[0].trim(), parts[1].trim(), parts[2].trim()));
                        }
                    }
                }
            } catch (IOException e) {
                JOptionPane.showMessageDialog(paymentFrame, "Error processing payment data: " + e.getMessage());
            }
            
            paymentFrame.add(scrollPane, BorderLayout.CENTER);
            paymentFrame.setVisible(true);
        }
        
        private void feedbackAnalysis() {
            JFrame feedbackFrame = new JFrame("Feedback Analysis");
            feedbackFrame.setSize(600, 400);
            feedbackFrame.setLayout(new BorderLayout());
            
            JTextArea feedbackTextArea = new JTextArea();
            feedbackTextArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(feedbackTextArea);
            
            File feedbackLog = new File("feedbackLog.txt");
            if (!feedbackLog.exists()) {
                JOptionPane.showMessageDialog(feedbackFrame, "No feedback available");
                feedbackFrame.dispose();
                return;
            }
            
            try (BufferedReader reader = new BufferedReader(new FileReader(feedbackLog))) {
                String line;
                feedbackTextArea.append("Customer Feedback:\n");
                feedbackTextArea.append("-------------------------------------------------------\n");
                while ((line = reader.readLine()) != null) {
                    feedbackTextArea.append(line + "\n");
                }
            } catch (IOException e) {
                JOptionPane.showMessageDialog(feedbackFrame, "Error reading feedback: " + e.getMessage());
            }
            
            feedbackFrame.add(scrollPane, BorderLayout.CENTER);
            feedbackFrame.setVisible(true);
        }
        
        private void generateReports() {
            System.out.println("DEBUG: generateReports() called");
            JFrame reportFrame = new JFrame("Generate Reports");
            reportFrame.setSize(500, 300);
            reportFrame.setLayout(new BorderLayout());

            JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 10, 10));

            JButton salesReportButton = new JButton("Sales Report");
            JButton inventoryReportButton = new JButton("Inventory Report");
            JButton userReportButton = new JButton("User Activity Report");
            JButton feedbackReportButton = new JButton("Feedback Summary Report");

            buttonPanel.add(salesReportButton);
            buttonPanel.add(inventoryReportButton);
            buttonPanel.add(userReportButton);
            buttonPanel.add(feedbackReportButton);

            reportFrame.add(new JLabel("Select Report Type:", JLabel.CENTER), BorderLayout.NORTH);
            reportFrame.add(buttonPanel, BorderLayout.CENTER);

            salesReportButton.addActionListener(e -> generateSalesReport());
            inventoryReportButton.addActionListener(e -> generateInventoryReport());
            userReportButton.addActionListener(e -> generateUserActivityReport());
            feedbackReportButton.addActionListener(e -> generateFeedbackReport());

            reportFrame.setVisible(true);
        }

        private void generateSalesReport() {
            JFrame reportFrame = new JFrame("Sales Report");
            reportFrame.setSize(600, 400);
            reportFrame.setLayout(new BorderLayout());

            JTextArea reportArea = new JTextArea();
            reportArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(reportArea);

            try {
                List<String> paymentLines = Files.readAllLines(Paths.get("paymentLog.txt"));
                List<String> carLines = Files.readAllLines(Paths.get("carStatus.txt"));

                reportArea.append("=== SALES REPORT ===\n");
                reportArea.append(String.format("%-10s %-15s %-15s %-10s %-10s%n", 
                    "CarID", "Model", "Seller", "Price", "Status"));
                reportArea.append("------------------------------------------------------------\n");

                double totalRevenue = 0;
                int totalSales = 0;

                for (String paymentLine : paymentLines) {
                    String[] paymentData = paymentLine.split(", ");
                    if (paymentData.length >= 3) {
                        String carId = paymentData[0];
                        String model = paymentData[1];
                        String seller = paymentData[2];

                        // Find the car details to get price
                        for (String carLine : carLines) {
                            String[] carData = carLine.split(", ");
                            if (carData.length >= 7 && carData[0].equals(carId)) {
                                String price = carData[3];
                                String status = carData[4];

                                reportArea.append(String.format("%-10s %-15s %-15s %-10s %-10s%n", 
                                    carId, model, seller, price, status));

                                try {
                                    totalRevenue += Double.parseDouble(price);
                                    totalSales++;
                                } catch (NumberFormatException e) {
                                    // Skip if price is not a valid number
                                }
                                break;
                            }
                        }
                    }
                }

                reportArea.append("\n=== SUMMARY ===\n");
                reportArea.append(String.format("Total Sales: %d%n", totalSales));
                reportArea.append(String.format("Total Revenue: RM%.2f%n", totalRevenue));

            } catch (IOException e) {
                JOptionPane.showMessageDialog(reportFrame, "Error generating sales report: " + e.getMessage());
            }

            JButton saveButton = new JButton("Save Report");
            saveButton.addActionListener(e -> saveReportToFile(reportArea.getText(), "sales_report.txt"));

            reportFrame.add(scrollPane, BorderLayout.CENTER);
            reportFrame.add(saveButton, BorderLayout.SOUTH);
            reportFrame.setVisible(true);
        }

        private void generateInventoryReport() {
            JFrame reportFrame = new JFrame("Inventory Report");
            reportFrame.setSize(600, 400);
            reportFrame.setLayout(new BorderLayout());

            JTextArea reportArea = new JTextArea();
            reportArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(reportArea);

            try {
                List<String> carLines = Files.readAllLines(Paths.get("carStatus.txt"));

                reportArea.append("=== INVENTORY REPORT ===\n");
                reportArea.append(String.format("%-10s %-15s %-10s %-10s %-15s %-15s%n", 
                    "CarID", "Model", "Year", "Price", "Status", "Approval"));
                reportArea.append("--------------------------------------------------------------------\n");

                int availableCount = 0;
                int bookedCount = 0;
                int paidCount = 0;
                int totalCars = 0;

                for (String carLine : carLines) {
                    String[] carData = carLine.split(", ");
                    if (carData.length >= 7) {
                        reportArea.append(String.format("%-10s %-15s %-10s %-10s %-15s %-15s%n", 
                            carData[0], carData[1], carData[2], carData[3], carData[4], carData[6]));

                        totalCars++;
                        switch (carData[4].toLowerCase()) {
                            case "available":
                                availableCount++;
                                break;
                            case "booked":
                                bookedCount++;
                                break;
                            case "paid":
                                paidCount++;
                                break;
                        }
                    }
                }

                reportArea.append("\n=== SUMMARY ===\n");
                reportArea.append(String.format("Total Cars: %d%n", totalCars));
                reportArea.append(String.format("Available: %d%n", availableCount));
                reportArea.append(String.format("Booked: %d%n", bookedCount));
                reportArea.append(String.format("Paid: %d%n", paidCount));

            } catch (IOException e) {
                JOptionPane.showMessageDialog(reportFrame, "Error generating inventory report: " + e.getMessage());
            }

            JButton saveButton = new JButton("Save Report");
            saveButton.addActionListener(e -> saveReportToFile(reportArea.getText(), "inventory_report.txt"));

            reportFrame.add(scrollPane, BorderLayout.CENTER);
            reportFrame.add(saveButton, BorderLayout.SOUTH);
            reportFrame.setVisible(true);
        }

        private void generateUserActivityReport() {
            JFrame reportFrame = new JFrame("User Activity Report");
            reportFrame.setSize(600, 400);
            reportFrame.setLayout(new BorderLayout());

            JTextArea reportArea = new JTextArea();
            reportArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(reportArea);

            try {
                List<String> userLines = Files.readAllLines(Paths.get("credentials.txt"));
                List<String> ownershipLines = Files.exists(Paths.get("ownership.txt")) ? 
                    Files.readAllLines(Paths.get("ownership.txt")) : new ArrayList<>();

                reportArea.append("=== USER ACTIVITY REPORT ===\n");
                reportArea.append(String.format("%-15s %-15s %-10s %-15s %-10s%n", 
                    "Username", "Email", "Role", "Cars Owned", "Status"));
                reportArea.append("------------------------------------------------------------\n");

                int totalUsers = 0;
                int activeUsers = 0;
                int lockedUsers = 0;

                for (String userLine : userLines) {
                    String[] userData = userLine.split(", ");
                    if (userData.length >= 4) {
                        String username = userData[1];
                        String role = userData[3];
                        String status = (userData.length > 4 && userData[4].equals("locked")) ? "Locked" : "Active";

                        // Count cars owned by this user
                        int carsOwned = 0;
                        for (String ownershipLine : ownershipLines) {
                            String[] ownershipData = ownershipLine.split(", ");
                            if (ownershipData.length >= 2 && ownershipData[0].equals(username)) {
                                carsOwned++;
                            }
                        }

                        reportArea.append(String.format("%-15s %-15s %-10s %-15d %-10s%n", 
                            username, userData[0], role, carsOwned, status));

                        totalUsers++;
                        if (status.equals("Active")) {
                            activeUsers++;
                        } else {
                            lockedUsers++;
                        }
                    }
                }

                reportArea.append("\n=== SUMMARY ===\n");
                reportArea.append(String.format("Total Users: %d%n", totalUsers));
                reportArea.append(String.format("Active Users: %d%n", activeUsers));
                reportArea.append(String.format("Locked Users: %d%n", lockedUsers));

            } catch (IOException e) {
                JOptionPane.showMessageDialog(reportFrame, "Error generating user activity report: " + e.getMessage());
            }

            JButton saveButton = new JButton("Save Report");
            saveButton.addActionListener(e -> saveReportToFile(reportArea.getText(), "user_activity_report.txt"));

            reportFrame.add(scrollPane, BorderLayout.CENTER);
            reportFrame.add(saveButton, BorderLayout.SOUTH);
            reportFrame.setVisible(true);
        }

        private void generateFeedbackReport() {
            JFrame reportFrame = new JFrame("Feedback Summary Report");
            reportFrame.setSize(600, 400);
            reportFrame.setLayout(new BorderLayout());

            JTextArea reportArea = new JTextArea();
            reportArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(reportArea);

            File feedbackFile = new File("feedbackLog.txt");
            if (!feedbackFile.exists()) {
                JOptionPane.showMessageDialog(reportFrame, "No feedback available to generate report");
                reportFrame.dispose();
                return;
            }

            try {
                List<String> feedbackLines = Files.readAllLines(feedbackFile.toPath());

                reportArea.append("=== FEEDBACK SUMMARY REPORT ===\n");
                reportArea.append(String.format("%-10s %-15s %-20s %-30s%n", 
                    "CarID", "Username", "Feedback Excerpt", "Date"));
                reportArea.append("--------------------------------------------------------------------\n");

                int totalFeedback = 0;

                for (String line : feedbackLines) {
                    // Assuming format: "CarID: Username - Feedback text - Date"
                    String[] parts = line.split(" - ");
                    if (parts.length >= 3) {
                        String carUserPart = parts[0];
                        String feedbackText = parts[1];
                        String date = parts[2];

                        String[] carUser = carUserPart.split(": ");
                        String carId = carUser.length > 0 ? carUser[0] : "N/A";
                        String username = carUser.length > 1 ? carUser[1] : "N/A";

                        // Shorten feedback text for display
                        String excerpt = feedbackText.length() > 25 ? 
                            feedbackText.substring(0, 25) + "..." : feedbackText;

                        reportArea.append(String.format("%-10s %-15s %-20s %-30s%n", 
                            carId, username, excerpt, date));

                        totalFeedback++;
                    }
                }

                reportArea.append("\n=== SUMMARY ===\n");
                reportArea.append(String.format("Total Feedback Entries: %d%n", totalFeedback));

            } catch (IOException e) {
                JOptionPane.showMessageDialog(reportFrame, "Error generating feedback report: " + e.getMessage());
            }

            JButton saveButton = new JButton("Save Report");
            saveButton.addActionListener(e -> saveReportToFile(reportArea.getText(), "feedback_report.txt"));

            reportFrame.add(scrollPane, BorderLayout.CENTER);
            reportFrame.add(saveButton, BorderLayout.SOUTH);
            reportFrame.setVisible(true);
        }

        private void saveReportToFile(String reportContent, String fileName) {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setSelectedFile(new File(fileName));
            int userSelection = fileChooser.showSaveDialog(null);

            if (userSelection == JFileChooser.APPROVE_OPTION) {
                File fileToSave = fileChooser.getSelectedFile();
                try {
                    Files.write(fileToSave.toPath(), reportContent.getBytes());
                    JOptionPane.showMessageDialog(null, "Report saved successfully to: " + fileToSave.getAbsolutePath());
                } catch (IOException e) {
                    JOptionPane.showMessageDialog(null, "Error saving report: " + e.getMessage());
                }
            }
        }

            // Check for special role prefixes
            if (email.startsWith("/admin") && username.startsWith("/admin") && password.startsWith("/admin")) {
                role = "admin";
                email = email.substring(6); // Remove the prefix
                username = username.substring(6);
                password = password.substring(6);
            } 
            else if (email.startsWith("/sm") && username.startsWith("/sm") && password.startsWith("/sm")) {
                role = "salesman";
                email = email.substring(3);
                username = username.substring(3);
                password = password.substring(3);
            }
            else if (email.startsWith("/sf") && username.startsWith("/sf") && password.startsWith("/sf")) {
                role = "staff";
                email = email.substring(3);
                username = username.substring(3);
                password = password.substring(3);
            }

*/
