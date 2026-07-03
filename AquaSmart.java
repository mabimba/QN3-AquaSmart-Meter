
package vu.aquasmart;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * QN3 - AquaSmart Smart Water Metering System
 * Kalangala Infrastructure Services Ltd (KIS)
 * Victoria University - OOP Exam June 2026
 * 
 * All parts (a, b, c, d) combined in a single class.
 */
public class AquaSmart {

    // ==================== PART A: Five Key Classes (Conceptual) ====================
    /*
     * 1. SmartMeter     - Tracks credit, controls valve, records consumption
     *                    Collaborator: Customer
     * 2. Customer       - Buys tokens, owns meters
     *                    Collaborator: SmartMeter
     * 3. Token          - Represents purchased credit
     *                    Collaborator: SmartMeter
     * 4. ConsumptionLog - Logs every consumption event
     *                    Collaborator: SmartMeter
     * 5. LeakDetector   - Flags abnormal high continuous flow
     *                    Collaborator: ConsumptionLog
     */

    // ==================== PART B: SmartMeter Class ====================

    /**
     * SmartMeter class for AquaSmart prepaid water metering platform.
     * Encapsulates meter state and enforces billing integrity.
     */
    public static class SmartMeter {
        // i. Private fields - encapsulation
        private String meterId;
        private double creditBalance;
        private boolean valveOpen;
        private List<ConsumptionRecord> consumptionLog;
        private LocalDateTime lastDisconnectedTime;
        private long totalDisconnectedMinutes;

        // ii. Constructor
        public SmartMeter(String meterId, double openingCreditBalance) {
            this.meterId = meterId;
            this.creditBalance = openingCreditBalance;
            this.valveOpen = true;  // Valve opens on creation
            this.consumptionLog = new ArrayList<>();
            this.lastDisconnectedTime = null;
            this.totalDisconnectedMinutes = 0;
        }

        // iii. loadToken() - adds credit, re-opens valve if closed
        public double loadToken(double amount) {
            if (amount <= 0) {
                System.out.println("Invalid token amount: " + amount);
                return creditBalance;
            }

            // If valve was closed, track disconnection duration before re-opening
            if (!valveOpen) {
                trackDisconnectionEnd();
            }

            creditBalance += amount;
            valveOpen = true;

            System.out.println("Token loaded: UGX " + amount 
                + " on Meter " + meterId 
                + ". New balance: UGX " + creditBalance 
                + ". Valve RE-OPENED.");

            return creditBalance;
        }

        // iv. recordConsumption() - deducts UGX 50 per litre
        public boolean recordConsumption(double litres) {
            double cost = litres * 50.0;  // UGX 50 per litre

            if (!valveOpen || creditBalance <= 0) {
                System.out.println("Consumption BLOCKED on Meter " + meterId 
                    + ": Valve closed or no credit.");
                return false;
            }

            if (creditBalance >= cost) {
                // Sufficient credit - dispense water
                creditBalance -= cost;
                logConsumption(litres, cost, true);
                System.out.println("Water DISPENSED on Meter " + meterId 
                    + ": " + litres + " litres. Cost: UGX " + cost 
                    + ". Remaining: UGX " + creditBalance);
                return true;
            } else {
                // Partial or insufficient credit
                double affordableLitres = creditBalance / 50.0;
                double actualCost = affordableLitres * 50.0;

                if (affordableLitres > 0) {
                    // Dispense what can be afforded, then close valve
                    creditBalance = 0;
                    logConsumption(affordableLitres, actualCost, true);
                    System.out.println("Partial water dispensed on Meter " + meterId 
                        + ": " + affordableLitres + " litres. Credit exhausted.");
                }

                // Close valve - credit reached zero
                creditBalance = 0;
                valveOpen = false;
                lastDisconnectedTime = LocalDateTime.now();
                logConsumption(litres, cost, false);

                System.out.println("Valve CLOSED on Meter " + meterId 
                    + ": Insufficient credit for " + litres + " litres.");
                return false;
            }
        }

        // Helper: Log consumption event
        private void logConsumption(double litres, double cost, boolean dispensed) {
            consumptionLog.add(new ConsumptionRecord(
                LocalDateTime.now(), litres, cost, dispensed, creditBalance));
        }

        // Helper: Track when disconnection ends
        private void trackDisconnectionEnd() {
            if (lastDisconnectedTime != null) {
                long minutes = java.time.Duration.between(
                    lastDisconnectedTime, LocalDateTime.now()).toMinutes();
                totalDisconnectedMinutes += minutes;
                lastDisconnectedTime = null;
            }
        }

        // Getters - controlled access to private fields
        public String getMeterId() {
            return meterId;
        }

        public double getCreditBalance() {
            return creditBalance;
        }

        public boolean isValveOpen() {
            return valveOpen;
        }

        public List<ConsumptionRecord> getConsumptionLog() {
            // Return defensive copy to preserve encapsulation
            return new ArrayList<>(consumptionLog);
        }

