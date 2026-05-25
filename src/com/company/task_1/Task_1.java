package com.company.task_1;

import java.util.Random;

public class Task_1 {
    private static final int ACCOUNTS_COUNT = 200;
    private static final int THREADS_COUNT = 2000;
    private static final long RUN_TIME_MS = 10000;

    static class Account {
        final int id;
        double balance;

        Account(int id, double balance) {
            this.id = id;
            this.balance = balance;
        }

        @Override
        public String toString() {
            return "Account{" +
                    "id=" + id +
                    ", balance=" + balance +
                    '}';
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("--- Task 1: Переказ коштів між банківськими рахунками ---");

        System.out.println("\n[1] Візуалізація Race Condition...");
        runSimulation(1);

        System.out.println("\n[2] Візуалізація циклічного Deadlock...");
        runSimulation(2);
//
        System.out.println("\n[3] Lock Ordering...");
        runSimulation(3);
    }

    private static void runSimulation(int mode) throws InterruptedException {
        Account[] accounts = new Account[ACCOUNTS_COUNT];
        double initialTotal = 0;
        Random rand = new Random();

        // Ініціалізація рахунків випадковими сумами від 1000 до 5000
        for (int i = 0; i < ACCOUNTS_COUNT; i++) {
            double randomBalance = 1000.0 + (rand.nextDouble() * 4000.0);
            accounts[i] = new Account(i, randomBalance);
            if (i < 10) {
                System.out.println(accounts[i]);
            }
            initialTotal += randomBalance;
        }


        System.out.printf("Початковий баланс системи: %.2f\n", initialTotal);
        long endTime = System.currentTimeMillis() + RUN_TIME_MS;
        Thread[] threads = new Thread[THREADS_COUNT];

        for (int i = 0; i < THREADS_COUNT; i++) {
            final int threadNum = i;
            threads[i] = new Thread(() -> {
                Random localRand = new Random();
                int localCount = 0;

                while (System.currentTimeMillis() < endTime) {
                    int fromId = localRand.nextInt(ACCOUNTS_COUNT);
                    int toId = localRand.nextInt(ACCOUNTS_COUNT);
                    if (fromId == toId) continue;

                    double amount = 10.0;

                    if (mode == 1) {
                        // RACE CONDITION
                        if (accounts[fromId].balance >= amount) {
                            double oldFrom = accounts[fromId].balance;
                            double oldTo = accounts[toId].balance;

                            accounts[fromId].balance = oldFrom - amount;
                            accounts[toId].balance = oldTo + amount;

                            localCount++;
                            if (localCount % 1000000 == 0) {
                                double currentTotal = 0;
                                for (Account acc : accounts) currentTotal += acc.balance;
                                System.out.printf("[Race-Потік-%d] Змінив рахунки №%d (bal: %2f) та №%d (bal: %2f) на 10. Поточна контрольна сума банку: %.2f\n",
                                        threadNum, fromId, accounts[fromId].balance, toId, accounts[toId].balance, currentTotal);
                            }

                        }
                    } else if (mode == 2) {
                        // DEADLOCK
                        synchronized (accounts[fromId]) {
                            if (localCount % 100000 == 0) {
                                System.out.printf("[Deadlock-Потік-%d] ЗАХОПИВ рахунок №%d (утримує його). Намагається достукатися до №%d...\n",
                                        threadNum, fromId, toId);
                            }
                            synchronized (accounts[toId]) {
                                if (accounts[fromId].balance >= amount) {
                                    accounts[fromId].balance -= amount;
                                    accounts[toId].balance += amount;
                                    localCount++;
                                    if (localCount % 100000 == 0) {
                                        System.out.printf("[Deadlock-Потік-%d] ЗАХОПИВ рахунок №%d (утримує його). ЗАХОПИВ рахунок №%d і змінив баланс\n",
                                                threadNum, fromId, toId);
                                    }
                                }
                            }
                        }
                    } else {
                        // LOCK ORDERING SOLUTION
                        Account firstLock = accounts[fromId].id < accounts[toId].id ? accounts[fromId] : accounts[toId];
                        Account secondLock = accounts[fromId].id < accounts[toId].id ? accounts[toId] : accounts[fromId];

                        synchronized (firstLock) {
                            synchronized (secondLock) {
                                if (accounts[fromId].balance >= amount) {
                                    accounts[fromId].balance -= amount;
                                    accounts[toId].balance += amount;
                                    localCount++;
                                    if (localCount % 100000 == 0) {
                                        double currentTotal = 0;
                                        for (Account acc : accounts) currentTotal += acc.balance;
                                        System.out.printf("[LO-Потік-%d] Змінив рахунки №%d (bal: %2f) та №%d (bal: %2f) на 10. Поточна контрольна сума банку: %.2f\n",
                                                threadNum, fromId, accounts[fromId].balance, toId, accounts[toId].balance, currentTotal);
                                    }
                                }
                            }
                        }
                    }
                }
            });
            threads[i].start();
        }

        if (mode == 2) {
            Thread.sleep(RUN_TIME_MS + 5000);
            boolean deadlocked = false;
            for (Thread t : threads) if (t.isAlive()) deadlocked = true;

            if (deadlocked) {
                System.out.println("КОНСОЛЬ ЗАФІКСУВАЛА DEADLOCK: Нові логи відсутні. Програма увійшла у стан вічного очікування.");
                for (Thread t : threads) t.interrupt();
                return;
            }
        } else {
            for (Thread t : threads) t.join();
        }

        double finalTotal = 0;
        int counter = 0;
        for (Account acc : accounts) {
            if (counter < 10) {
                System.out.println(acc);
                counter++;
            }
            finalTotal += acc.balance;
        }

        System.out.printf("Фінальний баланс системи після транзакцій: %.2f\n", finalTotal);

        if (Math.abs(initialTotal - finalTotal) > 0.1) {
            System.out.println("РЕЗУЛЬТАТ ТЕСТУ: Дані зламано через Race Condition!");
        } else {
            System.out.println("РЕЗУЛЬТАТ ТЕСТУ: Баланс збережено ідеально.");
        }
    }
}