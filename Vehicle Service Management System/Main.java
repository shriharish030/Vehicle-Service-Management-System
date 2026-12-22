import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;
import org.bson.Document;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Scanner;

abstract class ServicePackage {
    private final int serviceCode;
    private final String serviceName;

    public ServicePackage(int serviceCode, String serviceName) {
        this.serviceCode = serviceCode;
        this.serviceName = serviceName;
    }

    public int getServiceCode() {
        return serviceCode;
    }

    public String getServiceName() {
        return serviceName;
    }

    public abstract int calculateBaseCharge();
}

class CarService extends ServicePackage {

    public CarService(int serviceCode) {
        super(serviceCode, resolveCarServiceName(serviceCode));
    }

    private static String resolveCarServiceName(int code) {
        return switch (code) {
            case 1 -> "General Service";
            case 2 -> "Oil Change";
            case 3 -> "Water Wash";
            case 4 -> "Engine Checkup";
            case 5 -> "Brake Service";
            default -> throw new IllegalArgumentException("Invalid car service option (1-5).");
        };
    }

    @Override
    public int calculateBaseCharge() {
        return switch (getServiceCode()) {
            case 1 -> 1500;
            case 2 -> 800;
            case 3 -> 500;
            case 4 -> 1200;
            case 5 -> 1000;
            default -> 0;
        };
    }
}

class BikeService extends ServicePackage {

    public BikeService(int serviceCode) {
        super(serviceCode, resolveBikeServiceName(serviceCode));
    }

    private static String resolveBikeServiceName(int code) {
        return switch (code) {
            case 1 -> "General Service";
            case 2 -> "Oil Change";
            case 3 -> "Water Wash";
            case 4 -> "Engine Checkup";
            case 5 -> "Brake Service";
            default -> throw new IllegalArgumentException("Invalid bike service option (1-5).");
        };
    }

    @Override
    public int calculateBaseCharge() {
        return switch (getServiceCode()) {
            case 1 -> 700;
            case 2 -> 350;
            case 3 -> 200;
            case 4 -> 500;
            case 5 -> 400;
            default -> 0;
        };
    }
}

class ServiceRecord {
    private int customerId;
    private String customerName;
    private long phoneNumber;
    private int vehicleNumber;
    private String vehicleType;
    private ServicePackage servicePackage;
    private int baseAmount;
    private int discount;
    private int finalAmount;

    public ServiceRecord(int customerId, String customerName, long phoneNumber,
                         int vehicleNumber, String vehicleType, ServicePackage servicePackage,
                         boolean applyDiscount) {
        if (customerName == null || customerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        if (phoneNumber < 1000000000L || phoneNumber > 9999999999L) {
            throw new IllegalArgumentException("Phone number must be 10 digits.");
        }
        if (vehicleNumber < 1000 || vehicleNumber > 9999) {
            throw new IllegalArgumentException("Vehicle number must be 4 digits (1000-9999).");
        }

        this.customerId = customerId;
        this.customerName = customerName.trim();
        this.phoneNumber = phoneNumber;
        this.vehicleNumber = vehicleNumber;
        this.vehicleType = vehicleType;
        this.servicePackage = servicePackage;
        this.baseAmount = servicePackage.calculateBaseCharge();
        this.discount = applyDiscount ? (this.baseAmount * 10) / 100 : 0;
        this.finalAmount = this.baseAmount - this.discount;
    }

    public int getCustomerId() {
        return customerId;
    }

    public int getVehicleNumber() {
        return vehicleNumber;
    }

    public void printBill() {
        System.out.println("\n========================================");
        System.out.println("          VEHICLE SERVICE BILL");
        System.out.println("========================================");
        System.out.println("Customer ID    : " + customerId);
        System.out.println("Customer Name  : " + customerName);
        System.out.println("Phone Number   : " + phoneNumber);
        System.out.println("Vehicle Number : " + vehicleNumber);
        System.out.println("Vehicle Type   : " + vehicleType);
        System.out.println("Service        : " + servicePackage.getServiceName());
        System.out.println("----------------------------------------");
        System.out.println("Service Charge : Rs." + baseAmount);
        System.out.println("Discount (10%) : -Rs." + discount);
        System.out.println("Total Payable  : Rs." + finalAmount);
        System.out.println("========================================");
    }

    public Document toDocument() {
        return new Document("customer_id", customerId)
                .append("customer_name", customerName)
                .append("phone_number", phoneNumber)
                .append("vehicle_number", vehicleNumber)
                .append("vehicle_type", vehicleType)
                .append("service_name", servicePackage.getServiceName())
                .append("base_amount", baseAmount)
                .append("discount", discount)
                .append("final_amount", finalAmount);
    }
}

class ServiceManager {
    private final MongoCollection<Document> collection;
    private final List<ServiceRecord> sessionRecords = new ArrayList<>();