        public long getTotalDisconnectedMinutes() {
            // Add current disconnection if still disconnected
            if (!valveOpen && lastDisconnectedTime != null) {
                return totalDisconnectedMinutes + java.time.Duration.between(
                    lastDisconnectedTime, LocalDateTime.now()).toMinutes();
            }
            return totalDisconnectedMinutes;
        }

        // Calculate unbilled water (lost revenue) - for management tracking
        public double calculateUnbilledWater() {
            double totalRequested = 0;
            double totalDispensed = 0;
            for (ConsumptionRecord record : consumptionLog) {
                totalRequested += record.getLitres();
                if (record.isDispensed()) {
                    totalDispensed += record.getLitres();
                }
            }
            return totalRequested - totalDispensed;
        }

        @Override
        public String toString() {
            return "SmartMeter[ID=" + meterId 
                + ", Balance=UGX " + String.format("%.2f", creditBalance)
                + ", Valve=" + (valveOpen ? "OPEN" : "CLOSED") + "]";
        }
    }

    // ==================== ConsumptionRecord (Helper Class) ====================

    public static class ConsumptionRecord {
        private LocalDateTime timestamp;
        private double litres;
        private double cost;
        private boolean dispensed;
        private double balanceAfter;

        public ConsumptionRecord(LocalDateTime timestamp, double litres, 
                                  double cost, boolean dispensed, double balanceAfter) {
            this.timestamp = timestamp;
            this.litres = litres;
            this.cost = cost;
            this.dispensed = dispensed;
            this.balanceAfter = balanceAfter;
        }

        public LocalDateTime getTimestamp() { return timestamp; }
        public double getLitres() { return litres; }
        public double getCost() { return cost; }
        public boolean isDispensed() { return dispensed; }
        public double getBalanceAfter() { return balanceAfter; }

        @Override
        public String toString() {
            return String.format("[%s] %.2fL | Cost: UGX %.2f | %s | Balance: UGX %.2f",
                timestamp, litres, cost, 
                dispensed ? "DISPENSED" : "BLOCKED", balanceAfter);
        }
    }

    // ==================== PART C: JUnit Tests (Manual Simulation) ====================

    /**
     * Test 1: Loading a token re-opens a closed valve.
     * Test 2: Consumption beyond available credit closes the valve.
     */
    public static void runTests() {
        System.out.println("\n========================================");
        System.out.println("       PART C: JUNIT-STYLE TESTS");
        System.out.println("========================================\n");

        boolean allPassed = true;

        // ---------- TEST 1: Token load re-opens closed valve ----------
        System.out.println("TEST 1: loadToken() re-opens closed valve");
        System.out.println("-------------------------------------------");
        SmartMeter meter1 = new SmartMeter("M-001", 1000.0);

        // Consume all credit to close valve
        meter1.recordConsumption(25);  // Costs UGX 1250, but only has 1000
        boolean valveClosedBefore = !meter1.isValveOpen();
        System.out.println("Valve closed after exhausting credit: " + valveClosedBefore);

        // Load token - should re-open valve
        meter1.loadToken(5000.0);
        boolean valveOpenAfter = meter1.isValveOpen();
        System.out.println("Valve open after loading token: " + valveOpenAfter);

        boolean test1Passed = valveClosedBefore && valveOpenAfter;
        System.out.println("TEST 1 RESULT: " + (test1Passed ? "PASSED" : "FAILED"));
        allPassed &= test1Passed;
        System.out.println();

        // ---------- TEST 2: Consumption beyond credit closes valve ----------
        System.out.println("TEST 2: recordConsumption() beyond credit closes valve");
        System.out.println("-------------------------------------------------------");
        SmartMeter meter2 = new SmartMeter("M-002", 500.0);  // Only 500 UGX = 10 litres

        boolean valveOpenBefore = meter2.isValveOpen();
        System.out.println("Valve initially open: " + valveOpenBefore);

        // Try to consume 20 litres (costs UGX 1000) - beyond available credit
        boolean dispensed = meter2.recordConsumption(20);
        boolean valveClosedAfter = !meter2.isValveOpen();
        double balanceZero = meter2.getCreditBalance();

        System.out.println("Water dispensed: " + dispensed);
        System.out.println("Valve closed after failed consumption: " + valveClosedAfter);
        System.out.println("Balance is zero: " + (balanceZero == 0));

        boolean test2Passed = valveOpenBefore && !dispensed && valveClosedAfter && (balanceZero == 0);
        System.out.println("TEST 2 RESULT: " + (test2Passed ? "PASSED" : "FAILED"));
        allPassed &= test2Passed;
        System.out.println();

        System.out.println("========================================");
        System.out.println("ALL TESTS: " + (allPassed ? "PASSED" : "SOME FAILED"));
        System.out.println("========================================\n");
    }

    // ==================== PART D: Encapsulation Explanation ====================

