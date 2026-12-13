
import java.util.Scanner;
import com.mongodb.client.*;
import com.mongodb.client.model.Sorts;
import org.bson.Document;

// Vehicle Class
class Vehicle {

    int customerId, vehicleNumber, vehicleType, serviceType;
    long phoneNumber;

    String customerName, typeName, serviceName;

    int baseAmount, discount, finalAmount;

    // Method 1: Generate automatic customer ID
    void generateCustomerId(MongoCollection<Document> col) {

        Document last = col.find()
                .sort(Sorts.descending("customer_id"))
                .first();

        customerId = (last == null) ? 101 :
                last.getInteger("customer_id") + 1;
    }

    // Method 2: Check duplicate vehicle number
    boolean isDuplicate(MongoCollection<Document> col) {

        return col.find(
            new Document("vehicle_number", vehicleNumber)
        ).first() != null;
    }

    // Method 3: Get customer and vehicle details
    void getDetails(Scanner sc, MongoCollection<Document> col) {

        generateCustomerId(col);
        System.out.println("Customer ID: " + customerId);

        System.out.print("Enter Customer Name: ");
        customerName = sc.nextLine();

        // Validate phone number
        do {
            System.out.print("Enter 10 Digit Phone Number: ");
            phoneNumber = sc.nextLong();

            if (phoneNumber < 1000000000L ||
                phoneNumber > 9999999999L)
                System.out.println("Invalid Phone Number!");

        } while (phoneNumber < 1000000000L ||
                 phoneNumber > 9999999999L);

        // Validate vehicle number and check duplicate
        do {
            System.out.print("Enter 4 Digit Vehicle Number: ");
            vehicleNumber = sc.nextInt();

            if (vehicleNumber < 1000 || vehicleNumber > 9999) {
                System.out.println("Enter Exactly 4 Digits!");
                continue;
            }

            if (isDuplicate(col)) {
                System.out.println("Vehicle Already Registered!");
                continue;
            }

            break;

        } while (true);

        // Select vehicle type
        do {
            System.out.println("\n1. Car");
            System.out.println("2. Bike");
            System.out.print("Select Vehicle: ");
            vehicleType = sc.nextInt();

            if (vehicleType != 1 && vehicleType != 2)
                System.out.println("Invalid Choice!");

        } while (vehicleType != 1 && vehicleType != 2);

        typeName = (vehicleType == 1) ? "Car" : "Bike";

        // Display service menu
        System.out.println("\n1. General Service");
        System.out.println("2. Oil Change");
        System.out.println("3. Water Wash");
        System.out.println("4. Engine Checkup");
        System.out.println("5. Brake Service");

        do {
            System.out.print("Select Service: ");
            serviceType = sc.nextInt();

            if (serviceType < 1 || serviceType > 5)
                System.out.println("Invalid Service!");

        } while (serviceType < 1 || serviceType > 5);
    }

    // Method 4: Calculate service charge and discount
    void calculateBill(Scanner sc) {

        if (vehicleType == 1) {

            switch (serviceType) {
                case 1: baseAmount = 1500; serviceName = "General Service"; break;
                case 2: baseAmount = 800; serviceName = "Oil Change"; break;
                case 3: baseAmount = 500; serviceName = "Water Wash"; break;
                case 4: baseAmount = 1200; serviceName = "Engine Checkup"; break;
                case 5: baseAmount = 1000; serviceName = "Brake Service"; break;
            }

        } else {

            switch (serviceType) {
                case 1: baseAmount = 700; serviceName = "General Service"; break;
                case 2: baseAmount = 350; serviceName = "Oil Change"; break;
                case 3: baseAmount = 200; serviceName = "Water Wash"; break;
                case 4: baseAmount = 500; serviceName = "Engine Checkup"; break;
                case 5: baseAmount = 400; serviceName = "Brake Service"; break;
            }
        }

        // Apply optional 10% discount
        int offer;

        do {
            System.out.print("Apply 10% Discount? (1.Yes / 2.No): ");
            offer = sc.nextInt();

            if (offer != 1 && offer != 2)
                System.out.println("Invalid Choice!");

        } while (offer != 1 && offer != 2);

        discount = (offer == 1) ? baseAmount * 10 / 100 : 0;

        finalAmount = baseAmount - discount;
    }

    // Method 5: Display final bill
    void displayBill() {

        System.out.println("\n================================");
        System.out.println("       VEHICLE SERVICE BILL");
        System.out.println("================================");

        System.out.println("Customer ID    : " + customerId);
        System.out.println("Customer Name  : " + customerName);
        System.out.println("Phone Number   : " + phoneNumber);
        System.out.println("Vehicle Number : " + vehicleNumber);
        System.out.println("Vehicle Type   : " + typeName);
        System.out.println("Service        : " + serviceName);

        System.out.println("--------------------------------");
        System.out.println("Service Charge : Rs." + baseAmount);
        System.out.println("Discount       : Rs." + discount);
        System.out.println("Total Amount   : Rs." + finalAmount);

        System.out.println("================================");
        System.out.println("     BOOKING SUCCESSFUL");
    }

    // Method 6: Save booking details in MongoDB
    void saveToDatabase(MongoCollection<Document> col) {

        Document doc = new Document("customer_id", customerId)
                .append("customer_name", customerName)
                .append("phone_number", phoneNumber)
                .append("vehicle_number", vehicleNumber)
                .append("vehicle_type", typeName)
                .append("service_name", serviceName)
                .append("service_charge", baseAmount)
                .append("discount", discount)
                .append("total_amount", finalAmount);

        col.insertOne(doc);

        System.out.println("Data Saved Successfully!");
    }
}

// Main Class
public class Main {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        // MongoDB connection
        String uri = "mongodb://localhost:27017";

        try (MongoClient client = MongoClients.create(uri)) {

            MongoCollection<Document> col = client
                    .getDatabase("vehicle_service_db")
                    .getCollection("bookings");

            System.out.println("================================");
            System.out.println(" VEHICLE SERVICE MANAGEMENT");
            System.out.println("================================");

            Vehicle v = new Vehicle();

            v.getDetails(sc, col);

            v.calculateBill(sc);

            v.displayBill();

            v.saveToDatabase(col);

        } catch (Exception e) {

            System.out.println("Database Error: " + e.getMessage());
        }

        sc.close();
    }
}
