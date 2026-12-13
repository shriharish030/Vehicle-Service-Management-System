# How to Run

1.  Install **JDK** and **MongoDB Community Server**.

2.  Start the MongoDB service. The application uses:

    ``` text
    mongodb://localhost:27017
    ```

3.  Open the project in **Eclipse** as a Maven project.

4.  Add the MongoDB Java driver dependency in `pom.xml`:

    ``` xml
    <dependency>
        <groupId>org.mongodb</groupId>
        <artifactId>mongodb-driver-sync</artifactId>
        <version>5.5.1</version>
    </dependency>
    ```

5.  Right-click the project → **Maven → Update Project**.

6.  Open `Main.java` and select **Run As → Java Application**.

**View saved data:** Open MongoDB Compass → connect to
`mongodb://localhost:27017` → open `vehicle_service_db` → `bookings`.