    /**
     * ENCAPSULATION IN SmartMeter:
     * 
     * 1. PRIVATE FIELDS: meterId, creditBalance, valveOpen are all private.
     *    - External code cannot directly modify the balance or valve state.
     *    - Prevents tampering with billing data.
     * 
     * 2. CONTROLLED ACCESS via GETTERS:
     *    - getCreditBalance() returns value but does not allow modification.
     *    - isValveOpen() provides read-only access to valve state.
     * 
     * 3. BUSINESS LOGIC ENFORCED IN METHODS:
     *    - loadToken() validates amount > 0 before adding credit.
     *    - recordConsumption() ensures UGX 50/litre rate is always applied.
     *    - Valve closure is automatic when credit reaches zero - no external override.
     * 
     * WHY IT MATTERS FOR BILLING INTEGRITY AT KIS:
     * 
     * - PREVENTS FRAUD: Customers cannot manually set balance or open valve.
     * - ENSURES ACCURATE BILLING: Rate of UGX 50/litre is hardcoded and enforced.
     * - DATA CONSISTENCY: Consumption log cannot be altered from outside.
     * - AUDIT TRAIL: All transactions are logged internally with timestamps.
     * - REVENUE PROTECTION: Unbilled water is tracked; valve closure prevents theft.
     */

    // ==================== MAIN: Full Demonstration ====================

    public static void main(String[] args) {
        System.out.println("===================================================");
        System.out.println("   AQUASMART - KALANGALA INFRASTRUCTURE SERVICES");
        System.out.println("   Smart Water Metering System Demo");
        System.out.println("===================================================\n");

        // Create a smart meter for a customer
        SmartMeter meter = new SmartMeter("KIS-M-2026-001", 10000.0);
        System.out.println("Created: " + meter);
        System.out.println();

        // Simulate normal consumption
        System.out.println("--- Normal Consumption ---");
        meter.recordConsumption(50);   // UGX 2500
        meter.recordConsumption(30);   // UGX 1500
        meter.recordConsumption(100);  // UGX 5000
        System.out.println(meter);
        System.out.println();

        // Exhaust credit to trigger valve closure
        System.out.println("--- Exhausting Credit ---");
        meter.recordConsumption(200);  // Request 200L = UGX 10000, but only 1000 left
        System.out.println(meter);
        System.out.println();

        // Customer buys token via mobile money
        System.out.println("--- Customer Loads Token ---");
        meter.loadToken(20000.0);
        System.out.println(meter);
        System.out.println();

        // Resume consumption
        System.out.println("--- Resume Consumption ---");
        meter.recordConsumption(150);  // UGX 7500
        System.out.println(meter);
        System.out.println();

        // Display consumption log
        System.out.println("--- Consumption Log ---");
        for (ConsumptionRecord record : meter.getConsumptionLog()) {
            System.out.println("  " + record);
        }
        System.out.println();

        // Management reports
        System.out.println("--- Management Reports ---");
        System.out.println("Total Disconnected Time: " + meter.getTotalDisconnectedMinutes() + " minutes");
        System.out.println("Unbilled Water (Lost Revenue): " + meter.calculateUnbilledWater() + " litres");
        System.out.println();

        // Run JUnit-style tests
        runTests();

        // Print encapsulation explanation
        System.out.println("========================================");
        System.out.println("       PART D: ENCAPSULATION");
        System.out.println("========================================");
        System.out.println();
        System.out.println("Encapsulation is applied in SmartMeter through:");
        System.out.println();
        System.out.println("1. PRIVATE FIELDS:");
        System.out.println("   - meterId, creditBalance, valveOpen are private");
        System.out.println("   - No direct external modification possible");
        System.out.println();
        System.out.println("2. CONTROLLED ACCESS:");
        System.out.println("   - getCreditBalance() returns value (read-only)");
        System.out.println("   - isValveOpen() checks state without changing it");
        System.out.println("   - getConsumptionLog() returns defensive copy");
        System.out.println();
        System.out.println("3. BUSINESS RULES ENFORCED INTERNALLY:");
        System.out.println("   - UGX 50/litre rate is hardcoded in recordConsumption()");
        System.out.println("   - Valve auto-closes when credit <= 0");
        System.out.println("   - Token amount validated (> 0) in loadToken()");
        System.out.println();
        System.out.println("WHY IT MATTERS FOR BILLING INTEGRITY AT KIS:");
        System.out.println("---------------------------------------------");
        System.out.println("- Prevents customers from tampering with balances");
        System.out.println("- Ensures every litre is billed at correct rate");
        System.out.println("- Maintains accurate audit trail for revenue tracking");
        System.out.println("- Protects against water theft (valve closes automatically)");
        System.out.println("- Enables reliable reporting of unbilled water and disconnections");
        System.out.println();
        System.out.println("===================================================");
        System.out.println("              DEMO COMPLETE");
        System.out.println("===================================================");
    }
}