    public ServiceManager(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    public int generateNextCustomerId() {
        Document lastDoc = collection.find()
                .sort(Sorts.descending("customer_id"))
                .first();
        if (lastDoc != null && lastDoc.getInteger("customer_id") != null) {
            return lastDoc.getInteger("customer_id") + 1;
        }
        return 101;
    }

    public boolean isDuplicateVehicle(int vehicleNumber) {
        for (ServiceRecord r : sessionRecords) {
            if (r.getVehicleNumber() == vehicleNumber) {
                return true;
            }
        }
        Document existing = collection.find(new Document("vehicle_number", vehicleNumber)).first();
        return existing != null;
    }

    public void saveRecord(ServiceRecord record) {
        sessionRecords.add(record);
        collection.insertOne(record.toDocument());
        System.out.println("Record saved");
    }
}

public class Main {
    static final String URI = "mongodb://localhost:27017";
    static final String DB_NAME = "vehicle_service_db";
    static final String COL_NAME = "vehicles";

    private static int readInt(Scanner sc, String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return sc.nextInt();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input! Please enter a valid number.");
                sc.nextLine();
            }
        }
    }

    private static long readLong(Scanner sc, String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return sc.nextLong();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input! Please enter digits only.");
                sc.nextLine();
            }
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        try (MongoClient client = MongoClients.create(URI)) {
            MongoCollection<Document> col = client
                    .getDatabase(DB_NAME)
                    .getCollection(COL_NAME);
            ServiceManager manager = new ServiceManager(col);

            while (true) {
                System.out.println("\n========================================");
                System.out.println("       VEHICLE SERVICE MANAGEMENT");
                System.out.println("========================================");
                System.out.println("1. Book Service");
                System.out.println("2. Exit");
                int choice = readInt(sc, "Enter Choice: ");

                if (choice == 1) {
                    int customerId = manager.generateNextCustomerId();
                    System.out.println("Customer ID : " + customerId);
                    sc.nextLine();

                    String name;
                    while (true) {
                        System.out.print("Enter Customer Name        : ");
                        name = sc.nextLine().trim();
                        if (!name.isEmpty()) break;
                        System.out.println("Invalid! Name cannot be empty.");
                    }

                    long phone;
                    while (true) {
                        phone = readLong(sc, "Enter Phone Number (10 digits): ");
                        if (phone >= 1000000000L && phone <= 9999999999L) break;
                        System.out.println("Invalid! Enter a valid 10-digit phone number.");
                    }

                    int vehicleNo;
                    while (true) {
                        vehicleNo = readInt(sc, "Enter Vehicle Number (4 digits): ");
                        if (vehicleNo < 1000 || vehicleNo > 9999) {
                            System.out.println("Invalid! Enter exactly 4 digits (1000-9999).");
                            continue;
                        }
                        if (manager.isDuplicateVehicle(vehicleNo)) {
                            System.out.println("Duplicate! Vehicle " + vehicleNo + " is already registered.");
                            continue;
                        }
                        System.out.println("Vehicle Number Valid");
                        break;
                    }

                    int vType;
                    while (true) {
                        System.out.println("\n1. Car   2. Bike");
                        vType = readInt(sc, "Select Vehicle Type: ");
                        if (vType == 1 || vType == 2) break;
                        System.out.println("Invalid! Choose 1 for Car or 2 for Bike.");
                    }

                    String typeName = (vType == 1) ? "Car" : "Bike";
                    System.out.println("\n--- " + typeName + " Service Menu ---");
                    if (vType == 1) {
                        System.out.println("1. General Service - Rs.1500");
                        System.out.println("2. Oil Change      - Rs.800");
                        System.out.println("3. Water Wash      - Rs.500");
                        System.out.println("4. Engine Checkup  - Rs.1200");
                        System.out.println("5. Brake Service   - Rs.1000");
                    } else {
                        System.out.println("1. General Service - Rs.700");
                        System.out.println("2. Oil Change      - Rs.350");
                        System.out.println("3. Water Wash      - Rs.200");
                        System.out.println("4. Engine Checkup  - Rs.500");
                        System.out.println("5. Brake Service   - Rs.400");
                    }

                    ServicePackage pkg;
                    while (true) {
                        int serviceChoice = readInt(sc, "Select Service (1-5): ");
                        try {
                            pkg = (vType == 1) ? new CarService(serviceChoice) : new BikeService(serviceChoice);
                            break;
                        } catch (IllegalArgumentException ex) {
                            System.out.println(ex.getMessage());
                        }
                    }

                    sc.nextLine();
                    System.out.print("Apply 10% Discount? (y/n): ");
                    boolean applyDiscount = sc.nextLine().trim().equalsIgnoreCase("y");

                    try {
                        ServiceRecord record = new ServiceRecord(
                                customerId, name, phone, vehicleNo, typeName, pkg, applyDiscount
                        );
                        record.printBill();
                        manager.saveRecord(record);
                    } catch (IllegalArgumentException ex) {
                        System.out.println("Validation Error: " + ex.getMessage());
                    }

                } else if (choice == 2) {
                    System.out.println("Exiting... Thank you!");
                    break;
                } else {
                    System.out.println("Invalid choice! Select 1 or 2.");
                }
            }
        } catch (Exception e) {
            System.out.println("MongoDB Error: " + e.getMessage());
        }

        sc.close();
    }
}

//javac -cp ".;libs/*" Main.java
//java -cp ".;libs/*" Main.java